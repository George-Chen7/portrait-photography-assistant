"""Inspect replay decisions against the original normalized points. No audio engine."""
import csv
import hashlib
import sys
import tkinter as tk
from pathlib import Path

from prepare import IDS

Record = dict[str, str]
EDGES: tuple[tuple[int, int], ...] = ((11, 12), (11, 23), (12, 24), (23, 24),
                                      (11, 13), (13, 15), (12, 14), (14, 16))
NAMES: dict[str, str] = {"max": "最大偏差", "ordered": "完整候选", "no_dependency": "去掉依赖",
                         "no_trend": "去掉趋势", "android": "手机原规则", "instant": "单帧判断"}


def records(path: Path) -> list[Record]:
    with path.open(encoding="utf-8-sig", newline="") as stream:
        return list(csv.DictReader(stream))


class Viewer:
    def __init__(self, window: tk.Tk, source: Path, output: Path) -> None:
        checksum: str = (output / "sha256.txt").read_text(encoding="utf8").splitlines()[0]
        if checksum != "input " + hashlib.sha256(source.read_bytes()).hexdigest():
            raise ValueError("输入与实验校验值不匹配")
        self.frames: list[Record] = records(source)
        self.decisions: dict[str, list[Record]] = {}
        for decision in records(output / "frames.csv"):
            self.decisions.setdefault(decision["ms"], []).append(decision)
        self.window: tk.Tk = window
        self.timer: str | None = None
        window.title(f"姿态回放  /  {output.parent.name}  /  {output.name}")
        self.canvas: tk.Canvas = tk.Canvas(window, width=920, height=435, bg="#102538", highlightthickness=0)
        self.canvas.pack()
        self.scale: tk.Scale = tk.Scale(window, from_=1, to=len(self.frames)-1, orient="horizontal",
                                        showvalue=False, command=self.seek)
        self.scale.pack(fill="x")
        self.button: tk.Button = tk.Button(window, text="播放", command=self.toggle)
        self.button.pack(fill="x")
        window.bind("<Left>", lambda event: self.scale.set(self.scale.get()-1))
        window.bind("<Right>", lambda event: self.scale.set(self.scale.get()+1))
        self.seek("1")

    def draw_pose(self, frame: Record, origin: int, color: str) -> None:
        aspect: float = float(frame["aspect"])
        coords: dict[int, tuple[float, float]] = {
            i: (origin + (float(frame[f"x{i}"]) - .5) * 250 * min(1., aspect),
                210 + (float(frame[f"y{i}"]) - .5) * 250 / max(1., aspect))
            for i in IDS if frame[f"v{i}"] == "1"
        }
        for a, b in EDGES:
            if a in coords and b in coords:
                self.canvas.create_line(*coords[a], *coords[b], fill=color, width=4)
        for i, (x, y) in coords.items():
            self.canvas.create_oval(x-5, y-5, x+5, y+5, fill="#ffc35a" if i == 16 else color, outline="")

    def text(self, x: int, y: int, value: str, color: str) -> None:
        self.canvas.create_text(x, y, text=value, anchor="w", fill=color, font=("Microsoft YaHei UI", 11))

    def seek(self, position: str) -> None:
        index: int = int(position)
        frame: Record = self.frames[index]
        self.canvas.delete("all")
        self.text(24, 30, f"观测 {index} / {len(self.frames)-1}      {frame['ms']} ms", "#ffffff")
        self.text(24, 69, "参考", "#89baff")
        self.text(288, 69, "观测", "#54dac7")
        self.draw_pose(self.frames[0], 135, "#89baff")
        self.draw_pose(frame, 400, "#54dac7")
        self.text(24, 396, "黄色为本人右腕     缺失点不绘制     ← → 逐帧", "#abc5d6")
        self.text(545, 30, "策略与当前决策     ● 模拟播报事件", "#ffffff")
        for i, row in enumerate(self.decisions[frame["ms"]]):
            label: str = NAMES[row["policy"]]
            prefix: str = "● " if row["sim_speech"] == "true" else ""
            message: str = row["message"] or {"invalid": "不可用", "ready": "到位", "outside": "未到位"}[row["state"]]
            self.text(545, 72+i*58, label, "#abc5d6")
            self.text(545, 96+i*58, prefix + message, "#ffc35a" if prefix else "#ffffff")

    def tick(self) -> None:
        index: int = self.scale.get()
        if index == len(self.frames)-1:
            self.button.configure(text="播放")
            self.timer = None
            return
        delay: int = int(self.frames[index+1]["ms"]) - int(self.frames[index]["ms"])
        self.timer = self.window.after(delay, self.advance)

    def advance(self) -> None:
        self.scale.set(self.scale.get()+1)
        self.tick()

    def toggle(self) -> None:
        if self.timer is not None:
            self.window.after_cancel(self.timer)
            self.timer = None
            self.button.configure(text="播放")
        else:
            if self.scale.get() == len(self.frames)-1:
                self.scale.set(1)
            self.button.configure(text="暂停")
            self.tick()


if __name__ == "__main__":
    root: tk.Tk = tk.Tk()
    viewer: Viewer = Viewer(root, Path(sys.argv[1]), Path(sys.argv[2]))
    root.mainloop()
