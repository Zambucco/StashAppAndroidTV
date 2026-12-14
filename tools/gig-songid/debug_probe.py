import glob, subprocess, sys
sys.path.insert(0, "/app")
import server
d = "/data/(VIDEOS)/Backwater Roll Blues Band @ The Brook  - March 2017/"
print(sorted(glob.glob(d + "*"))[:3])
p = server.scene_path(380)
print("path", p)
dur = server.duration_of(p)
print("duration", dur)
r = subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(dur * 0.2), "-t", "50", "-i", p, "-vn", "-ac", "1", "-ar", "16000", "/tmp/t.wav"], capture_output=True, text=True)
print("ffmpeg rc", r.returncode, r.stderr[:300])
m = server.get_model()
segs, info = m.transcribe("/tmp/t.wav", language="en", vad_filter=True, beam_size=3, condition_on_previous_text=False)
for s in segs:
    print(round(s.start), round(s.no_speech_prob, 2), s.text)
