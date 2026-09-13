export const brandColors = {
  blush: '#F2D2D2',
  lilac: '#B65CC5',
  lilacSoft: '#D89BDD',
  champagne: '#D8B98A',
  offWhite: '#F7F5F0',
  white: '#FFFFFF',
  ink: '#171717',
  gray: '#747474',
  lilacText: '#7F2D91',
} as const;

export const adminTokens = {
  colors: {
    brand: brandColors.blush,
    primary: brandColors.lilacSoft,
    secondary: brandColors.champagne,
    accent: brandColors.lilac,
    accentSoft: brandColors.lilacSoft,
    canvas: brandColors.offWhite,
    surface: brandColors.white,
    ink: brandColors.ink,
    muted: brandColors.gray,
    border: '#E9E7E2',
    success: '#2F6B4F',
    warning: '#815700',
    error: '#963747',
  },
  layout: { sidebar: 260, topbar: 64, gutter: 32 },
  radius: { control: 4, surface: 8, pill: 999 },
} as const;
