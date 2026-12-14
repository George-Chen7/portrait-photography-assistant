"""Build reproducible replay inputs. Public data are never fetched by this script."""
import csv
import hashlib
import json
from pathlib import Path
from typing import TypedDict

ROOT: Path = Path(__file__).resolve().parent / "build"
IDS: tuple[int, ...] = (11, 12, 13, 14, 15, 16, 23, 24)
Point = tuple[float, float, int]
Pose = dict[int, Point]
Row = tuple[int, str, Pose]


class Landmark(TypedDict):
    x: float
    y: float
    z: float
    visibility: float


def save(name: str, target: Pose, rows: list[Row]) -> None:
    ROOT.mkdir(exist_ok=True)
    with (ROOT / name).open("w", newline="", encoding="utf8") as stream:
        writer = csv.writer(stream)
        writer.writerow(["ms", "aspect", "label", *(f"{k}{i}" for i in IDS for k in "xyv")])
        for ms, label, pose in [(0, "?", target), *rows]:
            writer.writerow([ms, 1, label, *(v for i in IDS for v in pose[i])])


def synthetic() -> None:
    waist: Pose = {
        11: (.6, .3, 1), 12: (.4, .3, 1), 13: (.62, .5, 1), 14: (.28, .5, 1),
        15: (.62, .76, 1), 16: (.4, .61, 1), 23: (.58, .7, 1), 24: (.42, .7, 1)
    }
    rows: list[Row] = []
    for i in range(12):
        wrist: float = .30 - .013 * i
        elbow: float = .22 - .013 * i
        rows.append((100*i, "0", waist | {16: (.4 + wrist, .61, 1), 14: (.28 + elbow, .5, 1)}))
    rows.extend((i*100, "0", waist) for i in range(12, 18))
    rows.append((1800, "0", waist | {16: (0, 0, 0)}))
    rows.extend((i*100, str(int(i >= 27)), waist) for i in range(19, 31))
    rows.extend([(3100, "0", waist | {13: (0, 0, 0)}), (3200, "0", waist),
                 (3701, "0", waist), (4101, "0", waist), (4501, "1", waist)])
    save("waist.csv", waist, rows)
    raised: Pose = waist | {13: (.68, .23, 1), 14: (.32, .23, 1), 15: (.65, .04, 1), 16: (.35, .04, 1)}
    competition: list[Row] = [
        (i*100, "0", raised | {15: (.65, .25 + .01*(-1)**i, 1), 16: (.35, .25, 1)})
        for i in range(20)
    ]
    competition.extend((i*100, str(int(i >= 28)), raised) for i in range(20, 31))
    save("raised.csv", raised, competition)


def project(frame: list[dict[str, Landmark]]) -> Pose:
    pose: Pose = {}
    for i in IDS:
        point: Landmark = next(iter(frame[i].values()))
        x: float = .5 + point["x"] / 3
        y: float = .5 + point["y"] / 3
        pose[i] = (x, y, int(point["visibility"] >= .65))
    return pose


def public_motion() -> None:
    raw: bytes = (ROOT / "acting.json").read_bytes()
    if hashlib.sha256(raw).hexdigest() != "5fe015528c45473e2b29c9ac116de413e4864b6986aae7f9580506d53be4e842":
        raise ValueError("Unexpected acting.json SHA-256")
    frames: list[list[dict[str, Landmark]]] = json.loads(raw)
    save("acting.csv", project(frames[0]), [
        (round(i*1000/60), "?", project(frame)) for i, frame in enumerate(frames[1:], 1)
    ])


if __name__ == "__main__":
    synthetic()
