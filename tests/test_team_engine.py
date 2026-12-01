import unittest

from core.ai.team_engine import NOVATeamEngine


class TeamEngineTests(unittest.TestCase):
    def setUp(self):
        self.engine = NOVATeamEngine()

    def test_simple_questions_use_direct_mode(self):
        questions = [
            'چرا آسمان آبی است؟',
            'چگونه پایتخت فرانسه را پیدا کنم؟',
            'علت کندی اینترنت چیست؟',
            'امنیت چیست؟',
            'یک حقیقت علمی چیست؟',
            'پزشکی چیست؟',
            'حقوق چیست؟',
            'پروژه NOVA چیست؟',
        ]
        for question in questions:
            with self.subTest(question=question):
                result = self.engine.build_team_prompt(question)
                self.assertNotIn('هماهنگ‌کننده تحلیل هفت‌نقشی', result)

    def test_complex_requests_use_deep_mode(self):
        questions = [
            'تفاوت دو مدل هوش مصنوعی را مقایسه کن.',
            'امنیت NOVA را از نظر فنی بررسی کن.',
            'یک برنامه مرحله‌ای برای بهبود سرعت NOVA طراحی کن.',
            'مزایا و معایب این دو روش را بررسی کن.',
        ]
        for question in questions:
            with self.subTest(question=question):
                result = self.engine.build_team_prompt(question)
                self.assertIn('هماهنگ‌کننده تحلیل هفت‌نقشی', result)


if __name__ == '__main__':
    unittest.main()
