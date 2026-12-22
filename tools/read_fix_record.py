"""Prints the fix record and the marks of a connected debug build, one line each, in time order.
With --pictures, it also copies the pictures taken at the marks.

Run by hand to count the occasions of docs/manual-verification.md. How to run it, what the lines mean
and what to do when it fails: docs/development.md#fix-record.
"""

import argparse
import datetime
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

DEBUG_PACKAGE = "io.github.thomaswening.skipthefluff.debug"
# Written by store/LocalStore.kt, relative to the app's private folder, where run-as starts.
STORE_PATH = "files/datastore/store.json"
# Written by store/WindowPictures.kt, one picture per mark.
PICTURE_FOLDER = "files/mark-pictures"

# Ignored by git: a picture can show the learner's profile and friends' names.
DEFAULT_COPY_FOLDER = Path(__file__).resolve().parent.parent / "mark-pictures"
# What `git check-ignore` returns for a file in a repository that does not ignore it.
GIT_NOT_IGNORED = 1

EXIT_FAILED = 1

EVENT_LABELS = {
    "lessonStarted": "lesson started",
    "lessonEnded": "lesson ended",
    "fixTookEffect": "fix took effect",
    "fixFailed": "FIX FAILED",
}
MARK_LABEL = "MARK"
NO_ANSWER = "(no answer)"
NO_PICTURE = "(no picture)"
LABEL_WIDTH = max(map(len, EVENT_LABELS.values()))


class UnsafeFolderError(Exception):
    """The folder for the pictures lies in a git repository that would commit them."""


def event_line(event: dict) -> tuple[datetime.datetime, str]:
    """The time of one of the engine's messages and its line."""
    details = " ".join(event[field] for field in ("fix", "errorKind") if field in event)
    return timed_line(event["time"], EVENT_LABELS.get(event["type"], event["type"]), details)


def mark_line(mark: dict, copied_pictures: set[str] | None) -> tuple[datetime.datetime, str]:
    """The time of a mark and its line: what the learner said was wrong, the fixes that had failed by then and,
    if pictures were copied, the name of its own.
    """
    failed = sorted(name for name, status in mark["statuses"].items() if status.get("lastFailure"))
    details = [mark.get("answer", NO_ANSWER)]
    if failed:
        details.append(f"failed before: {', '.join(failed)}")
    if copied_pictures is not None:
        name = picture_name(mark)
        details.append(name if name in copied_pictures else NO_PICTURE)
    return timed_line(mark["time"], MARK_LABEL, "; ".join(details))


def picture_name(mark: dict) -> str:
    """The name of the mark's picture, as store/MarkPictureFolder.kt builds it from the mark's time."""
    return mark["time"].replace(":", "-") + ".jpg"


def timed_line(time_text: str, label: str, details: str) -> tuple[datetime.datetime, str]:
    time = datetime.datetime.fromisoformat(time_text)
    return time, f"{time:%Y-%m-%d %H:%M:%S}  {label:<{LABEL_WIDTH}}  {details}".rstrip()


def marks_since(store: dict, since: datetime.date | None) -> list[dict]:
    """The store's marks from the day `since` on."""
    marks = store.get("fixRecord", {}).get("marks", [])
    return [mark for mark in marks if since is None or datetime.datetime.fromisoformat(mark["time"]).date() >= since]


def record_lines(
    store: dict, since: datetime.date | None = None, copied_pictures: set[str] | None = None
) -> list[str]:
    """The lines of the store's fix record in time order, from the day `since` on. With the names of the
    `copied_pictures`, each mark's line names its picture.
    """
    record = store.get("fixRecord", {})
    timed_lines = [event_line(event) for event in record.get("events", [])]
    timed_lines += [mark_line(mark, copied_pictures) for mark in record.get("marks", [])]
    timed_lines.sort(key=lambda timed: timed[0])
    return [line for time, line in timed_lines if since is None or time.date() >= since]


def find_adb() -> str:
    """The path of adb: on PATH, or in the Android SDK at ANDROID_HOME or its default place on Windows."""
    default_sdk = Path(os.environ.get("LOCALAPPDATA", "")) / "Android" / "Sdk"
    platform_tools = Path(os.environ.get("ANDROID_HOME", default_sdk)) / "platform-tools"
    adb = shutil.which("adb") or shutil.which("adb", path=platform_tools)
    if adb is None:
        raise FileNotFoundError("adb not found: set ANDROID_HOME to the Android SDK's folder")
    return adb


def run_as_app(serial: str | None, *command: str) -> bytes:
    """What `command` prints when the connected device runs it as the debug build."""
    device = ["-s", serial] if serial else []
    adb_command = [find_adb(), *device, "exec-out", "run-as", DEBUG_PACKAGE, *command]
    return subprocess.run(adb_command, capture_output=True, check=True).stdout


def check_never_committed(folder: Path) -> None:
    """Raises UnsafeFolderError if `folder`, which exists, is in a git repository that does not ignore it."""
    command = ["git", "-C", str(folder), "check-ignore", "--quiet", "any-picture.jpg"]
    if subprocess.run(command, capture_output=True).returncode == GIT_NOT_IGNORED:
        raise UnsafeFolderError(f"git does not ignore {folder}, so the pictures could be committed")


def copy_pictures(serial: str | None, marks: list[dict], folder: Path) -> set[str]:
    """Copies the pictures of `marks` from the connected device into `folder` and returns their names."""
    folder.mkdir(parents=True, exist_ok=True)
    check_never_committed(folder)
    # Without the folder on the device, ls prints an error, which names no mark's picture.
    # -1, because adb exec-out counts as a terminal, for which ls puts several names on a line.
    names_on_device = set(run_as_app(serial, "ls", "-1", PICTURE_FOLDER).decode("utf-8").splitlines())
    names = names_on_device & {picture_name(mark) for mark in marks}
    for name in names:
        (folder / name).write_bytes(run_as_app(serial, "cat", f"{PICTURE_FOLDER}/{name}"))
    return names


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="the device, as `adb devices` lists it; needed when several are connected")
    parser.add_argument("--since", type=datetime.date.fromisoformat, help="leave out earlier days, e.g. 2026-12-22")
    parser.add_argument(
        "--pictures",
        type=Path,
        nargs="?",
        const=DEFAULT_COPY_FOLDER,
        metavar="FOLDER",
        help="copy the marks' pictures into this folder, by default mark-pictures/ in the repository, which git ignores",
    )
    options = parser.parse_args()
    text = ""
    try:
        text = run_as_app(options.serial, "cat", STORE_PATH).decode("utf-8")
        store = json.loads(text)
        copied = None
        if options.pictures:
            copied = copy_pictures(options.serial, marks_since(store, options.since), options.pictures.resolve())
        lines = record_lines(store, options.since, copied)
    except FileNotFoundError as missing_adb:
        print(f"cannot run: {missing_adb}", file=sys.stderr)
        return EXIT_FAILED
    except subprocess.CalledProcessError as failed:
        print(f"cannot run: {(failed.stderr.strip() or failed.stdout.strip()).decode('utf-8')}", file=sys.stderr)
        return EXIT_FAILED
    except UnsafeFolderError as unsafe_folder:
        print(f"no pictures copied: {unsafe_folder}", file=sys.stderr)
        return EXIT_FAILED
    except json.JSONDecodeError:
        # exec-out passes on what run-as and cat print, e.g. "No such file or directory".
        print(f"no fix record: {text.strip() or 'the store is empty'}", file=sys.stderr)
        return EXIT_FAILED
    print("\n".join(lines) or "nothing recorded")
    if copied is not None:
        print(f"pictures copied to {options.pictures.resolve()}: {len(copied)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
