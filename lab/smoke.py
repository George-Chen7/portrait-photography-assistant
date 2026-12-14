"""Compile once and check the complete synthetic replay/export path."""
import csv
import subprocess
from pathlib import Path
from uuid import uuid4

from prepare import ROOT, synthetic

LAB: Path = ROOT.parent
APP: Path = ROOT / "install/pose-lab/bin/pose-lab.bat"
RUN: str = uuid4().hex[:10]


def replay(case: str) -> list[dict[str, str]]:
    name: str = f"{case}-{RUN}"
    subprocess.run([str(APP), "synthetic", f"build/{case}.csv", name], cwd=LAB, check=True)
    output: Path = ROOT / "replays/synthetic" / name
    with (output / "frames.csv").open(encoding="utf8") as stream:
        return list(csv.DictReader(stream))


def main() -> None:
    synthetic()
    subprocess.run([str(LAB.parent / "android/gradlew.bat"), "-p", str(LAB), "installDist"],
                   cwd=LAB, check=True)
    waist: list[dict[str, str]] = replay("waist")
    raised: list[dict[str, str]] = replay("raised")
    for method in ("ordered", "max", "android"):
        ready: list[int] = [int(row["ms"]) for row in waist
                            if row["policy"] == method and row["state"] == "ready"]
        # Only the four-joint policies require left elbow visibility at 3100 ms.
        expected: list[int] = [2700, 2800, 2900, 3000]
        if method == "android":
            expected.extend([3100, 3200])
        if ready != expected + [4501]:
            raise AssertionError(f"Unexpected ready frames for {method}: {ready}")
    if not any(row["state"] == "observe" and row["policy"] == "ordered" for row in waist):
        raise AssertionError("Missing approach suppression")
    if any(row["policy"] == "android" for row in raised):
        raise AssertionError("Unsupported reference accepted by phone rules")
    for method, count in (("max", 2), ("ordered", 1)):
        messages: set[str] = {r["message"] for r in raised if r["policy"] == method and r["state"] == "adjust"}
        if len(messages) != count:
            raise AssertionError(f"Unexpected wrist selection for {method}: {messages}")
    print("Synthetic smoke OK", RUN)


if __name__ == "__main__":
    main()
