"""Prints the fix record and the marks of a connected debug build, one line each, in time order.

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

EXIT_FAILED = 1

EVENT_LABELS = {
    "lessonStarted": "lesson started",
    "lessonEnded": "lesson ended",
    "fixTookEffect": "fix took effect",
    "fixFailed": "FIX FAILED",
}
MARK_LABEL = "MARK"
NO_ANSWER = "(no answer)"
LABEL_WIDTH = max(map(len, EVENT_LABELS.values()))


def event_line(event: dict) -> tuple[datetime.datetime, str]:
    """The time of one of the engine's messages and its line."""
    details = " ".join(event[field] for field in ("fix", "errorKind") if field in event)
    return timed_line(event["time"], EVENT_LABELS.get(event["type"], event["type"]), details)


def mark_line(mark: dict) -> tuple[datetime.datetime, str]:
    """The time of a mark and its line: what the learner said was wrong and the fixes that had failed by then."""
    failed = sorted(name for name, status in mark["statuses"].items() if status.get("lastFailure"))
    details = mark.get("answer", NO_ANSWER)
    return timed_line(mark["time"], MARK_LABEL, f"{details}; failed before: {', '.join(failed)}" if failed else details)


def timed_line(time_text: str, label: str, details: str) -> tuple[datetime.datetime, str]:
    time = datetime.datetime.fromisoformat(time_text)
    return time, f"{time:%Y-%m-%d %H:%M:%S}  {label:<{LABEL_WIDTH}}  {details}".rstrip()


def record_lines(store: dict, since: datetime.date | None = None) -> list[str]:
    """The lines of the store's fix record in time order, from the day `since` on."""
    record = store.get("fixRecord", {})
    timed_lines = [event_line(event) for event in record.get("events", [])]
    timed_lines += [mark_line(mark) for mark in record.get("marks", [])]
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


def read_store(serial: str | None) -> str:
    """The text of the store on the connected device."""
    device = ["-s", serial] if serial else []
    command = [find_adb(), *device, "exec-out", "run-as", DEBUG_PACKAGE, "cat", STORE_PATH]
    return subprocess.run(command, capture_output=True, encoding="utf-8", check=True).stdout


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="the device, as `adb devices` lists it; needed when several are connected")
    parser.add_argument("--since", type=datetime.date.fromisoformat, help="leave out earlier days, e.g. 2026-12-22")
    options = parser.parse_args()
    text = ""
    try:
        text = read_store(options.serial)
        lines = record_lines(json.loads(text), options.since)
    except FileNotFoundError as missing_adb:
        print(f"cannot run: {missing_adb}", file=sys.stderr)
        return EXIT_FAILED
    except subprocess.CalledProcessError as failed:
        print(f"cannot run: {failed.stderr.strip() or failed.stdout.strip()}", file=sys.stderr)
        return EXIT_FAILED
    except json.JSONDecodeError:
        # exec-out passes on what run-as and cat print, e.g. "No such file or directory".
        print(f"no fix record: {text.strip() or 'the store is empty'}", file=sys.stderr)
        return EXIT_FAILED
    print("\n".join(lines) or "nothing recorded")
    return 0


if __name__ == "__main__":
    sys.exit(main())
