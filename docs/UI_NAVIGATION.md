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
