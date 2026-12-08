import React from "react";
import {
  Easing,
  Img,
  OffthreadVideo,
  Sequence,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from "remotion";
import {
  AndroidColorLogo,
  GitHubLogo,
  LinuxColorLogo,
  WindowsColorLogo,
} from "../components/BrandLogos";
import {
  EditorialIntertitle,
  IknaWordmarkBrand,
  StudioBackdrop,
  TOKENS,
} from "../components/Look";
import { ProductFrame, SceneTransition } from "../components/Stage3D";
import { PROMO_CONFIG } from "../config";
import { SHOTS, localBeat } from "../timeline";

const smooth = Easing.bezier(0.22, 1, 0.36, 1);

/* ============================================================================
 * ACT 1 · HOOK -> 3D ONBOARDING (ACCENT #1) -> INTERTITLE -> STUDY CARD CLOSE-UP
 * (0.00s -> 11.10s, beats 0..21)
 * ========================================================================== */
export const SceneIntroAndStudy: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s1_intro_study.to - SHOTS.s1_intro_study.from;

  const onbStart = localBeat(SHOTS.s1_intro_study.from, 4);      // 2.45s
  const title2Start = localBeat(SHOTS.s1_intro_study.from, 12);  // 6.52s (4.07s calm live onboarding flow: Slide 2 -> 3 -> 4 -> Start)
  const cardStart = localBeat(SHOTS.s1_intro_study.from, 14.5);  // 7.79s

  // 3D Accent #1: clean establishing entrance of LIVE onboarding flow (Slide 2 -> NEXT -> Slide 3 -> NEXT -> Slide 4 -> START)
  const onbIn = spring({
    frame: Math.max(0, frame - onbStart),
    fps,
    config: { damping: 200, stiffness: 105 },
  });
  const onbOut = interpolate(frame, [title2Start - 10, title2Start + 8], [1, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const onbRotX = interpolate(onbIn, [0, 1], [11, 1.5]);
  const onbRotY = interpolate(frame, [onbStart, title2Start], [-7, 3], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: smooth,
  });

  // Flat 0-deg Close-up of real Study Card 1 (1540x990 workspace crop so card + buttons + UNDO toast stay 100% whole, zero sidebar!)
  const cardIn = spring({
    frame: Math.max(0, frame - cardStart),
    fps,
    config: { damping: 200, stiffness: 115 },
  });
  const cardZoom = interpolate(frame, [cardStart, dur], [1.18, 1.21], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  return (
    <SceneTransition durationInFrames={dur} fadeIn={false} fadeOut={true}>
      <StudioBackdrop lightOpacity={0.2} lightY={46} />

      {/* Opening Hook (beats 0..5) */}
      <EditorialIntertitle
        line1="Language learning"
        line2="without noise."
        fontSize={98}
        startFrame={0}
        endFrame={onbStart}
        staggerFrames={18}
      />

      {/* 3D Accent #1: LIVE onboarding walkthrough (Slide 2 -> 3 -> 4 -> START, beats 4..12) */}
      {frame >= onbStart && frame <= title2Start + 10 && (
        <Sequence from={onbStart} durationInFrames={title2Start - onbStart + 10} layout="none">
          <ProductFrame
            width={1760}
            rotateX={onbRotX}
            rotateY={onbRotY}
            translateZ={interpolate(onbIn, [0, 1], [-150, 0])}
            scale={interpolate(onbIn, [0, 1], [0.92, 1.0])}
            zoom={interpolate(frame, [onbStart, title2Start], [1.1, 1.15], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
            opacity={onbIn * onbOut}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/onb_flow.mp4`)}
              playbackRate={0.87}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}

      {/* Clean Intertitle before Card Close-up (beats 12..14.5) */}
      <EditorialIntertitle
        line1="One card."
        line2="Full focus."
        fontSize={94}
        startFrame={title2Start}
        endFrame={cardStart}
        staggerFrames={8}
      />

      {/* Flat 0-deg Close-up of real Study Card 1 (German -> English, beats 14.5..21) */}
      {frame >= cardStart && (
        <Sequence from={cardStart} durationInFrames={dur - cardStart} layout="none">
          <ProductFrame
            width={1540}
            height={990}
            scale={interpolate(cardIn, [0, 1], [0.96, 1.0])}
            zoom={cardZoom}
            focusX={0.628}
            focusY={0.52}
            opacity={interpolate(frame, [cardStart, cardStart + 12], [0, 1], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/study_card1.mp4`)}
              playbackRate={0.96}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}
    </SceneTransition>
  );
};

/* ============================================================================
 * ACT 2 · DROP BEAT 21 KEYBOARD FLOW -> INTERTITLE -> DONE FOR TODAY CLOSE-UP
 * (10.83s -> 19.23s, beats 21..37)
 * ========================================================================== */
export const SceneFlowAndDone: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s2_flow_done.to - SHOTS.s2_flow_done.from;

  const dropF = localBeat(SHOTS.s2_flow_done.from, 21);      // beat 21 DROP!
  const titleDoneF = localBeat(SHOTS.s2_flow_done.from, 31); // beat 31 intertitle
  const doneF = localBeat(SHOTS.s2_flow_done.from, 33.5);    // beat 33.5 "That is all for today"

  const dropPunch = spring({
    frame: Math.max(0, frame - dropF),
    fps,
    config: { damping: 20, stiffness: 170 },
  });
  const flowOut = interpolate(frame, [titleDoneF - 10, titleDoneF + 6], [1, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  const doneIn = spring({
    frame: Math.max(0, frame - doneF),
    fps,
    config: { damping: 200, stiffness: 110 },
  });

  return (
    <SceneTransition durationInFrames={dur} fadeIn={true} fadeOut={true}>
      <StudioBackdrop
        lightOpacity={frame >= doneF ? 0.24 : 0.18}
        lightX={frame >= doneF ? 50 : 54}
        lightY={45}
      />

      {/* DROP: Crisp readable Close-up of 60fps keyboard flow (1540x990 so card + Show answer + UNDO toast all stay 100% whole!) */}
      {frame <= titleDoneF + 8 && (
        <Sequence from={0} durationInFrames={titleDoneF + 8} layout="none">
          <ProductFrame
            width={1540}
            height={990}
            scale={interpolate(dropPunch, [0, 1], [1.04, 1.0])}
            zoom={interpolate(frame, [dropF, titleDoneF], [1.18, 1.21], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
            focusX={0.628}
            focusY={0.52}
            opacity={flowOut}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/study_flow.mp4`)}
              playbackRate={2.02}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}

      {/* Clean Intertitle (beats 31..33.5) */}
      <EditorialIntertitle
        line1="Finite daily plan."
        line2="Zero burnout."
        fontSize={92}
        startFrame={titleDoneF}
        endFrame={doneF}
        staggerFrames={8}
      />

      {/* Calm flat 0-deg Close-up of "That is all for today" (beats 33.5..37) */}
      {frame >= doneF && (
        <ProductFrame
          width={1780}
          scale={interpolate(doneIn, [0, 1], [0.97, 1.0])}
          zoom={interpolate(frame, [doneF, dur], [1.4, 1.47], {
            extrapolateLeft: "clamp",
            extrapolateRight: "clamp",
          })}
          focusX={0.622}
          focusY={0.48}
          opacity={interpolate(frame, [doneF, doneF + 12], [0, 1], {
            extrapolateLeft: "clamp",
            extrapolateRight: "clamp",
          })}
        >
          <Img
            src={staticFile(`${PROMO_CONFIG.mediaDir}/still_done.png`)}
            style={{ width: 1920, height: 1080, display: "block" }}
          />
        </ProductFrame>
      )}
    </SceneTransition>
  );
};

/* ============================================================================
 * ACT 3 · 12 CALM PALETTES — INTERTITLE -> 3D ACCENT #2 (LIVE 60FPS WALKTHROUGH)
 * (18.97s -> 28.38s, beats 37..55)
 * ========================================================================== */
const LIVE_PALETTE_ACCENTS = [
  { atFrame: 0, accent: "#D97757" },   // COFFEE
  { atFrame: 35, accent: "#D4708C" },  // ROSE
  { atFrame: 66, accent: "#7B8FB2" },  // INK
  { atFrame: 103, accent: "#7D9B76" }, // LIBRARY
  { atFrame: 148, accent: "#6BA4D9" }, // FROST
  { atFrame: 189, accent: "#9D78E0" }, // ULTRAVIOLET
  { atFrame: 230, accent: "#5FA8B2" }, // LAGOON
  { atFrame: 269, accent: "#6CC07F" }, // PHOSPHOR
  { atFrame: 302, accent: "#E0864B" }, // EMBER
  { atFrame: 342, accent: "#B57BB5" }, // PLUM
  { atFrame: 384, accent: "#A3A3A3" }, // ZERO
  { atFrame: 421, accent: "#8BAE66" }, // MOSS
] as const;

export const SceneThemesV4: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s3_themes.to - SHOTS.s3_themes.from;

  const titleStart = localBeat(SHOTS.s3_themes.from, 37);
  const showStart = localBeat(SHOTS.s3_themes.from, 40); // 1.53s intertitle -> live 12-palette walkthrough!

  const rel = Math.max(0, frame - showStart);
  let activeAccent: string = TOKENS.accent;
  for (const p of LIVE_PALETTE_ACCENTS) {
    if (rel >= p.atFrame) activeAccent = p.accent;
  }

  const showIn = spring({
    frame: Math.max(0, frame - showStart),
    fps,
    config: { damping: 200, stiffness: 105 },
  });

  // 3D Accent #2: gentle, classy editorial sweep across LIVE 60fps Look palette switching
  const rotY = interpolate(frame, [showStart, dur], [-8, 7], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const rotX = interpolate(frame, [showStart, dur], [4, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  return (
    <SceneTransition durationInFrames={dur} fadeIn={true} fadeOut={true}>
      <StudioBackdrop
        lightColor={frame >= showStart ? activeAccent : TOKENS.accent}
        lightOpacity={frame >= showStart ? 0.25 : 0.18}
        lightX={52}
        lightY={45}
      />

      {/* Clean Intertitle (beats 37..40) */}
      <EditorialIntertitle
        line1="12 calm palettes."
        line2="Made for long sessions."
        fontSize={88}
        startFrame={titleStart}
        endFrame={showStart}
        staggerFrames={8}
      />

      {/* 3D Accent #2: LIVE 60fps 12-palette switching from Showcase capture (beats 40..55) */}
      {frame >= showStart && (
        <Sequence from={showStart} durationInFrames={dur - showStart} layout="none">
          <ProductFrame
            width={1720}
            rotateX={rotX}
            rotateY={rotY}
            scale={interpolate(showIn, [0, 1], [0.95, 1.0])}
            zoom={1.34}
            focusX={0.635}
            focusY={0.43}
            opacity={interpolate(frame, [showStart, showStart + 12], [0, 1], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/palettes_live.mp4`)}
              playbackRate={1.47}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}
    </SceneTransition>
  );
};

/* ============================================================================
 * ACT 4 · BUILT-IN DECK CATALOGUE — INTERTITLE -> FLAT 0-DEG CLOSE-UP JUMP-CUT
 * (28.12s -> 32.96s, beats 55..64)
 * ========================================================================== */
export const SceneCatalogueV4: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s4_catalogue.to - SHOTS.s4_catalogue.from;

  const titleStart = localBeat(SHOTS.s4_catalogue.from, 55);
  const pickStart = localBeat(SHOTS.s4_catalogue.from, 58); // 1.53s intertitle
  const doneStart = localBeat(SHOTS.s4_catalogue.from, 61); // instant 1440 cards jump-cut!

  const pickIn = spring({
    frame: Math.max(0, frame - pickStart),
    fps,
    config: { damping: 200, stiffness: 120 },
  });
  const donePop = spring({
    frame: Math.max(0, frame - doneStart),
    fps,
    config: { damping: 24, stiffness: 180 },
  });

  const mossAccent = "#8BAE66";

  return (
    <SceneTransition durationInFrames={dur} fadeIn={true} fadeOut={true}>
      <StudioBackdrop lightColor={mossAccent} lightOpacity={0.2} lightY={45} />

      {/* Clean Intertitle (beats 55..58) */}
      <EditorialIntertitle
        line1="Built-in decks."
        line2="Installed in one click."
        accentColor={mossAccent}
        fontSize={88}
        startFrame={titleStart}
        endFrame={pickStart}
        staggerFrames={8}
      />

      {/* Flat 0-deg Close-up: picking deck (beats 58..61) */}
      {frame >= pickStart && frame < doneStart && (
        <Sequence from={pickStart} durationInFrames={doneStart - pickStart} layout="none">
          <ProductFrame
            width={1780}
            scale={interpolate(pickIn, [0, 1], [0.96, 1.0])}
            zoom={1.36}
            focusX={0.625}
            focusY={0.44}
            opacity={interpolate(frame, [pickStart, pickStart + 10], [0, 1], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/cat_pick.mp4`)}
              playbackRate={1.15}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}

      {/* Flat 0-deg Close-up: instant "Done. Cards in the deck: 3000" (beats 61..64) */}
      {frame >= doneStart && (
        <Sequence from={doneStart} durationInFrames={dur - doneStart} layout="none">
          <ProductFrame
            width={1780}
            scale={interpolate(donePop, [0, 1], [1.028, 1.0])}
            zoom={interpolate(frame, [doneStart, dur], [1.36, 1.4], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
            focusX={0.625}
            focusY={0.422}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/cat_done.mp4`)}
              playbackRate={1.05}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}
    </SceneTransition>
  );
};

/* ============================================================================
 * ACT 5 · LIVE PROFILE & HONEST ANALYTICS — INTERTITLE -> FLAT 0-DEG CLOSE-UP
 * (32.69s -> 38.55s, beats 64..75)
 * ========================================================================== */
export const SceneProfileV4: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s5_profile.to - SHOTS.s5_profile.from;

  const titleStart = localBeat(SHOTS.s5_profile.from, 64);
  const profStart = localBeat(SHOTS.s5_profile.from, 66.5); // 1.27s intertitle -> 4.32s calm live Profile + Analytics!

  const profIn = spring({
    frame: Math.max(0, frame - profStart),
    fps,
    config: { damping: 200, stiffness: 115 },
  });

  return (
    <SceneTransition durationInFrames={dur} fadeIn={true} fadeOut={true}>
      <StudioBackdrop lightColor={TOKENS.accent} lightOpacity={0.2} lightY={44} />

      {/* Clean Intertitle (beats 64..66.5) */}
      <EditorialIntertitle
        line1="Honest progress."
        line2="No streaks."
        fontSize={92}
        startFrame={titleStart}
        endFrame={profStart}
        staggerFrames={8}
      />

      {/* Flat 0-deg Full-Workspace Close-up of populated Showcase Profile -> Analytics (beats 66.5..75) */}
      {frame >= profStart && (
        <Sequence from={profStart} durationInFrames={dur - profStart} layout="none">
          <ProductFrame
            width={1460}
            height={1010}
            scale={interpolate(profIn, [0, 1], [0.96, 1.0])}
            zoom={interpolate(frame, [profStart, dur], [1.09, 1.13], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
            focusX={0.629}
            focusY={0.448}
            opacity={interpolate(frame, [profStart, profStart + 12], [0, 1], {
              extrapolateLeft: "clamp",
              extrapolateRight: "clamp",
            })}
          >
            <OffthreadVideo
              src={staticFile(`${PROMO_CONFIG.mediaDir}/profile_live.mp4`)}
              playbackRate={0.78}
              style={{ width: 1920, height: 1080 }}
            />
          </ProductFrame>
        </Sequence>
      )}
    </SceneTransition>
  );
};

/* ============================================================================
 * ACT 6 · PURE TYPOGRAPHIC RHYTHM ON THE BEAT — ZERO AI BENTO!
 * (38.29s -> 45.16s, beats 75..88)
 * ========================================================================== */
interface PillarSlide {
  fromBeat: number;
  toBeat: number;
  hero: string;
  heroColor: string;
  heroSize: number;
  sub: string;
  subColor: string;
  subSize: number;
  subMono?: boolean;
}

const PILLARS: PillarSlide[] = [
  {
    fromBeat: 75,
    toBeat: 78.25,
    hero: "FSRS-6",
    heroColor: TOKENS.accent,
    heroSize: 144,
    sub: "Adaptive spaced repetition.",
    subColor: TOKENS.ink,
    subSize: 46,
  },
  {
    fromBeat: 78.25,
    toBeat: 81.5,
    hero: "100% offline.",
    heroColor: TOKENS.ink,
    heroSize: 122,
    sub: "Your decks stay on your device.",
    subColor: TOKENS.muted,
    subSize: 44,
  },
  {
    fromBeat: 81.5,
    toBeat: 84.75,
    hero: "No accounts.",
    heroColor: TOKENS.ink,
    heroSize: 112,
    sub: "No ads. No tracking.",
    subColor: TOKENS.accent,
    subSize: 102,
  },
  {
    fromBeat: 84.75,
    toBeat: 88,
    hero: "Free & Open Source.",
    heroColor: TOKENS.ink,
    heroSize: 110,
    sub: "WINDOWS  ·  LINUX  ·  ANDROID",
    subColor: TOKENS.muted,
    subSize: 30,
    subMono: true,
  },
];

export const ScenePillarsV4: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s6_pillars.to - SHOTS.s6_pillars.from;

  return (
    <SceneTransition durationInFrames={dur} fadeIn={true} fadeOut={true}>
      <StudioBackdrop lightColor={TOKENS.accent} lightOpacity={0.22} lightY={46} />

      {PILLARS.map((slide, idx) => {
        const s = localBeat(SHOTS.s6_pillars.from, slide.fromBeat);
        const e = localBeat(SHOTS.s6_pillars.from, slide.toBeat);
        if (frame < s - 2 || frame > e + 10) return null;

        const t = Math.max(0, frame - s);
        const p1 = spring({ frame: t, fps, config: { damping: 200, stiffness: 150 } });
        const p2 = spring({
          frame: Math.max(0, t - 6),
          fps,
          config: { damping: 200, stiffness: 140 },
        });
        const fadeOut =
          idx < PILLARS.length - 1
            ? interpolate(frame, [e - 8, e + 4], [1, 0], {
                extrapolateLeft: "clamp",
                extrapolateRight: "clamp",
              })
            : 1;
        const scaleBreath = interpolate(t, [0, Math.max(1, e - s)], [0.985, 1.025], {
          extrapolateLeft: "clamp",
          extrapolateRight: "clamp",
        });

        return (
          <div
            key={slide.hero}
            style={{
              position: "absolute",
              inset: 0,
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              justifyContent: "center",
              gap: slide.subSize > 80 ? 10 : 18,
              padding: "0 120px",
              textAlign: "center",
              opacity: fadeOut,
              transform: `scale(${scaleBreath})`,
            }}
          >
            <div
              style={{
                fontFamily: TOKENS.fontSans,
                fontSize: slide.heroSize,
                fontWeight: 600,
                color: slide.heroColor,
                letterSpacing: "-0.03em",
                lineHeight: 1.04,
                opacity: p1,
                transform: `translate3d(0, ${interpolate(p1, [0, 1], [28, 0])}px, 0)`,
              }}
            >
              {slide.hero}
            </div>
            <div
              style={{
                fontFamily: slide.subMono ? TOKENS.fontMono : TOKENS.fontSans,
                fontSize: slide.subSize,
                fontWeight: slide.subSize > 80 ? 600 : 500,
                color: slide.subColor,
                letterSpacing: slide.subMono ? "0.14em" : "-0.02em",
                lineHeight: 1.12,
                opacity: p2,
                transform: `translate3d(0, ${interpolate(p2, [0, 1], [22, 0])}px, 0)`,
              }}
            >
              {slide.sub}
            </div>
          </div>
        );
      })}
    </SceneTransition>
  );
};

/* ============================================================================
 * ACT 7 · GRAND EDITORIAL FINALE — PURE STUDIO LIGHT + OFFICIAL COLOR LOGOS
 * (45.03s -> 48.55s, exact Beat 88 chord lock!)
 * ========================================================================== */
export const SceneOutroV4: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const dur = SHOTS.s7_outro.to - SHOTS.s7_outro.from;

  const chordF = 8; // exact beat 88!
  const logoP = spring({
    frame: Math.max(0, frame - chordF),
    fps,
    config: { damping: 24, stiffness: 120 },
  });
  const verP = spring({
    frame: Math.max(0, frame - chordF - 8),
    fps,
    config: { damping: 200, stiffness: 120 },
  });
  const urlP = spring({
    frame: Math.max(0, frame - chordF - 15),
    fps,
    config: { damping: 200, stiffness: 120 },
  });
  const osP = [0, 1, 2].map((i) =>
    spring({
      frame: Math.max(0, frame - chordF - 20 - i * 5),
      fps,
      config: { damping: 22, stiffness: 145 },
    })
  );

  // Warm studio light swell on the finale chord (zero muddy corner tiles!)
  const swellOpacity = interpolate(frame, [chordF, chordF + 14, chordF + 75], [0, 0.42, 0.24], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const slowDrift = interpolate(frame, [chordF, dur], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const endFade = interpolate(frame, [dur - 22, dur], [1, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  return (
    <div style={{ position: "absolute", inset: 0, opacity: endFade }}>
      <StudioBackdrop lightOpacity={0.26} lightX={50} lightY={44} />

      {/* Warm chord light bloom centered behind wordmark */}
      <div
        style={{
          position: "absolute",
          inset: 0,
          background:
            "radial-gradient(ellipse 48% 42% at 50% 42%, rgba(217,119,87,0.48) 0%, rgba(217,119,87,0.12) 48%, transparent 74%)",
          opacity: swellOpacity,
          pointerEvents: "none",
        }}
      />

      {/* Perfectly centered editorial hero stack */}
      <div
        style={{
          position: "absolute",
          inset: 0,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          justifyContent: "center",
          gap: 28,
        }}
      >
        {/* Strictly centered ikna wordmark + version directly centered below */}
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 16,
            opacity: logoP,
            transform: `scale(${interpolate(logoP, [0, 1], [0.88, 1.0 + 0.025 * slowDrift])}) translate3d(0, ${interpolate(
              logoP,
              [0, 1],
              [22, 0]
            )}px, 0)`,
          }}
        >
          <IknaWordmarkBrand height={176} />
          <div
            style={{
              fontFamily: TOKENS.fontMono,
              fontSize: 22,
              fontWeight: 600,
              letterSpacing: "0.16em",
              color: TOKENS.accent,
              opacity: verP,
              transform: `translate3d(0, ${interpolate(verP, [0, 1], [10, 0])}px, 0)`,
            }}
          >
            {PROMO_CONFIG.appVersion}  ·  {PROMO_CONFIG.taglineLicense}
          </div>
        </div>

        {/* Clean matte GitHub CTA (zero neon glow!) */}
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 16,
            fontFamily: TOKENS.fontMono,
            fontSize: 34,
            fontWeight: 600,
            color: TOKENS.ink,
            padding: "14px 32px",
            borderRadius: 12,
            background: "rgba(35, 33, 29, 0.88)",
            border: `1px solid ${TOKENS.hairline}`,
            opacity: urlP,
            transform: `translate3d(0, ${interpolate(urlP, [0, 1], [14, 0])}px, 0)`,
            marginTop: 6,
          }}
        >
          <GitHubLogo size={34} color={TOKENS.ink} />
          <span>{PROMO_CONFIG.repoSlug}</span>
        </div>

        {/* Official full-color OS logos directly on open space — ZERO wrapper boxes! */}
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 48,
            marginTop: 10,
          }}
        >
          {[
            { key: "win", el: <WindowsColorLogo size={42} /> },
            { key: "lin", el: <LinuxColorLogo size={48} /> },
            { key: "and", el: <AndroidColorLogo size={48} /> },
          ].map((item, i) => (
            <div
              key={item.key}
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                opacity: osP[i],
                transform: `translate3d(0, ${interpolate(osP[i], [0, 1], [18, 0])}px, 0) scale(${interpolate(
                  osP[i],
                  [0, 1],
                  [0.88, 1]
                )})`,
              }}
            >
              {item.el}
            </div>
          ))}
        </div>
      </div>

      {/* Subtle music credit at bottom */}
      <div
        style={{
          position: "absolute",
          left: 0,
          right: 0,
          bottom: 30,
          display: "flex",
          justifyContent: "center",
          fontFamily: TOKENS.fontMono,
          fontSize: 20,
          color: TOKENS.muted,
          opacity: urlP * 0.68,
          letterSpacing: "0.04em",
        }}
      >
        {PROMO_CONFIG.musicCredit}
      </div>
    </div>
  );
};
