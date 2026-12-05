import React from "react";
import { Easing, interpolate, useCurrentFrame } from "remotion";
import { OVERLAP } from "../timeline";
import { TOKENS } from "./Look";

const easeOut = Easing.bezier(0.22, 1, 0.36, 1);
const easeIn = Easing.bezier(0.55, 0.05, 0.78, 0.25);

/**
 * Clean editorial crossfade + subtle scale breath between acts (no harsh whip-cuts).
 */
export const SceneTransition: React.FC<{
  children: React.ReactNode;
  durationInFrames: number;
  fadeIn?: boolean;
  fadeOut?: boolean;
}> = ({ children, durationInFrames, fadeIn = true, fadeOut = true }) => {
  const frame = useCurrentFrame();

  const inP = fadeIn
    ? interpolate(frame, [0, OVERLAP], [0, 1], {
        extrapolateLeft: "clamp",
        extrapolateRight: "clamp",
        easing: easeOut,
      })
    : 1;

  const outP = fadeOut
    ? interpolate(frame, [durationInFrames - OVERLAP, durationInFrames], [0, 1], {
        extrapolateLeft: "clamp",
        extrapolateRight: "clamp",
        easing: easeIn,
      })
    : 0;

  const opacity = inP * (1 - outP);
  const scaleIn = interpolate(inP, [0, 1], [1.018, 1]);
  const scaleOut = interpolate(outP, [0, 1], [1, 0.985]);

  return (
    <div
      style={{
        position: "absolute",
        inset: 0,
        opacity,
        transform: `scale(${scaleIn * scaleOut})`,
      }}
    >
      {children}
    </div>
  );
};

/**
 * Clean, high-readability product showcase frame.
 * - Default width = 1760px (92% of 1920px canvas) so the product is HUGE and crisp
 * - Flat 0° by default for reading real UI; supports intentional 3D perspective when earned
 * - Neutral hairline border + natural dark drop shadow (zero neon rim glow, zero repetitive sheen!)
 * - Pixel-exact focal zoom (focusX, focusY) clamped to 1920x1080 source so edges never show gaps
 */
export const ProductFrame: React.FC<{
  children: React.ReactNode;
  width?: number;
  /** Optional explicit height (defaults to exact 16:9 of width; set for clean workspace crops) */
  height?: number;
  offsetX?: number;
  offsetY?: number;
  rotateX?: number;
  rotateY?: number;
  translateZ?: number;
  scale?: number;
  zoom?: number;
  focusX?: number;
  focusY?: number;
  borderRadius?: number;
  opacity?: number;
}> = ({
  children,
  width = 1760,
  height: explicitHeight,
  offsetX = 0,
  offsetY = 0,
  rotateX = 0,
  rotateY = 0,
  translateZ = 0,
  scale = 1,
  zoom = 1,
  focusX = 0.5,
  focusY = 0.5,
  borderRadius = 18,
  opacity = 1,
}) => {
  const height = explicitHeight ?? Math.round((width * 9) / 16);
  const baseScale = Math.max(width / 1920, height / 1080);
  const effScale = baseScale * zoom;
  const scaledW = 1920 * effScale;
  const scaledH = 1080 * effScale;

  const rawTx = width / 2 - focusX * scaledW;
  const rawTy = height / 2 - focusY * scaledH;
  const tx = Math.min(0, Math.max(width - scaledW, rawTx));
  const ty = Math.min(0, Math.max(height - scaledH, rawTy));

  const isTilted = Math.abs(rotateX) + Math.abs(rotateY) > 0.4;
  const edgeX = -rotateY * 0.4;
  const edgeY = Math.max(2, 5 + rotateX * 0.35);

  return (
    <div
      style={{
        position: "absolute",
        inset: 0,
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        perspective: 1650,
        opacity,
      }}
    >
      <div
        style={{
          position: "relative",
          width,
          height,
          transform: `translate3d(${offsetX}px, ${offsetY}px, ${translateZ}px) scale(${scale}) rotateX(${rotateX}deg) rotateY(${rotateY}deg)`,
          transformStyle: "preserve-3d",
        }}
      >
        {/* Subtle physical slab edge ONLY during intentional 3D perspective shots */}
        {isTilted && (
          <div
            style={{
              position: "absolute",
              inset: 0,
              borderRadius: borderRadius + 1,
              background: "linear-gradient(145deg, #2D2A25 0%, #141311 100%)",
              transform: `translate3d(${edgeX}px, ${edgeY}px, -5px)`,
              border: "1px solid rgba(236, 231, 220, 0.08)",
            }}
          />
        )}

        {/* Main crisp 16:9 display surface */}
        <div
          style={{
            position: "absolute",
            inset: 0,
            borderRadius,
            overflow: "hidden",
            background: TOKENS.bg,
            border: `1px solid ${TOKENS.hairline}`,
            boxShadow: "0 42px 110px rgba(0, 0, 0, 0.72), 0 8px 28px rgba(0, 0, 0, 0.42)",
          }}
        >
          <div
            style={{
              position: "absolute",
              top: 0,
              left: 0,
              width: 1920,
              height: 1080,
              transformOrigin: "0 0",
              transform: `translate3d(${tx}px, ${ty}px, 0) scale(${effScale})`,
            }}
          >
            {children}
          </div>
        </div>
      </div>
    </div>
  );
};
