"""Tests of read_fix_record.py. Run with: python -m unittest discover -s tools -p "test_*.py" """

import datetime
import subprocess
import tempfile
import unittest
from pathlib import Path

from read_fix_record import DEFAULT_COPY_FOLDER, UnsafeFolderError, check_never_committed, marks_since, record_lines

FIX = "req-050-daily-quests"
LESSON_ENDED = {"type": "lessonEnded", "time": "2026-12-21T14:29:00+01:00"}
FIX_TOOK_EFFECT = {"type": "fixTookEffect", "time": "2026-12-22T14:29:05+01:00", "fix": FIX}
FIX_FAILED = {"type": "fixFailed", "time": "2026-12-22T14:29:05+01:00", "fix": FIX, "errorKind": "TypeError"}


def store(events=(), marks=()):
    return {"fixRecord": {"events": list(events), "marks": list(marks)}}


class RecordLinesTest(unittest.TestCase):
    def test_an_effect_names_its_time_and_fix(self):
        lines = record_lines(store([FIX_TOOK_EFFECT]))

        self.assertEqual(["2026-12-22 14:29:05  fix took effect  req-050-daily-quests"], lines)

    def test_a_failure_names_the_kind_of_error(self):
        lines = record_lines(store([FIX_FAILED]))

        self.assertEqual(["2026-12-22 14:29:05  FIX FAILED       req-050-daily-quests TypeError"], lines)

    def test_a_mark_stands_between_the_events_around_it(self):
        mark = {"time": "2026-12-22T14:00:00+01:00", "statuses": {}}

        lines = record_lines(store([LESSON_ENDED, FIX_TOOK_EFFECT], [mark]))

        self.assertEqual("2026-12-22 14:00:00  MARK             (no answer)", lines[1])

    def test_a_mark_names_the_fixes_that_had_failed(self):
        failure = {"time": "2026-12-22T13:00:00+01:00", "errorKind": "TypeError"}
        mark = {"time": "2026-12-22T14:00:00+01:00", "statuses": {FIX: {"lastFailure": failure}}}

        lines = record_lines(store(marks=[mark]))

        self.assertEqual(["2026-12-22 14:00:00  MARK             (no answer); failed before: req-050-daily-quests"], lines)

    def test_a_mark_names_what_the_learner_said_was_wrong(self):
        mark = {"time": "2026-12-22T14:00:00+01:00", "statuses": {}, "answer": "dailyQuests"}

        lines = record_lines(store(marks=[mark]))

        self.assertEqual(["2026-12-22 14:00:00  MARK             dailyQuests"], lines)

    def test_a_mark_names_its_copied_picture(self):
        mark = {"time": "2026-12-22T14:00:00+01:00", "statuses": {}, "answer": "stuck"}

        lines = record_lines(store(marks=[mark]), copied_pictures={"2026-12-22T14-00-00+01-00.jpg"})

        self.assertEqual(["2026-12-22 14:00:00  MARK             stuck; 2026-12-22T14-00-00+01-00.jpg"], lines)

    def test_a_mark_whose_picture_failed_says_so(self):
        mark = {"time": "2026-12-22T14:00:00+01:00", "statuses": {}, "answer": "stuck"}

        lines = record_lines(store(marks=[mark]), copied_pictures=set())

        self.assertEqual(["2026-12-22 14:00:00  MARK             stuck; (no picture)"], lines)

    def test_since_leaves_out_earlier_days(self):
        lines = record_lines(store([LESSON_ENDED, FIX_TOOK_EFFECT]), since=datetime.date(2026, 12, 22))

        self.assertEqual(["2026-12-22 14:29:05  fix took effect  req-050-daily-quests"], lines)

    def test_a_store_without_a_record_gives_no_lines(self):
        self.assertEqual([], record_lines({}))

    def test_only_marks_since_the_day_get_their_picture_copied(self):
        earlier = {"time": "2026-12-21T23:59:59+01:00", "statuses": {}}
        later = {"time": "2026-12-22T00:00:00+01:00", "statuses": {}}

        marks = marks_since(store(marks=[earlier, later]), datetime.date(2026, 12, 22))

        self.assertEqual([later], marks)


class NeverCommittedTest(unittest.TestCase):
    """REQ-036: the pictures never enter a repository."""

    def setUp(self):
        temporary_folder = tempfile.TemporaryDirectory()
        self.addCleanup(temporary_folder.cleanup)
        self.folder = Path(temporary_folder.name)

    def test_a_folder_that_git_would_commit_is_refused(self):
        subprocess.run(["git", "init", "--quiet", str(self.folder)], check=True)

        with self.assertRaises(UnsafeFolderError):
            check_never_committed(self.folder)

    def test_a_folder_outside_any_repository_is_accepted(self):
        check_never_committed(self.folder)

    def test_this_repository_ignores_the_default_folder(self):
        picture = DEFAULT_COPY_FOLDER / "any-picture.jpg"

        ignored = subprocess.run(["git", "-C", str(DEFAULT_COPY_FOLDER.parent), "check-ignore", "--quiet", str(picture)])

        self.assertEqual(0, ignored.returncode)


if __name__ == "__main__":
    unittest.main()
