# CLENOVA UI sprint 04 — Home

- One primary storage card replaces the large decorative gauge and duplicate storage summary. Shows actual free bytes, used bytes, percentage and total. A two-color bar shows the observed internal storage ratio; no invented recovery estimate.
- Loading, limited and unavailable data states are distinct. The bar is hidden if storage is unknown. The storage-details route retains the existing observed media/app/folder breakdown.
- Smart Scan is the primary action near the top. Existing Agent configuration and scheduler status remain separate from observed media counts. Agent activation/open behavior is unchanged.
- Quick actions reuse existing duplicate photo, large video, large file and unused app routes; no new scanner or deletion logic. Two columns on typical phones, one on narrow screens or large fonts. Existing fixed bottom navigation is unchanged.
- Home data refresh updates attached native views, rather than recreating the dashboard; scroll and touch targets remain attached. Storage detail refresh retains the existing scroll restoration.
- CI adds HomePresentation unit assertions and Home smoke checks for visible enabled primary actions at normal and compact sizes, with a real navigation round trip into Storage details.
- Runtime screenshots and physical-device visual checks remain necessary. This is an actual native source implementation, not an image mockup.

## Ultimate Upgrade Phase 04 — Intelligent Home

Preserve storage-first Home, blue hero, living orb, category previews, fixed review CTA and existing approval routes. Fresh foreground evidence ranks the largest observed eligible category (deterministic tie favors exact duplicates). A single contextual Agent shortcut starts the existing read-only category scan or storage check; otherwise it opens Agent without inventing a task. Recheck eligibility at tap, never use cached evidence as deletion authority. The storage card displays the observed check time; partial, failed and empty results remain distinct, and stale thumbnails are hidden while data is refreshed. Add pure policy regression assertions and localized UI strings. No new permission or destructive operation. Physical visual validation remains pending. Prior QA failures (large videos playback Pause, screenshot selection label and Home-plan fixture) remain open until matching CI evidence establishes resolution.
