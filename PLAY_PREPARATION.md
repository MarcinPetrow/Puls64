# Historical 0.8.0 release preparation

For 0.8.1, see [OPEN_SOURCE_RELEASE.md](OPEN_SOURCE_RELEASE.md).

## Puls64 0.8.0 — Google Play candidate

This candidate retains applicationId pl.puls64, versionCode 8 and versionName 0.8.0. If versionCode 8 has already been used in Play Console, increment the code and regenerate the AAB before uploading again. The emulator core was unchanged. A local privacy policy accessible from the menu, BoldMerge information and the corresponding firmware source revision were added. The public policy text was supplied in a separate store package for approval and publication. Publisher contact info@boldmerge.io must be included in the Google Play listing. The boldmerge.io website requires page deployment and verification.

Previous results in verification and tests/history concern the frozen version before the menu change; the candidate's verification is in verification/play-candidate/.

See the PlayKit README and data in verification/play-candidate. The original TEST_RESULTS.md documents the stable-version audit, while the original RELEASE_READINESS.md described the state before store preparation. The candidate added only the privacy policy menu, text in assets and publisher and corresponding source information in About. No ads, Internet, SDK or new core features were added.
