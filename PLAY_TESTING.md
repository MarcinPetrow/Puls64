# Puls64 0.8.2 — Google Play closed test

Status: December 27, 2026. Package `pl.puls64`, versionName 0.8.2, versionCode 11. Code 10 was already uploaded to the closed Alpha draft; Google Play's installer check has since been disabled, so a fresh bundle is required. Code 11 changes release metadata only, not emulator functionality. The 11 initial configuration tasks are complete; the closed Alpha track is configured for the 27 EU member states, and `puls64-beta-testers@googlegroups.com` has been saved as the tester group. The release has not been submitted for review or published; no testers have opted in. The application is free with no ads, purchases or accounts. Do not start binary distribution until the outstanding gates in [RELEASE_READINESS.md](RELEASE_READINESS.md) and [LEGAL_PRIVACY_AUDIT.md](LEGAL_PRIVACY_AUDIT.md) are cleared.

## Build and sign on publisher-controlled Ubuntu

Install JDK 17, Android SDK command-line tools from the [official Android developer site](https://developer.android.com/studio), SDK platform 36 and Build Tools 36.0.0. Set ANDROID_HOME to the SDK root. Review/accept the Android SDK licenses locally. Verify that the checked-out revision matches the candidate on the public source page, and record its full commit SHA.

```bash
sudo apt install openjdk-17-jdk git
# With the official SDK command-line tools installed:
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64  # Ubuntu amd64; adjust if installed elsewhere
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
sdkmanager --licenses
sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
git clone https://github.com/MarcinPetrow/Puls64.git
cd Puls64
git rev-parse HEAD
./gradlew --no-daemon clean :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
python3 tools/check_export.py app/build/outputs/bundle/release/app-release.aab
```

Create an upload key **once only**, outside the repository. Never place the keystore/password in Git, chat, shell history, screenshots, or shared archives. Keep an encrypted backup in a publisher-controlled location. If an upload key already exists, use that key instead of creating another.

```bash
umask 077
mkdir -p "$HOME/.local/share/puls64"
keytool -genkeypair -v -keystore "$HOME/.local/share/puls64/puls64-upload.jks" \
  -alias puls64-upload -keyalg RSA -keysize 2048 -validity 10000
jarsigner -keystore "$HOME/.local/share/puls64/puls64-upload.jks" \
  -signedjar "$HOME/.local/share/puls64/Puls64-0.8.2-11-release.aab" \
  app/build/outputs/bundle/release/app-release.aab puls64-upload
jarsigner -verify -verbose -certs "$HOME/.local/share/puls64/Puls64-0.8.2-11-release.aab"
python3 tools/check_export.py "$HOME/.local/share/puls64/Puls64-0.8.2-11-release.aab"
sha256sum "$HOME/.local/share/puls64/Puls64-0.8.2-11-release.aab"
```

Enter passwords only in the local interactive prompts. The self-signed upload certificate may produce expected certificate-chain warnings; check that signature verification succeeds. Confirm the final package ID, target SDK, version code, permissions, embedded ROMs and legal notices, and retain the SHA-256, CI results and exact corresponding source. Play App Signing manages the distribution signature separately. Prefer uploading the signed AAB directly via Play Console rather than sending it or any signing secrets to a third party.

## Test track

1. Before distribution, confirm the applicable Play terms and GPL/LGPL obligations, including any automatic protection settings, and complete physical-device checks. Do not add a restrictive EULA or claim full C64 compatibility.
2. The Alpha tester group is [Puls64 Beta Testers](https://groups.google.com/g/puls64-beta-testers). Volunteers request membership; the owner approves genuine participants. The member list is restricted to managers/owners. Feedback: info@boldmerge.io. Do not publish testers' email addresses in this repository. Recruit more than 12 to allow for dropouts.
3. In the existing Alpha draft, replace the code-10 bundle with the newly signed code-11 AAB; verify that installer checking is disabled for the new artifact. Keep the existing upload key and release notes. Validate and send for review only after the remaining gates are satisfied.
4. After the test release becomes available, send the Console-generated opt-in link to the selected testers. Ask them to opt in and actually use the app, report feedback, and stay opted in. The Play Console requires at least 12 eligible opted-in testers continuously for 14 days; listing people alone does not count.
5. Keep records of consent, devices, scenarios, defects and improvements without publishing personal tester data. Answer the production-access questionnaire honestly and apply after the Console permits it; approval is not automatic.

[Privacy policy](https://marcin.petrow.pl/Puls64/privacy/) · [Corresponding source](https://marcin.petrow.pl/Puls64/sources/) · [Play testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465) · [Android app signing](https://developer.android.com/studio/publish/app-signing)
