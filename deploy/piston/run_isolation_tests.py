import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
CONTAINER = "spa-piston-hardening-test"
TEST_SCRIPT = ROOT / "deploy" / "piston" / "test_piston_isolation.js"


def main():
    result = subprocess.run(
        [
            "docker",
            "exec",
            CONTAINER,
            "node",
            "-e",
            TEST_SCRIPT.read_text(encoding="utf-8"),
        ],
        cwd=ROOT,
        capture_output=True,
        text=True,
        check=False,
        timeout=90,
    )
    if result.stdout:
        print(result.stdout, end="")
    if result.stderr:
        print(result.stderr, file=sys.stderr, end="")
    return result.returncode


if __name__ == "__main__":
    sys.exit(main())
