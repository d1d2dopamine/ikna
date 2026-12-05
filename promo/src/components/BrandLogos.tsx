import React from "react";
import { Img, staticFile } from "remotion";

interface LogoProps {
  size?: number;
}

/** Official full-color Windows 11 logo (Devicon original SVG) */
export const WindowsColorLogo: React.FC<LogoProps> = ({ size = 40 }) => (
  <Img
    src={staticFile("brand/logos/windows.svg")}
    style={{ width: size, height: size, display: "block", objectFit: "contain" }}
  />
);

/** Official full-color Linux Tux penguin logo (Devicon original SVG) */
export const LinuxColorLogo: React.FC<LogoProps> = ({ size = 46 }) => (
  <Img
    src={staticFile("brand/logos/linux.svg")}
    style={{ width: size, height: size, display: "block", objectFit: "contain" }}
  />
);

/** Official full-color green Android logo (Devicon original SVG) */
export const AndroidColorLogo: React.FC<LogoProps> = ({ size = 46 }) => (
  <Img
    src={staticFile("brand/logos/android.svg")}
    style={{ width: size, height: size, display: "block", objectFit: "contain" }}
  />
);

/** Official GitHub Octocat logo */
export const GitHubLogo: React.FC<{ size?: number; color?: string }> = ({
  size = 36,
  color = "#ECE7DC",
}) => (
  <div
    style={{
      width: size,
      height: size,
      backgroundColor: color,
      WebkitMaskImage: `url('${staticFile("brand/logos/github.svg")}')`,
      maskImage: `url('${staticFile("brand/logos/github.svg")}')`,
      WebkitMaskRepeat: "no-repeat",
      maskRepeat: "no-repeat",
      WebkitMaskPosition: "center",
      maskPosition: "center",
      WebkitMaskSize: "contain",
      maskSize: "contain",
      flexShrink: 0,
    }}
  />
);
