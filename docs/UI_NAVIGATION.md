# CLENOVA — Agent-first navigation (2+1)

- Floating Home / Tools pill, with a separate always-blue Agent button on the right. No Clean, Analytics or Activity tab.
- Tools includes Storage cleanup, which opens the existing Clean dashboard without removing any cleaning engines. Nested Clean belongs to Tools; tapping Tools or pressing Back from the Clean dashboard returns to Tools (Agent-origin tasks return to Agent on Back).
- Existing active Agent conversations continue to hide the navigation bar. Active requests and pending protected operations still block navigation.
- Preserve native selected semantics, accessibility roles, 48dp touch targets, adaptive height and large-font Agent button width, existing reduced-motion behavior and header layouts.
- Existing Home content, cleaning approvals, permissions, Agent logic, Autopilot and other utilities are unchanged in this sprint.
- CI smoke tests cover Home → Agent → Home → Tools, the absent Clean tab, compact navigation and Tools → Storage cleanup → permission cancel → Tools.
- Full build, emulator and physical-device visual checks are required before release.
