import React from "react";
import { Audio, Sequence, interpolate, staticFile } from "remotion";
import { PROMO_CONFIG } from "../config";
import { FPS, beatF } from "../timeline";

/**
 * Promo v5 audio:
 * - Code-mastered continuous BGM (PROMO_CONFIG.bgmFile via scripts/master_bgm.py):
 *   zero-phase 680 Hz LPF breathing pockets on Act 2 Done (-3.0 dB) and Act 5 Profile (-3.2 dB),
 *   Mid/Side vocal-chop taming on Act 4 Catalogue (-5.5 dB), untouched finale (0:38..0:48).
 * - Authentic native ikna UI cues (ikna_reveal, ikna_know, ikna_complete, ikna_tap)
 *   synthesized 1:1 from IknaSoundFeedback.kt and frame-pinned to real UI clicks.
 * - Restrained swoosh diet (-4..-6 dB) with kick-cut silence on beats 40, 58, and 66.5.
 */
const PEAK_OFFSET_SEC = {
  whoosh_cinematic: 0.616,
  whoosh_fast: 0.294,
  low_thud: 0.01,
  click_a: 0.006,
  click_b: 0.002,
  ikna_tap: 0.003,
  ikna_reveal: 0.006,
  ikna_know: 0.004,
  ikna_complete: 0.01,
} as const;

type SfxName = keyof typeof PEAK_OFFSET_SEC;

interface SfxCue {
  name: SfxName;
  peakAt: number;
  volume: number;
  durationFrames?: number;
  note: string;
}

const SFX_CUES: SfxCue[] = [
  // Act 1: Hook -> LIVE 3D Onboarding walkthrough (beat 4..12) -> Study Card Close-up (beat 14.5)
  { name: "whoosh_cinematic", peakAt: beatF(4), volume: 0.34, note: "Act 1 soft 3D onboarding reveal (-6 dB)" },
  // Exact clicks inside onb_flow.mp4 (playbackRate 0.87, trimmed strictly before main window): f62->+71, f136->+156, f205->+236
  { name: "ikna_tap", peakAt: beatF(4) + 71, volume: 0.62, note: "Act 1 onboarding NEXT (Slide 2 -> 3)" },
  { name: "ikna_tap", peakAt: beatF(4) + 156, volume: 0.62, note: "Act 1 onboarding NEXT (Slide 3 -> 4)" },
  { name: "ikna_know", peakAt: beatF(4) + 236, volume: 0.72, note: "Act 1 onboarding START click" },
  { name: "whoosh_fast", peakAt: beatF(14.5), volume: 0.24, note: "Act 1 gentle enter Study Card close-up" },
  // Exact clicks inside study_card1.mp4 (playbackRate 0.96): f77->+80, f139->+145
  { name: "ikna_reveal", peakAt: beatF(14.5) + 80, volume: 0.82, note: "Act 1 native ikna REVEAL answer" },
  { name: "ikna_know", peakAt: beatF(14.5) + 145, volume: 0.78, note: "Act 1 native ikna KNOW card 1" },

  // Act 2: DROP beat 21 keyboard flow (frame-pinned to exact answers in study_flow.mp4) -> Done (beat 33.5)
  { name: "low_thud", peakAt: beatF(21), volume: 0.86, note: "Act 2 DROP beat 21 impact" },
  { name: "ikna_know", peakAt: beatF(21) + 27, volume: 0.72, note: "Act 2 native ikna KNOW flow 1" },
  { name: "ikna_know", peakAt: beatF(21) + 81, volume: 0.7, note: "Act 2 native ikna KNOW flow 2" },
  { name: "ikna_know", peakAt: beatF(21) + 124, volume: 0.7, note: "Act 2 native ikna KNOW flow 3" },
  { name: "ikna_know", peakAt: beatF(21) + 170, volume: 0.68, note: "Act 2 native ikna KNOW flow 4" },
  { name: "ikna_know", peakAt: beatF(21) + 222, volume: 0.68, note: "Act 2 native ikna KNOW flow 5" },
  { name: "ikna_complete", peakAt: beatF(33.5), volume: 0.88, note: "Act 2 native ikna COMPLETE marimba (over continuous LPF exhale)" },

  // Act 3: LIVE 12 Calm Palettes (palettes_live.mp4 @ 1.47x, beat 40..55) — exact native tap per live click
  { name: "ikna_tap", peakAt: beatF(40) + 35, volume: 0.5, note: "Act 3 live -> ROSE" },
  { name: "ikna_tap", peakAt: beatF(40) + 66, volume: 0.48, note: "Act 3 live -> INK" },
  { name: "ikna_tap", peakAt: beatF(40) + 103, volume: 0.5, note: "Act 3 live -> LIBRARY" },
  { name: "ikna_tap", peakAt: beatF(40) + 148, volume: 0.5, note: "Act 3 live -> FROST" },
  { name: "ikna_tap", peakAt: beatF(40) + 189, volume: 0.52, note: "Act 3 live -> ULTRAVIOLET" },
  { name: "ikna_tap", peakAt: beatF(40) + 230, volume: 0.5, note: "Act 3 live -> LAGOON" },
  { name: "ikna_tap", peakAt: beatF(40) + 269, volume: 0.5, note: "Act 3 live -> PHOSPHOR" },
  { name: "ikna_tap", peakAt: beatF(40) + 302, volume: 0.5, note: "Act 3 live -> EMBER" },
  { name: "ikna_tap", peakAt: beatF(40) + 342, volume: 0.5, note: "Act 3 live -> PLUM" },
  { name: "ikna_tap", peakAt: beatF(40) + 384, volume: 0.5, note: "Act 3 live -> ZERO" },
  { name: "ikna_know", peakAt: beatF(40) + 421, volume: 0.64, note: "Act 3 live -> MOSS lock" },

  // Act 4: Built-in Catalogue close-up (kick cut at beat 58, no swoosh) -> instant 3000 cards jump-cut (beat 61)
  { name: "ikna_tap", peakAt: beatF(58) + 37, volume: 0.74, note: "Act 4 native ikna TAP expand deck" },
  { name: "whoosh_fast", peakAt: beatF(61), volume: 0.28, note: "Act 4 restrained jump-cut air" },
  { name: "ikna_complete", peakAt: beatF(61) + 2, volume: 0.84, note: "Act 4 deck installed marimba" },

  // Act 5: Live Profile -> Analytics click (kick cut at beat 66.5, no swoosh; frame 77 / 0.78 = +99f after beat 66.5)
  { name: "ikna_tap", peakAt: beatF(66.5) + 99, volume: 0.78, note: "Act 5 Profile -> Analytics tab click" },

  // Act 6: Pure Typographic Pillars on the beat (75, 78.25, 81.5, 84.75) — finale rhythm preserved
  { name: "low_thud", peakAt: beatF(75), volume: 0.76, note: "Act 6 FSRS-6 hit" },
  { name: "click_a", peakAt: beatF(78.25), volume: 0.68, note: "Act 6 100% offline hit" },
  { name: "click_b", peakAt: beatF(81.5), volume: 0.68, note: "Act 6 No accounts hit" },
  { name: "low_thud", peakAt: beatF(84.75), volume: 0.72, note: "Act 6 Free & Open Source hit" },

  // Act 7: Grand Editorial Finale locked on Beat 88 chord
  { name: "whoosh_cinematic", peakAt: beatF(88) - 4, volume: 0.32, note: "Act 7 soft finale light swell" },
  { name: "low_thud", peakAt: beatF(88), volume: 0.9, note: "Act 7 finale logo lock on chord" },
];

const DUCK_BEATS = [4, 21, 33.5, 61, 75, 88];

export const AudioTrack: React.FC<{ bgm: boolean }> = ({ bgm }) => {
  return (
    <>
      {bgm && (
        <Audio
          src={staticFile(PROMO_CONFIG.bgmFile)}
          volume={(f) => {
            let duck = 1.0;
            for (const b of DUCK_BEATS) {
              const bf = beatF(b);
              const dist = Math.abs(f - bf);
              if (dist < 24) {
                const factor = interpolate(dist, [0, 8, 24], [0.76, 0.8, 1.0], {
                  extrapolateRight: "clamp",
                });
                duck = Math.min(duck, factor);
              }
            }
            return 0.56 * duck;
          }}
        />
      )}
      {SFX_CUES.map((cue, idx) => {
        const offsetFrames = Math.round(PEAK_OFFSET_SEC[cue.name] * FPS);
        const startFrame = Math.max(0, cue.peakAt - offsetFrames);
        const trimBefore = Math.max(0, offsetFrames - cue.peakAt);
        return (
          <Sequence
            key={`${cue.name}-${idx}-${cue.peakAt}`}
            from={startFrame}
            durationInFrames={cue.durationFrames ?? 120}
            name={`sfx-${cue.name}-${idx}`}
          >
            <Audio
              src={staticFile(`audio/sfx_norm/${cue.name}.mp3`)}
              volume={cue.volume}
              startFrom={trimBefore}
            />
          </Sequence>
        );
      })}
    </>
  );
};
