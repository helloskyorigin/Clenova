# CLENOVA internal release readiness

Status: internal Android preview; not a public production release.

## CI gates
- JVM policy regressions and source manifest gate.
- Debug APK and instrumentation APK builds; debug signature check and SHA-256 provenance.
- Android lint and all 15 runtime suites on a disposable API 34 emulator.
- Only after success: release lint, unsigned release APK/AAB and release manifest safety checks.
- No automatic public publishing, signing-key generation or production signing.

## Release blockers (manual evidence required)
- Verify the latest commit's complete runtime suite, not an older APK.
- Physical-device checks: Android 26–29 (copy-only media compatibility), Android 30–32 and Android 33–35 with deny/revoke/reselect permissions; OEM behavior; low memory; rotation; background recovery.
- Real file copy/move/rename/delete, large media compression and saved-file playback, no changes without explicit approval. Measure RAM/frame timing and check dark mode, landscape and large text.
- Review contact permissions and legacy screens against the intended public product scope, confirm current store target SDK and policy requirements, and update distribution/privacy disclosures and support contact.
- Configure a securely held release signing key and choose a release version before distribution; never commit signing credentials or reuse the debug key for production.
- AI Agent remains a separate pending product milestone.

## Installable testing APK
Download the Clenova-debug artifact from the successful build step of the matching GitHub Actions run. It is debug-signed for internal testing, not release-signed. Verify the SHA256SUMS file and BUILD-INFO source commit. The unsigned release candidate, if available after the gates pass, is not an installable signed release.
