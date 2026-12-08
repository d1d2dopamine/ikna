/**
 * Single place to configure release-specific promo metadata and asset paths.
 * Bump APP_VERSION and MUSIC_CREDIT when preparing a new ikna release promo.
 */
export const PROMO_CONFIG = {
  appVersion: "v0.15.0",
  taglineLicense: "FREE & OPEN SOURCE",
  repoSlug: "d1d2dopamine/ikna",
  musicCredit: "Music: Fakemink & Cranes — do you paint (instrumental)",
  bgmFile: "audio/bgm_master.mp3",
  mediaDir: "media",
} as const;
