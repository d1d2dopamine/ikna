import React from "react";
import { Audio, Sequence, interpolate, staticFile } from "remotion";
import { PROMO_CONFIG } from "../config";
import { FPS, beatF } from "../timeline";

/**
 * Promo v4 audio:
 * - Authentic native ikna UI cues (ikna_reveal, ikna_know, ikna_complete, ikna_tap)
 *   synthesized 1:1 from IknaSoundFeedback.kt and frame-aligned to real UI clicks!
 * - Restrained peak-normalized (-1.0 dB) Freesound CC0 transitions & impacts.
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
  // Act 1: Hook -> 3D Onboarding (beat 5) -> Study Card Close-up (beat 12)
  { name: "whoosh_cinematic", peakAt: beatF(5), volume: 0.68, note: "Act 1 3D onboarding reveal" },
  { name: "whoosh_fast", peakAt: beatF(12), volume: 0.56, note: "Act 1 enter Study Card close-up" },
  // Exact frame of answer reveal inside study_card1.mp4 (frame 91 / 0.71 = +128f after beat 12)
  { name: "ikna_reveal", peakAt: beatF(12) + 128, volume: 0.8, note: "Act 1 native ikna REVEAL answer" },
  // Exact frame of card rating inside study_card1.mp4 (frame 145 / 0.71 = +204f after beat 12)
  { name: "ikna_know", peakAt: beatF(12) + 204, volume: 0.76, note: "Act 1 native ikna KNOW card 1" },

  // Act 2: DROP beat 21 keyboard flow -> Done for today (beat 33.5)
  { name: "low_thud", peakAt: beatF(21), volume: 0.86, note: "Act 2 DROP beat 21 impact" },
  { name: "ikna_know", peakAt: beatF(22), volume: 0.74, note: "Act 2 native ikna KNOW flow 1" },
  { name: "ikna_know", peakAt: beatF(25), volume: 0.72, note: "Act 2 native ikna KNOW flow 2" },
  { name: "ikna_know", peakAt: beatF(28), volume: 0.7, note: "Act 2 native ikna KNOW flow 3" },
  { name: "ikna_complete", peakAt: beatF(33.5), volume: 0.88, note: "Act 2 native ikna COMPLETE marimba" },

  // Act 3: 12 Calm Palettes (beats 40..55, step = 2.5 beats)
  { name: "whoosh_fast", peakAt: beatF(40), volume: 0.6, note: "Act 3 enter Look palettes" },
  { name: "click_a", peakAt: beatF(42.5), volume: 0.7, note: "Act 3 palette -> ROSE" },
  { name: "click_b", peakAt: beatF(45), volume: 0.7, note: "Act 3 palette -> FROST" },
  { name: "click_a", peakAt: beatF(47.5), volume: 0.72, note: "Act 3 palette -> ULTRAVIOLET" },
  { name: "click_b", peakAt: beatF(50), volume: 0.7, note: "Act 3 palette -> EMBER" },
  { name: "click_a", peakAt: beatF(52.5), volume: 0.72, note: "Act 3 palette -> MOSS" },

  // Act 4: Built-in Catalogue close-up (beat 58) -> instant 1440 cards jump-cut (beat 61)
  { name: "whoosh_fast", peakAt: beatF(58), volume: 0.56, note: "Act 4 enter Catalogue" },
  { name: "whoosh_fast", peakAt: beatF(61), volume: 0.76, note: "Act 4 instant install jump-cut" },
  { name: "ikna_complete", peakAt: beatF(61) + 2, volume: 0.82, note: "Act 4 deck installed marimba" },

  // Act 5: Live Profile -> Analytics click (frame 116 / 1.15 = +101f after beat 67)
  { name: "whoosh_fast", peakAt: beatF(67), volume: 0.58, note: "Act 5 enter Profile close-up" },
  { name: "ikna_tap", peakAt: beatF(67) + 101, volume: 0.76, note: "Act 5 Profile -> Analytics tab click" },

  // Act 6: Pure Typographic Pillars on the beat (75, 78.25, 81.5, 84.75)
  { name: "low_thud", peakAt: beatF(75), volume: 0.76, note: "Act 6 FSRS-6 hit" },
  { name: "click_a", peakAt: beatF(78.25), volume: 0.68, note: "Act 6 100% offline hit" },
  { name: "click_b", peakAt: beatF(81.5), volume: 0.68, note: "Act 6 No accounts hit" },
  { name: "low_thud", peakAt: beatF(84.75), volume: 0.72, note: "Act 6 Free & Open Source hit" },

  // Act 7: Grand Editorial Finale locked on Beat 88 chord
  { name: "whoosh_cinematic", peakAt: beatF(88) - 4, volume: 0.64, note: "Act 7 finale light swell" },
  { name: "low_thud", peakAt: beatF(88), volume: 0.9, note: "Act 7 finale logo lock on chord" },
];

const DUCK_BEATS = [5, 21, 33.5, 61, 75, 88];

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
