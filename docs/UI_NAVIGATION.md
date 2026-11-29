# CLENOVA — Agent-first navigation (2+1)

- Floating Home / Tools pill, with a separate always-blue Agent button on the right. No Clean, Analytics or Activity tab.
- Tools includes Storage cleanup, which opens the existing Clean dashboard without removing any cleaning engines. Nested Clean belongs to Tools; tapping Tools or pressing Back from the Clean dashboard returns to Tools (Agent-origin tasks return to Agent on Back).
- Existing active Agent conversations continue to hide the navigation bar. Active requests and pending protected operations still block navigation.
- Preserve native selected semantics, accessibility roles, 48dp touch targets, adaptive height and large-font Agent button width, existing reduced-motion behavior and header layouts.
- Existing Home content, cleaning approvals, permissions, Agent logic, Autopilot and other utilities are unchanged in this sprint.
- CI smoke tests cover Home → Agent → Home → Tools, the absent Clean tab, compact navigation and Tools → Storage cleanup → permission cancel → Tools.
- Full build, emulator and physical-device visual checks are required before release.

## Home concept

- Native Home header, compact Autopilot status, one prominent recommendation card, compact device storage and the existing 2+1 navigation.
- Debuggable builds show the approved sample figures for visual review; no development label is shown in the app. Release builds show actual storage and fresh background candidate counts only, never the sample figures. Review opens a fresh real scan and retains existing consent flows. Full agent plan generation is not implemented in this UI sprint.

- Home QA follow-up: compact vertical rhythm, wrapping approval disclosure, and origin-aware review cancellation/permission denial/error/cleanup return. Review-origin state survives Android recreation during permission handling. Smoke test exercises permission cancellation back to Home.

## Settings QA

- Preserve existing Settings groups and sub-screens. Home Autopilot entry returns directly to Home; Settings entry returns to Settings. Origin survives recreation.
- Display scheduler-derived background status, correct obsolete protection messages, keep explicit approval and manual file scope. Notification requests use the shared permission route, and preference motion respects accessibility.
- Rating and updates remain publication-gated; no invented listing link. Offline legal documents remain identified as preview terms/policy until reviewed for production.
- Emulator smoke asserts both Autopilot entry/back routes. Physical-device, full Settings interaction and large-font verification remain required.

## Autopilot control center and system bars

- Home and Settings share the approved Autopilot screen: native toggle, actual last completed check, conditional next check, schedule, three supported media categories and immutable approval requirement. No simulated timestamp or countdown; Android determines scheduling. Origin-aware Back is preserved. No bottom app navigation on this screen.
- All eight Activities and launch themes preserve the real Android status bar; status and navigation icon contrast follow the active theme. No artificial battery, clock or network indicator is added.
- Runtime layout, system inset visibility and scheduling interactions still require emulator and physical-device verification.

## Review Plan face

- Home opens a dedicated native Review Plan screen, with Agent heading, summary, three category rows, protection and fixed recovery/approval footer. Back returns to Home; screen state survives recreation. Native system status bar remains visible.
- Debug-only sample amounts match the approved Home concept. Edit, category review and approval are intentionally not connected in this UI-only phase; no simulated file can be removed. Release shows only verified background aggregate counts, and offers the existing real foreground scan, not a fabricated plan. Unified review/approval remains a future phase.

## Review Plan photo categories

- Duplicate and Similar Photos now open real permission-scoped photo scans and share a foreground photo snapshot. Actual groups, bytes and thumbnails replace sample numbers after a successful scan. Duplicate groups retain protected copies; similar best shots are locked and selection remains manual. Save selection only updates the in-memory plan; Back discards unsaved changes. Rotation/recreation safely discards volatile selections and requires a fresh check. Existing standalone manual tool workflows remain separate. Final plan approval stays disabled until its own phase; no selection can reach a destructive action. Videos remain unimplemented in this flow.

## Review Plan large videos

- Compact native two-column gallery, real video-only scan, paginated thumbnails, duration, last-modified date, file size, largest/newest/oldest sorting and playback preview. No automatic selection. Keep and Save selection only affect the volatile plan; approval stays disabled. Separate photo and video snapshots preserve saved selections across category visits when access remains valid; aggregate totals use measured selections only. Recreating the Activity discards volatile plan data. Existing standalone video removal workflow unchanged.

## Combined Review Plan approval

- Native bottom sheet opens only for actual saved selections; sample UI cannot authorize cleanup. Shows category counts and bytes, cancellation retains in-memory selections, Android 11+ and combined maximum 100 files. Fresh scoped safety recheck validates all requested items with existing category verifiers; any mismatch or duplicate URI aborts the whole operation. Exactly one native Android Trash request for the verified set, and existing receipt verification records only confirmed items. No recovered bytes claim. Rotation before approval discards unpersisted selection safely. Dedicated progress and completion redesign remain later phases.

## Cleaning progress (combined plan)

- Only after a successful native Android Trash result with a valid combined-plan receipt, show native Cleaning screen. Two completed stages reflect actual prior safety recheck and Android authorization. The active stage reports examined receipt items, not files removed or a simulated deletion percentage. Existing receipt checker reports real per-item query attempts (including inaccessible rows), verifies actual Trash state, and retains its existing fail-closed result semantics. Progress is indeterminate visually; completion follows the asynchronous callback immediately with no artificial delay. Activity recreation restarts receipt verification from saved receipt, never reissues the Trash request. No custom navbar or fake system status bar. Existing standalone cleanup screens unchanged.

## Combined cleanup completion and Home refresh

- Category identity is captured in the same validated receipt as file URIs; confirmed counts and bytes are derived only from observed Android Trash rows. Older receipts without category metadata display an explicit unavailable state. Success animation only for fully verified results, partial/unverified results use neutral status. The one Back to Home action invalidates the cached storage snapshot and existing dashboard loader reads real storage. Post-cleanup Home displays a factual last-cleanup count until newer background candidates exist; debug sample figures are disabled after a real combined approval. Old Autopilot aggregates and in-flight revision are invalidated, the enabled schedule is reconciled, and stale candidate notifications cleared. No claim of freed bytes, no second destructive operation.

## Device Storage details

- Native Home detail screen with proportional circular storage chart and actual internal data-volume capacity. Photos and videos show accessible primary-volume totals (lower bounds for partial scans); the rest is remaining used storage including apps/system. Visible app count is informational only; no separately measured app bytes are invented or double-counted. Refresh cancels the prior read and starts a fresh bounded local DeviceOverview job. Last checked is the real snapshot timestamp. Agent CTA opens the unified Review Plan, with no scan/deletion until a user selects a category. No app navigation bar; native system status bar retained. Home back restores scroll. Home smoke test updated for the new detail layout, refresh, and no bottom navigation.

## Home QA hardening

- Category-scoped access checks preserve a saved full-access photo selection when video access is granted, and vice versa. Selected access remains subject to fresh identity verification before approval. Recheck photos and videos with the same scoped engines as initial discovery; any mismatch or duplicate URI rejects the combined batch. Approval count constraints are covered by new JVM tests. Added emulator smoke using two disposable exact PNG fixtures: scan, save selection, open combined approval, cancel and verify fixtures still exist. This test does not authorize Android Trash. Real device cleanup and rotation tests remain outstanding.

## Compact Tools landing

- Approved face only: two columns, six Clean tiles and four Optimize tiles, short labels, no subtitles or legacy utility rows. Existing floating 2+1 navigation and settings control retained. Tile taps reuse the current media, file, usage and compressor engines/screens; no new inner layout or deletion behavior. Manage files temporarily opens the existing Clean dashboard, keeping Downloads and Unnecessary files reachable until the dedicated inner screen is designed. Contacts Cleaner, App Manager, Speaker Cleaner and Internet Speed Test source remains intact but is hidden from this landing. Home navigation smoke updated to assert the ten tiles and existing compressor routes; legacy hidden utility entry checks no longer run from this face.

## Manual Duplicates (Tools)

- Native gallery face only for direct Tools entry: pale-blue measured summary, filter, three-column real thumbnails with independent accessible selection and locked retained originals, fixed Delete button. Refresh discards selection and performs a fresh scan. No app approval screen: Delete invokes existing fresh duplicate identity/protection verification then Android Trash consent, with no permanent deletion. Cancel returns to gallery or Tools on missing permission, result uses verified receipt counts only; Done returns to Tools. Android below 11 is read-only. Batch cap 100 remains. Home Agent plan and other inner tools unchanged. Added permission-cancel route smoke check; real manual Trash consent and device UI still require verification.

## Manual Similar Photos (Tools)

- Compact three-column equal-size thumbnails, white group cards, locked Best Shot, compare via existing preview, manual individual selection only, measured selected bytes, fixed Delete action. Uses existing similarity engine and fresh identity/protection/retained-best verification, Android Trash consent, verified receipt completion and return to Tools. No intermediate app approval. No automatic selection or permanent deletion. Refresh rescans and clears selections. Home plan and Agent review unaffected. Permission cancellation smoke added; full manual similarity fixture and Android Trash verification remain device QA tasks.

## Manual Large Videos (Tools)

- Two-column compact real-media thumbnail gallery, measured candidate bytes/count, real duration and MIME labels, accessible independent selection, Largest/Newest/Oldest sorting, video preview, refresh and fixed Delete action. Uses scoped video scan (100 MiB minimum), saved protection rules, fresh VideoApproval verification and Android Trash request; receipt-based completion reports videos and returns to Tools. No separate app approval page. No mock videos or permanent deletion. Cancellation retains selections in the current activity. Home Agent video selection screen remains unchanged. Android below 11 is read-only. Added permission-cancel smoke route; real-video playback/Trash device tests still pending.

## Manual Screenshots (Tools)

- Compact three-column real screenshot gallery with measured total, newest/oldest/size sorting, date groups Today/Yesterday/Earlier/Unknown based on local modification date (only present when eligible), individual and date-group selection, zoom preview, refresh and fixed Delete. Date-group selection includes all eligible items across pages, bounded to 100; size sorting selects the visible page. Existing protection rules and duplicate exclusion remain, so recently protected screenshots may not appear. Fresh ScreenshotApproval verification and Android Trash consent only; receipt-based completion returns to Tools. No additional app approval screen or mock data. Permission cancel smoke added; actual deletion and gallery device verification remain pending.

## Manual Large Files (Tools)

- Compact file list, real byte totals, ZIP/APK/PDF/Other filters, size/date/name sorting, file details/preview, individual selection and fixed Delete. A saved read-only folder is scanned automatically if available; otherwise choose a folder or explicitly select files via SAF. Folder results remain read-only; only existing engine-eligible individually granted documents in supported paths can be deleted. Permanent deletion is disclosed beside Delete, which directly invokes the existing identity/protection recheck and provider deletion; no additional approval screen. Provider-reported removals and failures are shown without invented reclaimed bytes. 100 MiB minimum, 200 scan candidates and 50 selected files maximum. Back/Done returns to Tools. Actual SAF deletion and device testing remain pending.

## Manual Unused Apps (Tools)

- Compact list with real icons, last observed use, known app/data size and unknown-size indicators; 30/60/90-day filters, sorting, manual selection, refresh, details and fixed Uninstall action. Existing local Usage Access scan excludes system, essential and unknown-usage apps. Direct selection starts sequential fresh eligibility checks and Android uninstall confirmations, not an app approval page. Cancellation, failed eligibility or unverifiable result stops remaining batch. No automatic uninstall; no continuation of queue after activity recreation. Verified package absence counted with history, actual reclaimed bytes not claimed. Done returns to Tools. Permission/back smoke added; real installed-app batch and device validation pending.

## Fluid Clean 2.0 (all six manual tools)

- Native shared Canvas overlay, electric-blue/cyan/violet sweep, edge glow, bounded particles, verified row shrink/fade, haptic feedback and timed status. Honors disabled animation settings. Existing manual galleries remain visible for safety checks, platform consent and result reporting; no manual progress or completion pages in ordinary uninterrupted flow. Media uses exact confirmed Trash URI set, provider files use exact successful deleteDocument IDs (provider-reported, not independently measured), apps use verified package absence individually. Only matched rows dissolve; failures/cancellations do not animate as successes. Media refresh uses a scoped background scan without a new page; failed rescan shows partial results. Uninstall stops on cancellation and never resumes unapproved queue after recreation. Agent plan review unchanged. Android consent remains. Device visual QA and real cleanup validation remain required.

- Fluid animation hardening: touch-through temporary notices, old notice timers cancelled before new operations, back blocked during verified particle transitions so a callback cannot be interrupted, per-row cyan highlights, restored usage-access state. The effect is not a proof of physical reclaimed bytes.

## Swipe Photos — Optimize

- Native single-photo stack, Camera Roll/month filter, real progress and Trash/Kept counters, file name/size/date, expand preview, round Trash/Photo/Keep controls and undo keep. Left swipe initiates one photo's fresh protection recheck and native Android Trash consent directly; no app review page. The card stays present on cancellation. Confirmed URI triggers shared Fluid Clean 2.0 particle animation before next card enters. Right swipe uses green label, rotation and haptic; no delete. Android <11 read-only, protected or unverified media cannot be removed. Each photo requires its own Android confirmation. Refresh/recreation may reset session counts; confirmed items remain in system Trash. Physical gesture and real-trash QA pending.

## Compact Photo Compressor — Optimize

- Existing real gallery/file picker (1–100 photos) leads to one compact preview/quality screen. Original vs explicitly estimated size, three segmented presets, optional format menu, actual verified encoded sizes and same-screen Save Photo(s). Encoding and verified save use shared in-place Fluid Clean overlay; success sweep only after valid output, original thumbnails are not dissolved because originals remain intact. Failed outputs shown in details; retry unsaved copies. No original removal action on the compact screen; originals always remain unchanged. Metadata not preserved; compression estimates not guaranteed. Physical-device output/visual QA remains pending.

## Fluid Compress animation

Compression-specific native overlay is independent of the deletion overlay: moving blue/cyan/violet scan, bounded orbiting particles and gentle reversible preview pulse. No original thumbnail dissolves. Runs throughout actual encoding; completed-item count is measured, single-image encoding is indeterminate. Valid outputs trigger a brief finish sweep; failures never trigger success. Compact screen updates its existing size labels, progress bar and primary button to Save Photo(s) without changing layout or recreating the screen on successful encoding/save. System disabled animations respected, cancellation/disposal stops animator, originals retained. Shared component available for subsequent Video Compressor design. Physical-device animation/encoding QA pending.

## Manage Files — Optimize

- Dedicated compact native Tools entry with measured accessible file totals (known sizes only), name search, All/PDF/ZIP/APK/Other filters, sorting, paginated file details and individual selection. Uses existing scoped SAF picker and bounded folder enumeration with no minimum-size threshold; folder results remain read-only. Supported explicit document grants retain fresh identity/protection checks, existing supported Download/Documents removal paths and 50-file limit. Media, unknown/opaque providers and protected files remain read-only or unavailable. Direct Delete discloses possible permanent removal; provider-reported result uses the existing in-place manual cleanup flow, no additional approval/completion screen. No new signature animation in this phase. Physical-device SAF and layout QA pending.

## Pixel Fusion — Manage Files

- Opt-in style of the shared native Fluid Clean overlay, enabled only for Manage Files. Blue/cyan/violet/pink square particles converge and fade from provider-confirmed selected rows, with local energy rings, gentle row fade and in-place height collapse so surviving rows slide up. No full-screen sweep in this mode. No effect on failed, protected, cancelled or off-screen rows. Animation respects Android reduced-motion settings and bounded particle count. Existing SAF authorization, fresh identity/protection checks, provider result semantics, history and measured accessible-list totals remain unchanged; no physical reclaimed-storage claim. Device animation and actual SAF deletion tests still pending.

## Tools final QA — Phase 01

- Hardened deletion authorization with MediaStore database version, generation-added and generation-modified identity across scans, exact retained duplicate verification, similar-photo identity/signature validation and post-Trash generation checks. Old receipts without row creation identity fail closed. Document batches reject duplicate aliases; malformed protected-file metadata no longer drops exclusions; unused-app protection discovery fails closed and covers enabled keyboards. Added JVM cleanup identity regression tests. Physical-device successful Trash, SAF removal and uninstall still require disposable-fixture validation; no user files were deleted during this audit.

## Tools final QA — Phase 02

- Android 14+ partial media access now supports explicit scoped reselection in Swipe Photos and both compressors; full access still refreshes normally. Gallery results are discarded/reloaded on relevant access-mask changes; cancelled file pickers restore a live gallery, successful photo imports trigger a fresh gallery read. Manual cleanup rechecks require current scoped permission before native Trash requests, cancelled Trash returns to fresh scan for partial/revoked access, and backgrounded manual media screens discard stale selections. Stale document-picker results cannot enter an inactive/busy file manager. Added JVM permission-scope/reselection cases. Physical-device selected-media and provider cancellation QA remains pending.

## Tools final QA — Phase 03

- Photo engine now checks exact source byte count and digest across encoding, output dimensions and published-copy hash. Video validation now checks preset dimensions and aspect ratio, tighter duration tolerance, AVC/AAC track presence and nonempty samples, bounded decoded frames where supported, fresh source metadata, and post-publication hash. Very wide video output dimensions are bounded without stretching; short clips cannot pass with major duration loss. The approved same-screen UI and animations are preserved. Added pure JVM quality rules and an isolated CI instrumentation runner for two generated photos (JPEG and WebP, save/hash/original checks) and a generated AVC/AAC clip (Media3 transcode, validation, save/hash/original checks). Physical-device high-resolution and long-video, codec-specific and playback-control tests remain pending; no full playback claim from sampled decoding.

## Tools final QA — Phase 04

- Adaptive preview dimensions on smaller heaps, bounded legacy bitmap sampling, OOM recovery for manual media and swipe previews, cache keys include database/row identity. Photo compression checks a conservative allocation budget and reports smaller-preset guidance rather than silently reducing requested quality. Video storage preflight uses overflow-safe reservation. Rotation explicitly reports discarded unsaved compression sessions; originals and published copies remain safe, with no automatic restart of destructive work. Photo finish-animation background interruption cancels the volatile batch safely. Expanded JVM PreviewWork budget/sampling cases. CI now installs FFmpeg when missing and recognizes scoped native Trash dialog variants with diagnostic XML on failure. Full emulator and low-memory/rotation physical-device checks remain pending.

## Tools final QA — Phase 05

- Preserved Fluid Clean 2.0, Pixel Fusion, Fluid Compress and Aurora Waves visual identities. Low-RAM/small-heap devices use bounded particle budgets and fewer wave samples/glow layers; clean particles are distributed across visible confirmed rows. Reused gradient matrices/paths avoid per-frame shader/path allocation. Detached clean overlays restore row transforms/heights; off-screen confirmed items do not trigger a sweep without visible targets. Compression overlay is touch-transparent; photo encoding gains same-screen Cancel with disabled quality/format controls. Selected preset chips use readable CTA blue and native ripple in both themes. Short/large-font Swipe Photos uses a scrollable layout with bounded preview; Manage Files filters can scroll horizontally on narrow/large-font screens. Expanded JVM UI policy checks. Physical-device animation frame timing, large-font touch targets, night-mode and screen-size verification remain pending.

## Tools final QA — Phase 06

- Added CI emulator entry/return checks for all ten Tools, empty destructive-action disablement where applicable, inner navigation exclusion, denied media access and cancellation. Independent suite runner preserves failures while collecting all suite evidence instead of skipping later checks after the first failure. This is route/state smoke coverage, not proof of successful destructive operations on each tool. Existing disposable duplicate Trash and real compression instrumentation remain mandatory. Release gate: successful latest JVM/build/lint/emulator suites plus physical-device validation of photo/video Trash (including similar/screenshot/swipe), SAF deletion/protection, uninstall, full playback and large files, limited access/revocation, rotation/background, weak-device animation and dark/small-screen accessibility. Do not mark production-ready until verified.

## Agent experience — approved welcome and living energy core

- Native welcome: Agent menu and new conversation, blue/cyan orbital core, How can I help?, Your personal phone agent., exactly four direct suggestions, composer and existing floating Home / Tools / Agent navigation. Setup and Autopilot remain accessible via existing Home/Agent menu, not extra welcome cards. Chat keeps its existing temporary-session policy and hides bottom navigation. Clean my phone and Free up storage route to smart scan proposal, Organize my photos to similar-photo review, Find unused apps to usage review. The chat starts with the existing explicit action card; no silent scan or deletion is added.
- LivingAgentOrb is native Canvas rendering with reusable shaders, lifecycle-bound animator, reduced-motion support, low-RAM particle budget, and static message avatars. Six states: idle, active cloud request, media scan, actual classification, real result awaiting review, and confirmed complete media cleanup/uninstall only. Provider-reported file deletion is not upgraded to verified success. State colors/speeds are animated, not fake progress. Existing safety review, Android consent, relay configuration and scan scope remain intact. Updated Agent smoke and JVM route/state checks; physical-device visual verification still pending. No Groq production connection was added in this UI phase.

## Agent Control Center — approved left drawer

- Left drawer matches the approved five-option layout: static identity orb and Agent header, blue New conversation, Autopilot / Activity history / Agent settings cards, red Clear conversation, temporary-chat privacy card. Native dim and reduced-motion-aware slide-in; scrollable content on smaller screens. Autopilot and history use existing screens with Agent-aware back labels. Agent settings opens the existing Settings screen until its dedicated design is approved. Private relay setup moves to a debug-only Settings action; no new production AI configuration. Clear conversation requests explicit confirmation and uses existing local session clearing (activity history unchanged); New conversation retains existing behavior. The 24-hour inactivity expiry and bounded local storage are unchanged; expiration is checked on launch/resume and while active, not an exact background deletion guarantee. Privacy copy distinguishes local chat history from online AI processing. Added drawer route/cancel/clear/relaunch smoke coverage. Physical-device visual verification pending.

## Autopilot — approved compact control screen

- Shared native Autopilot screen (Home, Settings and Agent drawer) uses the signature living orb with dotted standby orbit. Blue idle movement means enabled and OS-scheduled with eligible discovery; muted static state means paused, missing access, no categories, or scheduling unavailable. It never claims a scan is running. Compact master/status card, schedule picker, three discovery switches and green approval-only notice follow the approved reference. Last check and next-check condition remain visible for accuracy; no countdown or fabricated timestamp. Settings write to existing preferences and reconcile the persistent JobScheduler; controls refresh from saved values, including failed preference updates. Android charging/battery constraints and full-access background eligibility remain unchanged. Background discovery is read-only; limited results count as partial. No automatic deletion or production cloud dependency. Added emulator checks for actual master job cancellation, persisted daily/three-day choice, discovery toggle and real background receipt/revocation. Physical device appearance and scheduling under real charging/idle constraints still require testing.

## Activity History — approved compact journal

- Compact real-event summary, All / Agent / Cleaning / Tools chips, Today / Yesterday / older date groups, individual icon cards and real timestamps, empty state, and detailed outcome per record. Summary counts only confirmed Android Trash items; provider-reported document removal, uninstalls, saved compression copies and discovery candidates are never added to that metric. The small bar represents verified Trash events as a share of recorded activities, not storage recovery. Preview entries remain excluded. Existing local journal and privacy clear/export remain in place. Agent scan and successfully persisted Autopilot checks now write real local events, including partial coverage. Protection preference changes are logged only after an actual change. Existing receipt and compression records retained. Added pure presentation checks and emulator journal/filter/detail smoke coverage. No server database or chat-history archive. Device visual and full CI verification pending.

## Agent Settings — dedicated landing interface (UI-only phase)

- Agent drawer now opens a separate native Agent Settings surface, with existing animated identity orb, Your Agent card, Preferences (Agent language, Notifications), Safety & Access (Cleanup protection, Agent permissions, Conversation privacy), and approval-first footer. Light/dark palette and scrollable responsive sizing retained; back returns to the current Agent conversation and the dedicated screen is restored on activity recreation. No duplicate Autopilot/history or general app preferences. The five child rows are intentionally presentation-only until each inner screen is approved; no simulated response-language setting, permission grant, or privacy change. The language subtitle describes the planned control rather than claiming a system-default response setting. Existing general settings and protection/access controls remain intact. The existing private AI relay test entry remains debug-only and is reachable through general Settings from Home (not exposed in the Agent landing). Added landing-screen smoke assertions; build and device verification pending.

## Agent Smart Sheets — five internal settings

- One native modal sheet over the unchanged Agent Settings Activity. Language, Notifications and Conversation privacy start at 50% of the available window; Cleanup protection and Agent permissions start at 75%; handle drag/click and accessible expand/collapse/close actions support the 96% detent, collapse and dismiss. Content scrolls independently; dim overlay, reduced-motion-aware animations, dark/light palette, rotation restoration. No separate in-app child page; Android system permissions, document picker and confirmation dialogs remain necessary exceptions.
- Response language has a separate persisted preference (system default or English/Hindi/Spanish/French/German). New deterministic plans, fallback and scan summary use it; optional private relay source accepts allowlisted language and preserves scope/safety. Existing messages, device receipts and certain status/error text are unchanged. No production relay deployment or live model verification. Notifications expose the actual Agent updates channel and OS access; separate cleanup reminders/storage alerts are not implemented. Protection uses existing four switches, protected file/folder stores, native picker and confirmed exclusion removal; no physical file deletion. Permission sheet reads real Android state and opens OS settings only on explicit request. Privacy sheet displays the active local session and confirmed clear, preserving activity history and 24-hour inactivity policy. Added policy/language/relay checks and modal route smoke coverage. Full device verification remains pending.

## Agent intelligence — Phase 01

Added a deterministic local intelligence layer for common phone-management questions, greetings, natural English/Hindi/Hinglish review requests, selected-language responses and bounded confirmations. Unrelated or unsafe requests are redirected; ambiguous requests are clarified rather than executed. Relevant unresolved questions can go to the opted-in Groq development relay, with at most three relevant typed user messages; no device records or files sent. Relay replies are advisory, and the client independently validates proposed action scope and latest-proposal taps. The existing explicit review/approval and Android permissions remain mandatory. Offline fallback is available on network failure. Device-context reasoning, production authentication/deployment and actual provider verification are later work.

## Device Awareness — Phase 02

Typed factual questions now route locally before generic advice or the optional Groq relay. Fresh StatFs internal data-volume measurements; scoped primary-volume media count/size (limited coverage identified); visible launcher app count; Android permission snapshot; real JobScheduler status and fresh background aggregate; and retained verified Trash activity records. No estimated recovery from inventory, no fabricated app/media counts, no background execution claim. Media access is checked before and after read and again before presenting results; queries do not request permissions. The cancellable on-demand worker uses existing scanning orb, a 20-second deadline, chat identity checks, and cancellation on backgrounding/expiry/reset. Only relevant data is queried; device measurements and assistant replies never automatically enter the cloud context. Existing approval flow unchanged. Measurements are dated snapshots in the temporary local conversation, not perpetual live readings. Phase 01 privacy routing regression fixed. Added pure policy and independent emulator evidence suite; actual device and complete CI verification pending.

## Agent Smart Actions — Phase 03 (category-scoped review)

- Agent media scan results now retain the explicit task and access-mask snapshot. A duplicate, screenshot, similar-photo or large-video action exposes only its requested category, actual candidate bytes and eligible review route. Internal shared photo analysis still checks cross-category identity for protection. General Smart Scan retains the combined review. Empty or unavailable categories do not offer an approval button. Result callbacks verify the current conversation, permission snapshot, task and result identity before navigation; permission continuations require the latest proposal. Existing native review, fresh identity/protection checks and explicit Android authorization remain unchanged. No automatic deletion, fabricated savings or new UI theme. Added JVM category-scope regression assertions; CI and device verification pending.
