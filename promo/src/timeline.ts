/**
 * Promo v5 timeline (Anti-Slop Editorial Cut):
 * 48.55s @ 60fps, 118.00 BPM (beat0 = 0.417s, T = 0.5085s).
 * Clean centered Title -> Big Readable Product Close-up rhythm.
 */
export const FPS = 60;
export const WIDTH = 1920;
export const HEIGHT = 1080;

export const BPM = 118.0;
export const SOURCE_BEAT0 = 0.417;
export const BEAT_INT = 0.5085; // 60 / 118.00s

export const beatT = (n: number): number => SOURCE_BEAT0 + n * BEAT_INT;
export const beatF = (n: number): number => Math.round(beatT(n) * FPS);

export const TOTAL_DURATION_SEC = 48.55;
export const TOTAL_FRAMES = Math.round(TOTAL_DURATION_SEC * FPS); // 2913 frames @ 60fps

export const OVERLAP = 16; // 0.27s clean editorial crossfade

export const SHOTS = {
  // Act 1: Hook -> Live 3D Onboarding Slide 2..4 (Accent #1) -> Intertitle -> Flat 0-deg Close-up Study Card 1
  s1_intro_study: { from: 0, to: beatF(21) },                       // 0.00s -> 11.10s
  // Act 2: DROP Beat 21 Keyboard Flow -> Intertitle -> Flat 0-deg Close-up "That is all for today"
  s2_flow_done: { from: beatF(21) - OVERLAP, to: beatF(37) },       // 10.83s -> 19.23s
  // Act 3: Intertitle -> Live 60fps 12 Calm Palettes (3D Accent #2, ending on Moss)
  s3_themes: { from: beatF(37) - OVERLAP, to: beatF(55) },          // 18.97s -> 28.38s
  // Act 4: Intertitle -> Built-in Catalogue Close-up (instant 3000 cards jump-cut)
  s4_catalogue: { from: beatF(55) - OVERLAP, to: beatF(64) },       // 28.12s -> 32.96s
  // Act 5: Intertitle -> Full-Window Populated Showcase Profile & Honest Analytics
  s5_profile: { from: beatF(64) - OVERLAP, to: beatF(75) },         // 32.69s -> 38.55s
  // Act 6: Pure Typographic Rhythm on the beat (Zero AI Bento, zero repeated claims!)
  s6_pillars: { from: beatF(75) - OVERLAP, to: beatF(88) },         // 38.29s -> 45.16s
  // Act 7: Grand Editorial Finale locked on Beat 88 chord
  s7_outro: { from: beatF(88) - 8, to: TOTAL_FRAMES },              // 45.03s -> 48.55s
} as const;

export const localBeat = (shotFrom: number, n: number): number => beatF(n) - shotFrom;
