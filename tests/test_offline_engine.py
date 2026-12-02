import unittest
from unittest.mock import patch

from core.offline_engine import OfflineEngine


class OfflineEngineTests(unittest.TestCase):
    def setUp(self):
        self.engine = OfflineEngine()

    def test_calculation(self):
        self.assertEqual(self.engine.answer("37 * 24"), "888")

    def test_greeting(self):
        self.assertIn("سلام", self.engine.answer("سلام"))

    def test_unknown_question_is_not_guessed(self):
        self.assertIsNone(self.engine.answer("تحلیل وضعیت اقتصاد جهان"))

    def test_rejects_non_string(self):
        self.assertIsNone(self.engine.answer(None))

    def test_rejects_empty_prompt(self):
        self.assertIsNone(self.engine.answer("   "))

    def test_local_time(self):
        with patch("core.offline_engine.datetime.datetime") as mocked:
            mocked.now.return_value.astimezone.return_value.strftime.return_value = "16:49"
            self.assertIn("16:49", self.engine.answer("ساعت چنده؟"))


if __name__ == "__main__":
    unittest.main()
