import React from "react";
import { Easing, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from "remotion";

/** Authentic ikna Coffee palette tokens */
export const TOKENS = {
  bg: "#181613",
  bgDeep: "#100F0D",
  surface: "#23211D",
  ink: "#ECE7DC",
  muted: "#9E978B",
  accent: "#D97757",
  hairline: "rgba(236, 231, 220, 0.12)",
  fontSans: "'IknaGeologica', 'Segoe UI', system-ui, sans-serif",
  fontMono: "'IknaMono', 'Consolas', monospace",
} as const;

const smoothOut = Easing.bezier(0.22, 1, 0.36, 1);

export const FontStyles: React.FC = () => (
  <style>{`
    @font-face {
      font-family: 'IknaGeologica';
      src: url('${staticFile("fonts/geologica_regular.ttf")}') format('truetype');
      font-weight: 400;
      font-style: normal;
    }
    @font-face {
      font-family: 'IknaGeologica';
      src: url('${staticFile("fonts/geologica_medium.ttf")}') format('truetype');
      font-weight: 500;
      font-style: normal;
    }
    @font-face {
      font-family: 'IknaGeologica';
      src: url('${staticFile("fonts/geologica_semibold.ttf")}') format('truetype');
      font-weight: 600;
      font-style: normal;
    }
    @font-face {
      font-family: 'IknaMono';
      src: url('${staticFile("fonts/ibm_plex_mono_medium.ttf")}') format('truetype');
      font-weight: 500;
      font-style: normal;
    }
    @font-face {
      font-family: 'IknaMono';
      src: url('${staticFile("fonts/ibm_plex_mono_semibold.ttf")}') format('truetype');
      font-weight: 600;
      font-style: normal;
    }
  `}</style>
);

/**
 * Clean, zero-slop studio lighting backdrop in ikna's warm coffee tone:
 * - Deep matte studio base
 * - ONE soft, slowly breathing overhead studio key light (adapts color to active palette)
 * - Subtle edge vignette
 * Zero grids, zero dot lattices, zero diagonal laser beams, zero floating bokeh dust.
 */
export const StudioBackdrop: React.FC<{
  lightColor?: string;
  lightOpacity?: number;
  lightX?: number;
  lightY?: number;
}> = ({
  lightColor = TOKENS.accent,
  lightOpacity = 0.2,
  lightX = 50,
  lightY = 44,
}) => {
  const frame = useCurrentFrame();
  const driftX = lightX + Math.sin(frame * 0.011) * 4.5;
  const driftY = lightY + Math.cos(frame * 0.009) * 3.0;

  return (
    <div
      style={{
        position: "absolute",
        inset: 0,
        background: "linear-gradient(180deg, #171512 0%, #11100E 55%, #0C0B0A 100%)",
        overflow: "hidden",
      }}
    >
      {/* Single soft warm studio key light */}
      <div
        style={{
          position: "absolute",
          inset: 0,
          background: `radial-gradient(ellipse 68% 58% at ${driftX}% ${driftY}%, ${lightColor} 0%, transparent 70%)`,
          opacity: lightOpacity,
          pointerEvents: "none",
        }}
      />

      {/* Subtle cinema edge falloff */}
      <div
        style={{
          position: "absolute",
          inset: 0,
          background:
            "radial-gradient(ellipse 88% 86% at 50% 48%, transparent 54%, rgba(6, 5, 4, 0.58) 100%)",
          pointerEvents: "none",
        }}
      />
    </div>
  );
};

/**
 * Two-layer authentic ikna wordmark rendered via CSS masks (1:1 with the app).
 */
export const IknaWordmarkBrand: React.FC<{
  height: number;
  inkColor?: string;
  accentColor?: string;
  style?: React.CSSProperties;
}> = ({
  height,
  inkColor = TOKENS.ink,
  accentColor = TOKENS.accent,
  style,
}) => {
  const width = Math.round(height * 2.95);
  const maskBase = `url('${staticFile("brand/ikna_wordmark.png")}')`;
  const maskAccent = `url('${staticFile("brand/ikna_wordmark_accent.png")}')`;

  const commonMask: React.CSSProperties = {
    position: "absolute",
    inset: 0,
    WebkitMaskRepeat: "no-repeat",
    maskRepeat: "no-repeat",
    WebkitMaskPosition: "center",
    maskPosition: "center",
    WebkitMaskSize: "contain",
    maskSize: "contain",
  };

  return (
    <div style={{ position: "relative", width, height, ...style }}>
      <div
        style={{
          ...commonMask,
          backgroundColor: inkColor,
          WebkitMaskImage: maskBase,
          maskImage: maskBase,
        }}
      />
      <div
        style={{
          ...commonMask,
          backgroundColor: accentColor,
          WebkitMaskImage: maskAccent,
          maskImage: maskAccent,
        }}
      />
    </div>
  );
};

/**
 * Apple/Raycast-style clean centered intertitle.
 * Shows ONE crisp idea dead-center so the viewer's eye never ping-pongs to corners,
 * then clears cleanly right before the large product close-up enters.
 */
export const EditorialIntertitle: React.FC<{
  line1: string;
  line2?: string;
  accentColor?: string;
  line1Color?: string;
  line2Color?: string;
  fontSize?: number;
  startFrame: number;
  endFrame: number;
  staggerFrames?: number;
}> = ({
  line1,
  line2,
  accentColor = TOKENS.accent,
  line1Color = TOKENS.ink,
  line2Color,
  fontSize = 92,
  startFrame,
  endFrame,
  staggerFrames = 8,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  if (frame < startFrame || frame > endFrame + 14) return null;

  const t = frame - startFrame;
  const dur = endFrame - startFrame;

  const p1 = spring({ frame: t, fps, config: { damping: 200, stiffness: 135 } });
  const p2 = spring({
    frame: Math.max(0, t - staggerFrames),
    fps,
    config: { damping: 200, stiffness: 135 },
  });

  const outOpacity = interpolate(frame, [endFrame - 10, endFrame + 8], [1, 0], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const outLift = interpolate(frame, [endFrame - 10, endFrame + 10], [0, -34], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: smoothOut,
  });
  const breath = interpolate(t, [0, Math.max(1, dur)], [0.985, 1.02], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  return (
    <div
      style={{
        position: "absolute",
        inset: 0,
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        gap: 10,
        padding: "0 120px",
        textAlign: "center",
        opacity: outOpacity,
        transform: `translate3d(0, ${outLift}px, 0) scale(${breath})`,
        pointerEvents: "none",
      }}
    >
      <div
        style={{
          fontFamily: TOKENS.fontSans,
          fontSize,
          fontWeight: 500,
          color: line1Color,
          letterSpacing: "-0.028em",
          lineHeight: 1.06,
          opacity: p1,
          transform: `translate3d(0, ${interpolate(p1, [0, 1], [26, 0])}px, 0)`,
        }}
      >
        {line1}
      </div>
      {line2 && (
        <div
          style={{
            fontFamily: TOKENS.fontSans,
            fontSize,
            fontWeight: 600,
            color: line2Color ?? accentColor,
            letterSpacing: "-0.028em",
            lineHeight: 1.06,
            opacity: p2,
            transform: `translate3d(0, ${interpolate(p2, [0, 1], [26, 0])}px, 0)`,
          }}
        >
          {line2}
        </div>
      )}
    </div>
  );
};
