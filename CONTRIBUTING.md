# Contributing to Puls64

Thanks for helping improve this independent emulator.

1. Open an issue describing the problem, Android version, device type (no serial numbers), version and steps to reproduce.
2. Fork the repository, create a small focused branch, and add tests for changes.
3. Run `./tools/test.sh`, `./gradlew :app:testDebugUnitTest`, and `./gradlew :app:lintRelease`.
4. Explain what changed and known limitations in the pull request. Never upload proprietary ROMs, commercial games, private keys or personal save states. Use minimal original or permissively licensed test cases.
5. Contributions to the original GPL-covered project are made under GPL-3.0-or-later unless a different compatible licence for a separately identified component was explicitly agreed. Preserve third-party licences and notices. By submitting a contribution, confirm that you have the right to submit it under those terms.

No new third-party dependencies, firmware or assets without documenting source, revision, licence and distribution obligations in THIRD_PARTY_NOTICES.md. Firmware must be reproducible and legally distributable. Avoid claiming total C64 compatibility.
