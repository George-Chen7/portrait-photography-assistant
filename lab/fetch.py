"""Fetch only the first motion of Zenodo 11484683 v1 (Pistola et al., CC BY 4.0)."""
import logging
import time
import zlib
from concurrent.futures import ThreadPoolExecutor
from http.client import HTTPException
from pathlib import Path
from urllib.request import Request, urlopen

from prepare import public_motion

ROOT: Path = Path(__file__).resolve().parent / "build"
URL: str = "https://zenodo.org/records/11484683/files/Total%20Capture%20MediaPipe%20Landmarks.zip?download=1"
SIZE: int = 5739294
CHUNK: int = 400000


def fetch(start: int) -> bytes:
    end: int = min(start + CHUNK, SIZE) - 1
    span: str = f"{start}-{end}"
    path: Path = ROOT / f"part-{span}"
    if path.exists():
        return path.read_bytes()
    for attempt in range(3):
        try:
            request: Request = Request(URL, headers={"Range": f"bytes={span}"})
            with urlopen(request, timeout=45) as response:
                if response.status != 206 or response.headers.get("Content-Range") != f"bytes {span}/231742628":
                    raise OSError(f"Unexpected range {span} HTTP {response.status} {response.headers}")
                data: bytes = response.read(CHUNK)
                if len(data) != end - start + 1:
                    raise OSError(f"Range {span} received {len(data)} bytes")
                path.write_bytes(data)
                return data
        except (OSError, HTTPException) as error:
            if attempt == 2:
                raise
            logging.warning("retry range=%s error=%s", span, error)
            time.sleep(2 ** attempt)
    raise RuntimeError("Invalid retry count")


def main() -> None:
    ROOT.mkdir(exist_ok=True)
    with ThreadPoolExecutor(max_workers=3) as pool:
        data: bytes = b"".join(pool.map(fetch, range(0, SIZE, CHUNK)))
    raw: bytes = zlib.decompress(data[182:], -15)
    if zlib.crc32(raw) != 0x6EA5C204:
        raise ValueError("Unexpected S1 acting1 CRC32, check cached build/part-* files")
    (ROOT / "acting.json").write_bytes(raw)
    public_motion()


if __name__ == "__main__":
    main()
