from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT))

from core.ai.config import AI_CONFIG


def show_ai_status():
    configured = bool(str(AI_CONFIG.get("api_key") or "").strip())
    model = AI_CONFIG.get("model") or "openrouter/free"

    print("\\n===== NOVA AI STATUS =====")
    print("OPENROUTER: " + (
        "Configured; live connection not tested"
        if configured else "API key missing"
    ))
    print(f"Configured model: {model}")
    print("LOCAL: Not connected")
    print("CLOUD: Not connected")
    print("\\nConfiguration does not prove live connectivity.")
    print("Run the connection test in NOVA Settings to verify OpenRouter.")


if __name__ == "__main__":
    show_ai_status()
