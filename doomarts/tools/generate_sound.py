"""Create the short reverse tail used under the vanilla Darkhold cast cue."""
from pathlib import Path
from subprocess import run
from tempfile import TemporaryDirectory

import numpy as np
from scipy.io.wavfile import write
from scipy.signal import butter, sosfilt

RATE = 44100
t = np.arange(int(RATE * 1.44)) / RATE
rng = np.random.default_rng(3531)
air = sosfilt(butter(2, (130, 940), btype="bandpass", fs=RATE, output="sos"),
             rng.normal(size=t.size))
pulse = np.sin(2*np.pi*(68*t + 16*t*t) + .34*np.sin(2*np.pi*8*t))
pulse += .27*np.sin(2*np.pi*(183*t - 17*t*t))
envelope = np.sin(np.pi*t/t[-1]) ** 2 * (t/t[-1]) ** 1.58
core = np.tanh(.79*pulse + .72*air) * envelope
tail = core.copy()
for delay, gain in ((.052, .25), (.089, .17), (.136, .10)):
    offset = int(delay*RATE)
    tail[offset:] += core[:-offset] * gain
tail *= .25 / np.max(np.abs(tail))
target = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomarts/sounds/dark_reverb.ogg"
target.parent.mkdir(parents=True, exist_ok=True)
with TemporaryDirectory() as temporary:
    wav = Path(temporary) / "dark_reverb.wav"
    write(wav, RATE, np.asarray(tail*32767, dtype=np.int16))
    run(["ffmpeg", "-v", "error", "-nostdin", "-y", "-i", str(wav),
         "-c:a", "libvorbis", "-q:a", "5", str(target)], check=True)
