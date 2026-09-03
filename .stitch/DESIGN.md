# SPACE FIT — Semantic Design System for Stitch

## 1. Product identity

SPACE FIT is a Brazilian women's fitness-fashion boutique: fashion + fitness + lifestyle. The experience is editorial, elegant, feminine without fragile stereotypes, modern, close and confident. Storefront imagery and products lead. Management screens are operational but retain the same precise, refined brand language.

Never redesign or typeset the logo. Use the supplied official assets.

## 2. Color tokens

| Token | Value | Use |
|---|---|---|
| `brand.space-navy` | `#13243A` | Primary brand, headings, primary actions, header/footer/sidebar |
| `brand.champagne` | `#D8B98A` | Small editorial accents only |
| `surface.white` | `#FFFFFF` | Primary surface |
| `surface.off-white` | `#F7F5F0` | Editorial/secondary surface |
| `text.primary` | `#171717` | Body, prices and operational data |
| `text.heading` | `#13243A` | Headings and brand links |
| `text.muted` | `#646464` | Accessible secondary text |
| `border.subtle` | `#E9E7E2` | Dividers and subtle separation |
| `feedback.success` | `#2F6B4F` | Success with text/icon |
| `feedback.warning` | `#815700` | Warning with text/icon |
| `feedback.error` | `#963747` | Error with text/icon |

Page-level proportion: about 55% White/Off White, 30% Space Navy, 10% Black/Gray and 5% Champagne. Champagne is never the recurring primary CTA and never communicates status alone. No neon, tech gradients, glow or dominant black.

## 3. Typography

- Editorial display and storefront H1–H3: Cormorant Garamond 500/600.
- UI, body, navigation, price, forms, tables and buttons: Montserrat 400/500/600.
- Display: 48–88px, line height 0.96, short lines.
- H1: 40–64px; H2: 32–48px; H3: 26–34px.
- Body: 16/26px; Small: 14/21px; Caption: 12/18px.
- Price: 18–24px/600.
- Button/navigation: 13px/600, uppercase, subtle positive tracking.
- Management screens use Cormorant only for page titles; data stays in Montserrat.

## 4. Shape and elevation

- Straight corners by default.
- Radius: 4px controls, 8px modal, 16px only for justified editorial use, pill only for chips/status.
- Do not wrap every section in a card.
- Shadows exist only for dropdowns, sticky surfaces, drawers, toasts and modals.
- Outline icons with an elegant consistent stroke; no emoji icons.

## 5. Spacing and layout

- Spacing scale: 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64, 80, 96, 120, 128px.
- Mobile 390px: 4 columns, 16px gutter, 12px grid gap.
- Desktop 1440px: 12 columns, 64px gutter, 32px large-screen gap.
- Content max width 1280px; wide editorial max width 1440px.
- Minimum touch target 44x44px.
- Storefront product grid: 2 columns mobile, 4 columns desktop.
- Product imagery: 4:5 default; photography is dominant and crop-safe.

## 6. Component language

Primary buttons are Space Navy with white text. Secondary buttons are transparent with Navy border/text. Inverse buttons are white/off-white with Navy text. Focus must be visibly distinct.

Product cards are very clean: dominant 4:5 image, favorite, restrained badge, name, BRL price, optional installment and color options. No ornamental card container.

Management screens use a compact sidebar/topbar, data tables for comparison, cards only for summary metrics and alerts, persistent filters, pagination and contextual row actions.

## 7. Content language

- Locale: pt-BR; currency format: `R$ 129,90`.
- Storefront terms: “sacola”, “favoritos”, “tamanho”, “cor”, “indisponível”.
- Slogan: “O melhor pré treino é sempre um look novo.”
- Instagram: `@space_fit_`.
- Brand voice: concise, human, close, light and confident.
- Never invent discounts, free shipping, deadlines, reviews, contact information, policies or performance claims.

## 8. Accessibility and interaction

- Target WCAG 2.2 AA.
- Visible labels, keyboard operation and focus-visible.
- Never communicate state by color alone.
- Loading preserves structure; refetch preserves content.
- Empty and error states explain next actions.
- Motion is subtle: 120–260ms; avoid autoplay, bounce, parallax and animation above 400ms.

## 9. Visual exclusions

No SaaS styling on the storefront, generic marketplace density, bodybuilding language, aggressive fitness graphics, excessive cards, shadows, pills or radius. The management product may use operational dashboard patterns, but must not look like a generic template or obscure task efficiency with decorative branding.
