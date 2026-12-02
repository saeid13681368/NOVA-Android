import datetime
import re

from core.calculator import calculate


class OfflineEngine:
    """Small, deterministic offline capabilities. None means not handled."""

    def answer(self, prompt):
        if not isinstance(prompt, str):
            return None

        text = prompt.strip()
        if not text or len(text) > 8000:
            return None

        result = calculate(text)
        if result is not None:
            return result

        normalized = re.sub(r"\s+", " ", text).strip().lower()

        if normalized in {"سلام", "سلام نوا", "درود", "hello", "hi"}:
            return "سلام! من آماده‌ام. در حال حاضر به‌صورت آفلاین می‌توانم محاسبات و چند قابلیت پایه را انجام بدهم."

        if normalized in {"ساعت چنده؟", "ساعت چند است؟", "ساعت الان", "time"}:
            return "زمان محلی دستگاه: " + datetime.datetime.now().astimezone().strftime("%H:%M")

        if normalized in {"امروز چندمه؟", "تاریخ امروز چیست؟", "امروز چه روزی است؟", "date"}:
            return "تاریخ محلی دستگاه: " + datetime.datetime.now().astimezone().strftime("%Y-%m-%d")

        if normalized in {"تو کی هستی؟", "نوا چیست؟", "تو چی هستی؟"}:
            return "من NOVA هستم؛ دستیار مستقلی که می‌تواند برخی کارهای پایه را بدون اینترنت انجام دهد."

        return None
