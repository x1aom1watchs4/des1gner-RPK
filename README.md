# RPK Builder

Android companion app and GitHub Actions build pipeline for Xiaomi Vela JS projects.

## Implemented

- Android app starter: Kotlin, Jetpack Compose and Material 3.
- GitHub Actions APK build: `.github/workflows/android.yml`.
- Actual Xiaomi Vela RPK build workflow: `.github/workflows/rpk-builder.yml`.
- Pinned AIoT-toolkit CLI: `aiot-toolkit@2.0.5`.
- Debug builds run `aiot build`.
- Release builds run `aiot release`.
- ZIP path validation and extraction safeguards.
- RPK output uploaded as a GitHub Actions artifact.

## Build an RPK

1. Host the project ZIP at a direct HTTPS download URL.
2. Open **Actions → Build Xiaomi Vela RPK → Run workflow**.
3. Paste the ZIP URL and choose `debug` or `release`.
4. Wait for the workflow to finish.
5. Download the `rpk-...` artifact from the completed workflow run.

The ZIP must contain a Xiaomi Vela JS project with `package.json` and `src/manifest.json` at its root, or inside one top-level folder.

The workflow accepts direct HTTPS ZIP URLs, limits downloads to 100 MiB and rejects unsafe ZIP paths, symlinks, excessive entry counts and excessive unpacked size.

## Release signing

Create a GitHub Actions environment named `release-signing` and add these environment secrets:

- `RPK_CERTIFICATE_PEM`: full PEM certificate text.
- `RPK_PRIVATE_KEY_PEM`: full PEM private-key text.

Only run Release builds for source projects you trust. Project dependency installation and compilation execute project-controlled code; never provide signing secrets to untrusted projects. GitHub environment protection/required reviewers are recommended.

Do not commit PEM files, private keys, passwords, or signed packages to this repository.

## Scope

AIoT-toolkit 2.0.5 packages Xiaomi Vela JS `.ux` applications. It is not a universal packager for every Xiaomi/Redmi watch or Mi Band generation. Device compatibility depends on the device family, firmware/runtime and supported Vela project format.

## Official references

- Xiaomi AIoT-toolkit: https://iot.mi.com/vela/quickapp/en/tools/toolkit/start.html
- Xiaomi project structure: https://iot.mi.com/vela/quickapp/en/guide/start/project-overview.html
- Xiaomi build parameters: https://iot.mi.com/vela/quickapp/en/guide/start/toolkit-params.html
- npm package: https://www.npmjs.com/package/aiot-toolkit

## Local Android runtime experiment

- The app now embeds the Node.js Mobile 18.20.4 Android shared library at APK build time and includes a small runtime smoke-test button.
- The smoke test is only a Node.js runtime check. It does **not** yet execute `aiot-toolkit`, import the selected ZIP, or create an RPK.
- AIoT-toolkit 2.0.5 compatibility is still under investigation because Node.js Mobile does not support every desktop Node.js API. In particular, CLI dependencies that rely on process spawning or platform-specific binaries need separate verification.
- The runtime library is downloaded from the upstream Node.js Mobile release during the Android build; its binaries are not committed to this repository.
