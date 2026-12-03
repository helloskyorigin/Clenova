# CLENOVA / UI foundation (refinement sprint 01)

The existing native Java UI and white/electric-blue identity remain the baseline. This pass standardizes shared primitives rather than replacing screens or their actions.

## Tokens
- Brand electric blue #007AFF; readable light accent #0064D2, dark accent #409CFF; white-on-primary #0060CE.
- Light background #F5F5F7 and white surfaces; dark background #141416 and surface #242426.
- Text, muted, success, danger, divider and border colors are centralized in UiPolish.Palette.
- 20dp shared card radius, 24dp action radius, 16dp horizontal and 14dp vertical card padding. Adaptive outer gutter 16dp (<360dp), 18dp (360–599dp), 24dp (600dp+).
- 48dp tool header touch targets; 22dp line icons. Back, history, refresh, undo and info use native vector-style drawables; existing action guards are preserved.
- Native system sans, semantic weights 400/500/600/700; SP remains user-scaled. Shared dark/light ripple feedback. Motion tokens 140/220ms are available for subsequent screen passes; existing onboarding timing is not changed.

## Implementation
UiPolish is platform-independent and owns palette/geometry/contrast policy. UiKit owns native typography, shape, surface, ripple and header-icon factories. MainActivity and seven standalone tool activities use these helpers. Specialized visualizations and individual controls retain their current behavior; the next phases redesign them deliberately.

## Acceptance
Unit tests assert core palette contrast on light/dark background and card, filled CTA contrast, theme selection, adaptive gutters and icon targets. Existing feature regression and smoke tests remain enabled. Physical-device visual validation, large-font checks, onboarding layout and timing, and screen-specific polish remain subsequent work. No billing, cleaning, storage, agent or permission logic was changed.

## Ultimate Upgrade Phase 02 — responsive shared primitives

The existing electric-blue palette and navigation remain unchanged. Eight standalone tool activities now use minimum-height, wrap-content headers instead of fixed header heights. Primary actions with a shared helper use a 52dp minimum and wrap content. The Tools grid budgets actual card width against text scale. Shared text enables Android fallback line spacing on API 28+, and both file/app search fields use the same focus-aware, theme-aware outline. Missing UI translations are filled without changing action keys. Pure policy tests extend responsive grid coverage. These are source-level refinements; visual and device validation remains open. No cleaning, permission, billing, or Agent execution changes.

## Ultimate Upgrade Phase 03 — Fluid Motion

Shared enter/exit easing, motion eligibility (system animator settings and touch exploration), sheet handle accessibility and gesture-axis arbitration. Rating sheet uses a single custom pre-draw entrance instead of mixing default window and posted animations; reduced-motion close/reset paths settle immediately. Compression effects reject duplicate starts and completion requests, respect motion settings and restore preview scale; low-memory Fluid effects throttle frame updates. Existing native consent and real task completion authority remain unchanged. Prior Phase 02 full QA failed large-video-fixture-qa, screenshot-fixture-qa and home-plan-smoke (run 47025412085); Agent build passed. These failures are not marked resolved by motion changes. Physical-device visual checks and new CI results remain required.

## Ultimate Upgrade Phase 05 — Tools workspace hardening

Shared adaptive action toolbar and footer, compact preview controls, responsive duplicate grid, reduced video timeline updates and truthful completion state. Existing per-tool permission/approval/Keep controls remain authoritative. Screenshot fixture uses distinct valid PNG byte sizes (same visual structure) to avoid unresolved equal-size buckets on partial scans; no scanner safety rule or native consent test removed. Home-plan test now asserts exact selected count. Previous video Pause/hierarchy and Home-plan failures are not proven resolved; run matching full QA and inspect device evidence. No claim of all-tool runtime completion from these changes alone.

## Ultimate Upgrade Phase 11 — Living Agent signature

Agent core uses a red/blue dual-lobe glow, luminous rim, glass highlights and state-specific color intensity. Real work states and distinct amber approval / green verified success cues remain; color is never the sole signal. Existing Autopilot orb palette remains. All new shaders and geometry objects are allocated once, low-memory and idle frames are bounded, and reduced motion uses a static render. Agent welcome and work surfaces use larger core sizes on spacious screens, a compact status pill, consistent vertical suggestions and a focus-aware composer. Phase 10 default-build checked-exception mismatch fixed in disabled Nano bridge; optional SDK/runtime still requires independent verification. No new permissions, model behavior or cleanup authority.

## Ultimate Upgrade Phase 12 — Smart Gallery

A native, read-only search workspace with iOS-inspired large title, signature red/blue Agent orb, theme-aware search field, segmented media types, 100 MiB threshold, and bounded metadata result rows. Actual Android MediaStore thumbnails on supported API levels, unavailable/partial coverage disclosure, and read-only detail preview. Existing SAF file manager remains the authority for selected document browsing and mutations. No automatic organization, semantic image recognition, background index, cloud upload or extra permission. Physical-device and accessibility QA remain open.

## Ultimate Upgrade Phase 13 — Personalized welcome

Preserve red-blue Living Orb, simple vertical suggestions and existing composer. Optional local ranking reorders three action cards; Smart Gallery remains fixed. Small local-personalization disclosure and existing themed Agent settings row with explicit opt-in/reset controls. No simulated insights or extra visual clutter.

## Ultimate Upgrade Phase 16 — Free premium experience (replaces Pro phase)

No paywall, billing SDK, subscription, entitlement or feature lock. Preserve existing Home/Tools/Agent destinations and all currently accessible capabilities. Home uses a consistent theme background with outlined review card, larger Autopilot touch target and wrapping assurance. Tool cards use native bordered ripple surfaces and equal-height paired grid rows. Agent suggestions use the same surface and scale-aware geometry; results show vertically stacked metrics on narrow or enlarged-text displays. Agent tab uses a restrained blue gradient with verified white-label contrast; Living Orb red/blue identity remains unchanged. Agent settings safety panel uses the theme-appropriate green tint. Native interaction, accessibility semantics and cleanup consent stay intact. Real device visual QA still required; no claim that all screens or runtime defects have been resolved.
