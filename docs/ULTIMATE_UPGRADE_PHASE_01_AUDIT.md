# CLENOVA Ultimate Upgrade — Phase 01: Deep Full-App Audit
Date: 2026-12-03
Audited source: `3f8700acd5764cf8c00aaf844a3ed60fb9502e85` (main)
Scope: static source review, repository inventory, release documents and GitHub Actions status. Not an exhaustive line-by-line review or physical-device certification.

## Baseline and evidence
- Native Java Android app: 101 main Java source files, min SDK 26, compile SDK 35, target SDK 34.
- [Agent source/build verification](https://github.com/helloskyorigin/Clenova/actions/runs/47023121039): success at audit time.
- [Android build and Clean QA](https://github.com/helloskyorigin/Clenova/actions/runs/47023121000): in progress at audit time. Earlier revisions had failed runs. Do not transfer a previous green result to a newer revision.
- Existing electric-blue/white and dark theme, navigation, living orb, fluid overlays, approval flow, manual tools, and local history are preservation requirements.

## Findings and acceptance backlog
P0 = launch blocker; P1 = core premium product; P2 = enhancement. Confirmed source limitations are distinct from runtime risks requiring evidence.

| ID | Priority | Evidence / finding | Acceptance / owner phase |
|---|---|---|---|
| A01 | P0 | app/build.gradle: target 34 / compile 35. README identifies store target migration as pending. | Verify current Play requirements, update toolchain deliberately and exercise edge-to-edge, insets and permission behavior on supported API levels. P19–20. |
| A02 | P0 | RELEASE_READINESS.md and PRODUCTION_READINESS.md: physical device, signing and full QA pending. | Matching commit passes all emulator suites and real-device matrix; retain runtime logs and screenshots; no automatic publication. P19–20. |
| A03 | P1 | MainActivity.java (~5874 lines), mixed UI state, routing, scanning and approvals; some screens rebuilt using setContentView; this is a maintainability and lifecycle risk, not proven jank. | Extract/test shared presentation and task state incrementally; preserve navigation, selection, scroll, IME and back behavior. P02–07. |
| A04 | P1 | AgentSmartSheet.java has existing gesture/detent and transition controls. README records physical visual QA pending. | Test single open/close animation, drag/cancel, detent restoration, keyboard, system bars, predictive back where supported; preserve approved half/full-screen choices. P03. |
| A05 | P1 | UiKit/UiPolish provide shared tokens; MainActivity and standalone tool screens still have screen-level styling. | Audit every screen for token consistency, type hierarchy, semantic contrast, 48dp touch targets, dark mode and large-font layout. P02–05. |
| A06 | P1 | DeviceOverview.java caps inventory at 10,000 rows; limited/partial states exist. | Home differentiates known, partial and unavailable data; scalable bounded scans with coverage disclosure, fresh timestamps and no fabricated storage numbers. P04/06/18. |
| A07 | P1 | SmartMediaScan.java caps foreground rows at 10,000 and has scan budgets. | Test large libraries, bounded memory, cancellation and coverage; never present a partial scan as complete. P05/18. |
| A08 | P0 | Manual cleanup, contacts, file operations and compression have approval/output guard code; actual fixture and device results not established by static audit. | Verify originals, duplicate retained copy, Android consent, protected files, URI revocation, partial grants, failure/cancellation, actual output playback and no false reclaimed-byte claims. P05/15/17/19. |
| A09 | P1 | AgentActions.java has 12 bounded routes (10 relay-eligible); photo/video compression is native tool handoff. Other standalone tools are not in this registry. | Typed capability registry with explicit inputs, permission, read/write, approval, cancellation, result and verification contract; add only supported actions. P06–07. |
| A10 | P1 | AgentIntelligence.java uses deterministic scope/regex and deliberately rejects conflicting/multi-action commands. | Structured intent, constraints and disambiguation for Hindi/Hinglish/English; sequential bounded plans, explicit protected exclusions and validated arguments. Never bypass current guards. P08–09. |
| A11 | P0 | AgentRelay.java and server/relay.mjs use optional private relay; docs identify debug-only and production authentication/rate limits pending. | Secure per-user/device authorization, quotas, abuse controls, provider key server-side, data minimization and robust offline fallback before public cloud use. P10/17/20. |
| A12 | P1 | build.gradle has no ML Kit GenAI/AppFunctions dependency. | Verify actual API availability, device support, SDK and language support; capability detection, opt-in cloud fallback and safe local execution; no promises of system-wide control. P10. |
| A13 | P1 | MainActivity Agent has composer, conversation renderer, task state and living orb. | Task-first cards, live real states, cancel and single compact review; no generic chatbot clutter or simulated progress. Preserve orb. P11/15. |
| A14 | P1 | Existing media scan and file browsing are not a semantic file/gallery search engine. | Build permission-scoped search with explainable matches and previews; no automatic deletion or external media upload. P12. |
| A15 | P1 | AgentChatStore persists a temporary local conversation using synchronous SharedPreferences.commit on UI thread. AppPreferences also uses synchronous commits. | Measure disk latency; implement safe ordered persistence and privacy expiry without weakening durability or lifecycle behavior. Explicit opt-in for local preferences and reset. P13/18. |
| A16 | P1 | AutopilotPolicy.java limits eligible discoveries to duplicates, similar photos and videos; scheduling read-only. | Expand only authorized discovery/insights, honest scheduling status, notification controls and fresh review. Never silently delete. P14. |
| A17 | P0 | Pending access, cancellation, stale results and receipts have existing safeguards; README requires device verification. | Permission grant/resume within same task, stale result invalidation, system cancellation, protected revalidation and truthful final receipts. P15/17/19. |
| A18 | P1 | README and production docs explicitly state no subscription/payment entitlement enabled. | Free vs Pro, Play billing compliance, purchase restore, pending/cancel/refund handling, validated entitlements and AI cost controls. Safety stays free. P16. |
| A19 | P0 | Manifest declares contacts, notifications and media permissions; production privacy/store eligibility review outstanding. | Audit each permission against core use; feature-scoped access, clear disclosures, data minimization, backup/privacy checks and no misleading claims. P17/20. |
| A20 | P1 | Large activity, bitmap/media tasks, animations and sync preferences require measured performance evidence; no device measurements obtained. | Benchmark cold/warm start, frame timing, heap, cancellation, thermal/battery behavior on low-memory and modern devices; honor reduced motion. P18/19. |
| A21 | P1 | InternetSpeedActivity stops active test when paused; speaker playback stops on background; standalone flows need interruption tests. | Verify real network data disclosure, interruption/retry and safe speaker volume/stop; keep standalone utilities secondary to core phone agent. P05/19. |
| A22 | P1 | AppStrings has existing translation support, while screen-specific literal strings remain (e.g. MainActivity Tools). | Audit all visible strings and content descriptions; test long translations, large fonts, TalkBack focus and logical back order. P02/19. |
| A23 | P2 | docs/AGENT_FLOW.md uses historical lifecycle descriptions inconsistent with current Java implementation (e.g. WorkManager vs JobScheduler and no model/notification). | Refresh docs from current implementation; document capability boundaries, current vs future features. P06/14/20. |

## Required regression matrix
Home storage and refresh; manual duplicates/similar/screenshots/large videos/large files/unused apps; photo/video compressors; file manager, app manager, contacts, swipe photos, speaker and network test; Agent task, native handoff, cancellation, permission denial/regrant, stale scan; Autopilot schedule/pause/reboot/notifications; settings/history/protected folders; light/dark, compact, landscape, large text, TalkBack and reduced motion. Verify actual deletions only with disposable fixtures. Android version/OEM and selected-media coverage must be recorded.

## Phase exit and next
Phase 01 static audit delivered. Runtime certification and exhaustive visual inspection remain open; no APK was run by this audit. No code, existing design, feature, permission, or user data was modified. Next Phase 02: premium design system audit and incremental shared token adoption, with regression proof. Do not restart the app or discard working features.
