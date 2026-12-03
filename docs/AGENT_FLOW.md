# Agent lifecycle

- Onboarding remains hidden. Its future "Set up Agent" action should navigate to the existing ClenovaRoute.AutopilotSetup; "Not now" leaves the configuration untouched and opens Home.
- Agent tab and Home use the same setup route. Configuration is persisted by PreferencesRepository.setAutopilotPreferences; the Agent tab observes UserPreferences rather than maintaining its own setup flag.
- Configured and enabled are separate; pause cancels scheduled work and keeps the workspace. Resume schedules a first check and periodic checks. Reset clears configuration and reports.
- WorkManager scans only accessible media, on device, without deleting anything. System scheduling may be delayed. Device checks save aggregate data, not media names or paths.
- Review opens a fresh scan and the existing per-tool Android approval flow. Cached summaries are estimates, not permissions or a deletion plan. History links to actual cleanup history, not a fabricated agent log.
- No chatbot, model API, notification delivery or autonomous deletion is included. Storage goal is displayed against measured free space; adaptive prioritization is a later improvement.

## Ultimate Upgrade Phase 06 — Shared Device Intelligence

Home and Agent use DeviceOverview for actual internal storage observations; the Agent requests explicit STORAGE/PHOTOS/VIDEOS/APPS scopes rather than reading the entire inventory. The pure DeviceEvidencePolicy defines storage validity, percentages, low-storage advice, media-access invalidation and scheduler states used by Home, Agent and Autopilot. No new permissions, uploads, destructive actions, fabricated storage estimates or background execution authority. Existing cancellation and fresh approval checks remain. Selected-only grants still provide partial coverage, and same-mask selection changes cannot be inferred from a permission bitmask; do not use inventory for deletion authority. Regression tests cover scope, storage boundaries, access changes and scheduler state. Existing runtime failures are not considered resolved by this phase.

## Ultimate Upgrade Phase 07 — Universal Tool Execution Registry

All twelve existing Agent actions now declare an immutable typed capability: execution route, access scope, scan mode, review boundary and relay eligibility. MainActivity dispatches known routes through this registry, checks active proposal/foreground/busy/settings state, and uses the existing native permission, review and consent flow. Unknown actions fail closed. Copy-only compression remains local-only; no relay may authorize file removal, compression save, or settings changes. Exact duplicate and screenshot safety scans may inspect overlapping categories but only requested categories are exposed. No new Android permissions, external app control, automatic destructive action, or multi-step executor. JVM regression checks cover all capabilities and invalid/stale proposals. Real-device testing and prior QA failures remain open.

## Ultimate Upgrade Phase 08 — Conversational intent

Shared Unicode normalization and bounded Hindi/Hinglish/English aliases for existing device tasks, local file inventory and short contextual review/cancellation. Explicit no-consent and mixed-action instructions remain blocked, including Hindi/Hinglish conjunctions and negation. Facts do not start destructive operations. Existing capability registry, native review and approval remain authoritative. No new model, multi-step execution, semantic file search or automatic deletion. Regression suites cover direct actions, ambiguous commands, fact queries and contextual follow-ups. Physical-device QA remains pending.

## Ultimate Upgrade Phase 09 — Bounded multi-step checks

Local ordered plans of two or three explicit read-only tasks: storage, photo/video inventory, visible app count, and category candidate scans. Existing native scan implementations and protection rules are reused sequentially; results are separate observations, not summed savings, executable selections or approval receipts. The existing Agent work surface displays real completed-step progress. Cancellation and timeout cancel active scan and inventory; stale sessions, changed grants and destroyed activities discard results. Unsupported, repeated, destructive or constrained plans do not partially execute or reach relay. No automatic permission prompts in plans; unavailable access is reported. To remove anything, start a fresh native review. Fixed Phase 08 Hindi photo inventory recognition failure. No multi-step write operations, automatic deletion, cross-app control or new model integration. Matching CI and physical device QA required.
