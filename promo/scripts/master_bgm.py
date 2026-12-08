"""
Code-driven BGM mastering for ikna release promos (Python numpy/scipy + ffmpeg).

Produces a dynamically breathing master track WITHOUT ever cutting or restarting
the musical timeline (zero harmonic jumps or phase shifts):
1. Continuous zero-phase Butterworth Low-Pass "exhale" (680 Hz, -3.0 dB) on Act 2
   "That is all for today" (beats 33.5..37) so the beat softens naturally while
   the song's harmony keeps flowing.
2. Mid/Side surgical vocal-chop taming (1.15-3.8 kHz center dip) on Act 4
   "Built-in decks" (beats 55..64) so the ear rests while reading deck titles.
3. Zero-phase Butterworth Low-Pass "air pocket" (680 Hz, -3.2 dB) on Act 5
   "Honest progress" (beats 64..75), snapping back to full spectrum on beat 75.
4. Finale (beats 75..end, 0:38.5..0:48.55) left 100% untouched.

Usage:
    python scripts/master_bgm.py
    python scripts/master_bgm.py --input public/audio/bgm.mp3 --output public/audio/bgm_master.mp3
"""

from __future__ import annotations

import argparse
import pathlib
import shutil
import subprocess
import tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfiltfilt

ROOT = pathlib.Path(__file__).resolve().parent.parent
SR = 48000
SOURCE_BEAT0 = 0.417
BEAT_INT = 0.5085


def find_ffmpeg() -> str:
    """Locate ffmpeg from Remotion's bundled compositor package or system PATH."""
    nm = ROOT / "node_modules" / "@remotion"
    if nm.is_dir():
        for name in ("ffmpeg.exe", "ffmpeg"):
            matches = list(nm.glob(f"compositor-*/{name}"))
            if matches:
                return str(matches[0])
    sys_ffmpeg = shutil.which("ffmpeg")
    if sys_ffmpeg:
        return sys_ffmpeg
    raise FileNotFoundError(
        "ffmpeg not found. Run `npm ci` inside promo/ (which bundles Remotion's ffmpeg) "
        "or install ffmpeg on PATH."
    )


def beat_s(n: float) -> float:
    return SOURCE_BEAT0 + n * BEAT_INT


def beat_idx(n: float) -> int:
    return int(round(beat_s(n) * SR))


def cosine_ramp(n: int) -> np.ndarray:
    if n <= 0:
        return np.empty(0, dtype=np.float64)
    return 0.5 - 0.5 * np.cos(np.linspace(0.0, np.pi, n, dtype=np.float64))


def build_window(total: int, start: int, end: int, fade_in: int, fade_out: int) -> np.ndarray:
    env = np.zeros(total, dtype=np.float64)
    start = max(0, min(total, start))
    end = max(start, min(total, end))
    if end <= start:
        return env
    env[start:end] = 1.0
    fi = min(fade_in, (end - start) // 2)
    fo = min(fade_out, (end - start) // 2)
    if fi > 0:
        env[start : start + fi] = cosine_ramp(fi)
    if fo > 0:
        env[end - fo : end] = 1.0 - cosine_ramp(fo)
    return env


def db(linear: float) -> float:
    return 20.0 * np.log10(max(linear, 1e-12))


def rms_db(audio: np.ndarray, b0: float, b1: float) -> float:
    s0 = max(0, beat_idx(b0))
    s1 = min(len(audio), beat_idx(b1))
    seg = audio[s0:s1]
    return db(float(np.sqrt(np.mean(seg * seg))))


def main() -> None:
    parser = argparse.ArgumentParser(description="Code-driven BGM mastering for ikna promo.")
    parser.add_argument(
        "--input",
        type=pathlib.Path,
        default=ROOT / "public" / "audio" / "bgm.mp3",
        help="Input BGM audio file (default: public/audio/bgm.mp3)",
    )
    parser.add_argument(
        "--output",
        type=pathlib.Path,
        default=ROOT / "public" / "audio" / "bgm_master.mp3",
        help="Output mastered MP3 path (default: public/audio/bgm_master.mp3)",
    )
    args = parser.parse_args()

    ffmpeg = find_ffmpeg()
    src_mp3 = args.input.resolve()
    out_mp3 = args.output.resolve()
    assert src_mp3.is_file(), f"Source BGM not found: {src_mp3}"
    out_mp3.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="ikna-bgm-") as tmp:
        tmp_dir = pathlib.Path(tmp)
        in_wav = tmp_dir / "in.wav"
        out_wav = tmp_dir / "out.wav"

        subprocess.run(
            [
                ffmpeg, "-y", "-hide_banner", "-loglevel", "error",
                "-i", str(src_mp3), "-ar", str(SR), "-ac", "2", "-c:a", "pcm_s24le",
                str(in_wav),
            ],
            check=True,
        )

        sr, raw = wavfile.read(str(in_wav))
        assert sr == SR
        if raw.dtype == np.int32:
            audio = raw.astype(np.float64) / 2147483648.0
        elif raw.dtype == np.int16:
            audio = raw.astype(np.float64) / 32768.0
        else:
            audio = raw.astype(np.float64)

        total = len(audio)
        out = audio.copy()

        # Precompute zero-phase Butterworth Low-Pass (4th order, 680 Hz) over the full
        # continuous track so every breathing pocket preserves exact song harmony & phase.
        lpf_sos = butter(4, 680.0, btype="lowpass", fs=SR, output="sos")
        lpf_base = np.stack(
            [sosfiltfilt(lpf_sos, audio[:, 0]), sosfiltfilt(lpf_sos, audio[:, 1])],
            axis=1,
        )

        # 1. Continuous Low-Pass exhale on Act 2 "That is all for today" (beats 33.5..37)
        # Never restarts or splices the song — harmony and groove flow 100% continuously.
        lpf_done = lpf_base * (10.0 ** (-3.0 / 20.0))
        env_done = build_window(
            total,
            beat_idx(33.5),
            beat_idx(37.0),
            fade_in=int(0.16 * SR),    # 160ms smooth exhale into Done screen
            fade_out=int(0.06 * SR),   # 60ms crisp full-spectrum return on beat 37
        )[:, None]
        out = out * (1.0 - env_done) + lpf_done * env_done

        # 2. Mid/Side vocal-chop taming on Act 4 "Built-in decks" (beats 55..64)
        # Zero-phase bandpass on center (Mid) channel 1150..3800 Hz, -5.5 dB reduction
        mid = 0.5 * (audio[:, 0] + audio[:, 1])
        side = 0.5 * (audio[:, 0] - audio[:, 1])
        bp_sos = butter(2, [1150.0, 3800.0], btype="bandpass", fs=SR, output="sos")
        vocal_band = sosfiltfilt(bp_sos, mid)
        mid_tamed = mid - 0.48 * vocal_band
        tamed_stereo = np.stack([mid_tamed + side, mid_tamed - side], axis=1)
        tamed_stereo *= 10.0 ** (-1.0 / 20.0)

        env_cat = build_window(
            total,
            beat_idx(55.0),
            beat_idx(64.0),
            fade_in=int(0.16 * SR),
            fade_out=int(0.16 * SR),
        )[:, None]
        out = out * (1.0 - env_cat) + tamed_stereo * env_cat

        # 3. Zero-phase Butterworth Low-Pass "air pocket" on Act 5 "Honest progress" (beats 64..75)
        lpf_prof = lpf_base * (10.0 ** (-3.2 / 20.0))
        env_prof = build_window(
            total,
            beat_idx(64.0),
            beat_idx(75.0),
            fade_in=int(0.20 * SR),    # 200ms warm underwater glide-in
            fade_out=int(0.065 * SR),  # 65ms snappy return right on beat 75 ("FSRS-6")
        )[:, None]
        out = out * (1.0 - env_prof) + lpf_prof * env_prof

        # Safety ceiling at -1.0 dBFS (never clip)
        peak = float(np.max(np.abs(out)))
        ceiling = 10.0 ** (-1.0 / 20.0)
        if peak > ceiling:
            out *= ceiling / peak
            peak = ceiling

        pcm16 = np.clip(np.round(out * 32767.0), -32768, 32767).astype(np.int16)
        wavfile.write(str(out_wav), SR, pcm16)

        subprocess.run(
            [
                ffmpeg, "-y", "-hide_banner", "-loglevel", "error",
                "-i", str(out_wav), "-b:a", "320k", str(out_mp3),
            ],
            check=True,
        )

    print(f"Mastered BGM written: {out_mp3}")
    print(f"Peak: {db(peak):.2f} dBFS | Duration: {total / SR:.2f}s")
    print("Act RMS comparison (Original -> Master):")
    acts = [
        ("Act 1 Study (12.5..21)", 12.5, 21),
        ("Act 2 Flow (21..33.5)", 21, 33.5),
        ("Act 2 Done LPF (33.5..37)", 33.5, 37),
        ("Act 3 Palettes (37..55)", 37, 55),
        ("Act 4 Catalogue TAMED (55..64)", 55, 64),
        ("Act 5 Profile LPF (64..75)", 64, 75),
        ("Act 6 Pillars FINALE (75..88)", 75, 88),
        ("Act 7 Outro (88..94)", 88, 94),
    ]
    for label, b0, b1 in acts:
        print(f"  {label:32s}  {rms_db(audio, b0, b1):6.2f} dB -> {rms_db(out, b0, b1):6.2f} dB")


if __name__ == "__main__":
    main()
