# SPDX-License-Identifier: GPL-3.0-or-later
"""Finds which recordings recite the isti'adha before verse 1.

Needs: pip install faster-whisper av numpy
Usage: python tools/scan_istiadha.py WORK_DIR app/src/main/assets/photos full
WORK_DIR receives the model (hf/) and the results (scan/results.jsonl). Create WORK_DIR/scan first.
Only reciters with a portrait are scanned. Rerunning skips finished files.
"""
import io, json, os, re, sys, time, urllib.request
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from faster_whisper import WhisperModel
import av, numpy as np

def decode_audio(source):   # 16 kHz mono float samples; a cut-off last frame is simply dropped
    resampler = av.AudioResampler(format="s16", layout="mono", rate=16000)
    chunks = []
    with av.open(source) as container:
        try:
            for frame in container.decode(audio=0):
                chunks += [f.to_ndarray().reshape(-1) for f in resampler.resample(frame)]
        except av.error.InvalidDataError:
            pass
    return np.concatenate(chunks).astype(np.float32) / 32768.0

S, photos, mode = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
out = S / "scan/results.jsonl"
API = "https://mp3quran.net/api/v3"

def fetch(url, limit=None):
    headers = {"User-Agent": "Mozilla/5.0"}
    if limit: headers["Range"] = f"bytes=0-{limit - 1}"
    for attempt in range(5):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=60) as r:
                return r.read(limit) if limit else r.read()
        except Exception as e:
            error = e; time.sleep(3 * (attempt + 1))
    raise error

names = {p.stem for p in photos.glob("*.webp")}
reciters = json.loads(fetch(f"{API}/reciters?language=eng"))["reciters"]
timed = {r["id"] for r in json.loads(fetch(f"{API}/ayat_timing/reads"))}
styles = []
for r in reciters:   # the same reciters the app shows: those with a photo
    if f"r{r['id']}" in names or any(str(m["id"]) in names for m in r["moshaf"]):
        for m in r["moshaf"]:
            styles.append((r["name"], m["id"], m["server"], [int(x) for x in m["surah_list"].split(",") if x]))

def clip(style, surah):
    name, mid, server, _ = style
    seconds = None
    if mid in timed:
        first = [a for a in json.loads(fetch(f"{API}/ayat_timing?surah={surah}&read={mid}")) if a["ayah"] == 1]
        if first: seconds = first[0]["start_time"] / 1000
    wanted = min(seconds, 40) if seconds and seconds > 1 else 20
    # Enough bytes for the opening at 128 kbps, with room for tags and cover art.
    data = fetch(server + f"{surah:03d}.mp3", int(wanted * 24000) + 200_000)
    audio = decode_audio(io.BytesIO(data))
    return audio[: int((wanted + 0.3) * 16000)], seconds

model = WhisperModel("small", device="cpu", compute_type="int8", cpu_threads=4, num_workers=4, download_root=str(S / "hf"))

def check(job):
    style, surah = job
    try:
        audio, seconds = clip(style, surah)
        def hear(samples, **options):
            segments, _ = model.transcribe(samples, language="ar", temperature=0.0,
                                           condition_on_previous_text=False, without_timestamps=True, **options)
            text = " ".join(s.text.strip() for s in segments)
            plain = re.sub("[ً-ٰٟـ]", "", text).replace("أ", "ا").replace("إ", "ا")
            # Not just "اعوذ": surahs 113 and 114 themselves begin with it.
            return bool(re.search("شيط|رجيم", plain)), text
        # Fast pass on the very start; English, digits or no Arabic at all means it misfired.
        found, text = hear(audio[: 15 * 16000], beam_size=1, max_new_tokens=40)
        if not found and (re.search("[A-Za-z0-9]", text) or not re.search("[ء-ي]", text)):
            found, text = hear(audio, beam_size=2)
        return {"style": style[1], "reciter": style[0], "surah": surah, "found": found, "seconds": seconds, "text": text}
    except Exception as e:
        return {"style": style[1], "reciter": style[0], "surah": surah, "error": str(e)[:150]}

done = set()
if out.exists():
    for line in out.read_text(encoding="utf-8").splitlines():
        r = json.loads(line)
        if "error" not in r: done.add((r["style"], r["surah"]))
jobs = [(st, s) for st in styles for s in st[3] if (st[1], s) not in done]
if mode == "test":
    print("styles", len(styles), "files", len(jobs))
    want = {(51,1),(53,1),(53,2),(118,78),(118,1),(112,114),(123,1),(123,78),(5,2),(54,18)}
    jobs = [j for j in jobs if (j[0][1], j[1]) in want]
start = time.time()
with ThreadPoolExecutor(5) as pool, (out if mode != "test" else S / "scan/test.jsonl").open("a", encoding="utf-8") as f:
    for i, r in enumerate(pool.map(check, jobs), 1):
        f.write(json.dumps(r, ensure_ascii=False) + "\n"); f.flush()
        if mode == "test": print(r)
        elif i % 200 == 0: print(i, "/", len(jobs), round((time.time() - start) / 60), "min", flush=True)
print("finished", len(jobs), "in", round(time.time() - start), "s")
