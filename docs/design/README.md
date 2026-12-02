# Website design

How the Scanly website ([usescanly.co.in](https://www.usescanly.co.in)) looks, moves and is put together. The site lives in a separate repository, [c1ph3rj/scanly-web](https://github.com/c1ph3rj/scanly-web) (React 19, TypeScript, Vite, Tailwind v4). These pages you are reading are rendered by that site from this `docs/` folder.

This page covers the **approved, shipped design** first, then the work that is in progress. It describes the website only. The Android app's screens are covered in [architecture/screens.md](../architecture/screens.md).

## Design in one line

> Warm paper, ink, one teal. Soft radii and soft light, never hard boxes. Motion is smooth and quick: transform and opacity only.

The site is a calm product page for people who scan documents, not a developer portfolio. Privacy and offline use are explained in plain language first; the open-source details, licence and these docs are there for readers who want depth.

## Colour

All colours are CSS custom properties in `src/index.css`, switched by `data-theme="light" | "dark"` on the root element. Components never hard-code a colour that has no dark twin.

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| `--paper` | `#FFFFFF` | `#000000` | Page background (dark is true black for AMOLED) |
| `--paper-2` | `#F2F2F0` | `#0B0D0F` | Alternate bands |
| `--card` | `#F6F6F4` | `#111417` | Cards and panels |
| `--ink` | `#101418` | `#ECEFF1` | Headings and body text |
| `--ink-2` | `#43484F` | `#B4BBC2` | Secondary text |
| `--ink-3` | `#62676E` | `#8A929A` | Captions, meta |
| `--rule` | `#E2E0D9` | `#252B31` | Hairlines and borders |
| `--accent` | `#0F766E` | `#2DD4BF` | The one teal: links, active states, focus rings |
| `--accent-soft` | `#DDF3EE` | teal at 14% | Tinted chips and highlights |
| `--beam` | `#2DD4BF` | `#2DD4BF` | Scan-line beam in illustrations |
| `--mark` | `#5EEAD4` | teal at 38% | Marker highlight behind headline words |
| `--night`, `--night-2` | `#101418`, `#1B2026` | `#161B20`, `#1E252B` | "Night bands": dark chapters of the page in either theme |

**Contrast.** White on `#0F766E` is 5.5:1 and `#0F766E` on paper is 5.1:1, so teal labels and buttons pass WCAG AA. Active states never rely on colour alone.

**Status colours.** Warnings use `--dz-warn-bg` / `--dz-warn-fg` (amber), defined in `src/components/design/themeVars.css`.

**Design-file colours.** Pages built from the design files keep their exact light colours as generated variables (`--dzb-*` backgrounds, `--dzf-*` foregrounds, `--dzl-*` lines, named after the light hex value). Each has a hand-picked dark value in `themeVars.css`. Add a new pair there rather than an inline colour.

## Type

| Role | Family | Token |
| --- | --- | --- |
| Display (headlines) | Bricolage Grotesque Variable | `--f-display` |
| Body | Inter Variable | `--f-body` |
| Labels, numbers, code | JetBrains Mono Variable | `--f-label` / `--f-mono` |
| Wordmark | Poppins 600 | `--f-brand` |

All fonts are self-hosted through `@fontsource`, so no request leaves for a font CDN. Mono is used sparingly, for small uppercase labels and figures, not as a "developer" decoration.

## Shape, depth and layout

- Soft radii and soft shadows (`--shadow`), never hard 1px boxes around everything.
- Marketing pages (home, features, privacy, tools, guides) run edge to edge. Reading pages (legal, guide index, docs) sit in a centred column up to 1180px.
- **One breakpoint decides the layout: 720px.** Below it, each page renders its own mobile component (`HomeMobile`, `FeaturesMobile`, `PrivacyMobile`, `ToolsMobile`) rather than squeezing the desktop one. See `useIsMobile()` in `src/components/design/useDesignMedia.ts`.
- On phones, groups of cards become horizontal snap-scroll rails (`.snap`) instead of long vertical stacks.
- Touch targets are at least 40px; the mobile nav tolerates 320px wide screens.

## Motion

Motion explains the product (a scan beam sweeps a page, corners lock, a toggle flips to "offline") rather than decorating it.

- **Transform and opacity only**, so animation stays on the compositor.
- Easing tokens: `--ease-out` `cubic-bezier(.22,1,.36,1)` for most entrances, `--ease-in-out` for loops, `--ease-spring` for small pops.
- Scroll-in reveals use CSS scroll-driven animation (`animation-timeline: view()`, the `.rise` class) where supported, and fall back to no animation.
- Each page mounts only its own keyframes while it is on screen, through `<DesignStyle page="…" />` (`designCss.ts`).
- Page changes keep the current page visible while the next one loads, with a thin progress bar, so the footer never jumps into view.
- `prefers-reduced-motion: reduce` turns every animation and transition off, and Framer Motion runs with `reducedMotion="user"`.

## Themes

The site follows the system light/dark setting until the visitor picks one with the nav's sun/moon button; that choice is saved in the browser. Dark mode is AMOLED black (`#000000`), with teal brightened to `#2DD4BF` so it keeps contrast. Pastel demo panels are dimmed slightly in dark mode to take the glare off.

## Pages and components

All design components live in `src/components/design/`.

| Area | Components |
| --- | --- |
| Shell | `DesignNav`, `DesignFooter`, `ReleasePill` (the "new release" pill in the hero) |
| Home | `HomeDesktop`, `HomeMobile`, `HomeSections`, `HomeShowcase`, `ScreenWall`, `FinalCta` |
| Features | `FeaturesDesktop`, `FeaturesMobile`, `FeatureIntro`, `FeatureChapters` |
| Privacy & open source | `PrivacyDesktop`, `PrivacyMobile`, `PrivacyJourney` |
| PDF tools | `ToolsDesktop`, `ToolsMobile`, `ToolDrop`, `ToolsFaq` |
| Guides and "switching from" pages | `GuidePage`, `DesignFaq` |

Page copy lives beside the components in `*Data.ts` files (`homeData`, `featuresData`, `privacyData`, `toolsData`). Release-volatile facts (version, screenshots, feature list) come from [site/config.json](../site/config.json), so an app release does not need a website redesign. See [site/README.md](../site/README.md).

Navigation: Home, Features, Privacy, PDF tools, Docs. The footer groups Product, Switching, Guides and Legal links.

## Checking a design change

The approved build was checked against the design at 1182×724 desktop, 375×812 mobile and 320px minimum width, in both themes. Repeat that for any visual change:

1. Compare light and dark at the three widths above.
2. Confirm screenshots are sharp and keep their aspect ratio.
3. Tab through the page: every control shows the teal focus ring and selected tabs expose their state.
4. Turn on reduced motion and confirm nothing animates.

## What's next

Work in progress on the website, not yet released:

- **More guide, comparison and use-case pages** built on `GuidePage`, including best scanner apps, scanners for students, whiteboards and books, with on-site search across them.
- **Refined home, features, privacy and tools pages** with simpler desktop layouts, updated app screenshots and tightened copy.
- **PDF tools frame** reworked to match the rest of the design.

This section changes as that work lands; check the [scanly-web repository](https://github.com/c1ph3rj/scanly-web) for the current state.
