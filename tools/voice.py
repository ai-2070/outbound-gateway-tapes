"""Makes the spoken lines. Run it after changing a Cue in Programs.kt.

    pip install kokoro-onnx soundfile        (ffmpeg must be on the PATH)
    python tools/voice.py MODEL_FOLDER

MODEL_FOLDER holds kokoro-v1.0.onnx and voices-v1.0.bin from
https://github.com/thewh1teagle/kokoro-onnx/releases/tag/model-files-v1.0 (Kokoro-82M, Apache 2.0).
Only missing lines are made, and recordings no line uses any more are removed.
To change the voice, edit VOICE or SPEED, empty the voice folder and run it again.
"""
import hashlib, pathlib, re, subprocess, sys, tempfile
from concurrent.futures import ProcessPoolExecutor

VOICE, SPEED, GAP = "am_michael", 0.82, 0.9
# Counting goes slowly, so each number is spoken on its own.
COUNT, COUNT_GAP = {f"{w}." for w in "One Two Three Four Five Six Seven Eight Nine Ten Eleven Twelve".split()}, 1.6
ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/assets/voice"


def lines():
    code = (ROOT / "app/src/main/java/app/outbound/Programs.kt").read_text("utf8")
    found = re.findall(r'Cue\([^",]+, "((?:[^"\\]|\\.)*)"\)', code)
    assert len(found) == len(re.findall(r"\bCue\(", code)), "a Cue is written in a way this script cannot read"
    return sorted(set(found) | {"Like this."})


def name(text):
    return hashlib.sha256(text.encode("utf8")).hexdigest()[:16] + ".ogg"


def sentences(text):
    """Very short sentences sound wrong on their own, so they stay with the one before or after."""
    parts = []
    for s in re.split(r"(?<=[.?!]) ", text):
        if parts and s not in COUNT and parts[-1] not in COUNT and (len(s.split()) < 3 or len(parts[-1].split()) < 3):
            parts[-1] += " " + s
        else:
            parts.append(s)
    return parts


def make(job):
    model, texts = job
    import numpy as np, soundfile as sf
    from kokoro_onnx import Kokoro
    k = Kokoro(f"{model}/kokoro-v1.0.onnx", f"{model}/voices-v1.0.bin")
    for text in texts:
        out = []
        for s in sentences(text):
            a, rate = k.create(s, voice=VOICE, speed=SPEED, lang="en-us")
            out += [np.asarray(a).squeeze(), np.zeros(int((COUNT_GAP if s in COUNT else GAP) * rate), "float32")]
        x = np.concatenate(out[:-1])
        loud = x[np.abs(x) > 0.02]
        x = x * (0.13 / np.sqrt((loud ** 2).mean()))  # every line equally loud
        x = x * min(1, 0.9 / np.abs(x).max())
        with tempfile.TemporaryDirectory() as d:
            sf.write(f"{d}/a.wav", x, rate)
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", f"{d}/a.wav", "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "4", str(OUT / name(text))], check=True)
    return len(texts)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    wanted = {name(t): t for t in lines()}
    for f in OUT.glob("*.ogg"):
        if f.name not in wanted:
            f.unlink()
    todo = sorted((t for n, t in wanted.items() if not (OUT / n).exists()), key=len)
    jobs = [(sys.argv[1], todo[i::3]) for i in range(3) if todo[i::3]]
    with ProcessPoolExecutor(3) as pool:
        print("made", sum(pool.map(make, jobs)), "of", len(wanted))
