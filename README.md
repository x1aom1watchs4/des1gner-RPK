# RPK Builder

Android app starter built with Kotlin, Jetpack Compose and Material 3.

## Current status

- Material 3 starter interface
- ZIP file picker
- Debug / Release mode selection
- Local PEM certificate and private-key file pickers
- GitHub Actions workflow for building a debug APK

## Important

This is an initial UI/build scaffold, not yet a working RPK compiler. The actual RPK build backend must be integrated after confirming the supported Xiaomi device families, project manifest/layout, AIoT-toolkit version, command-line options and licensing.

AIoT-toolkit is a Node.js command-line tool. The intended first implementation is to run it in a controlled GitHub Actions build job rather than bundle a Node.js runtime into the Android app. Do not upload private signing keys to a public repository or print them in CI logs. A secure signing flow still needs to be designed before Release builds are enabled.

Different Xiaomi, Redmi Watch and Mi Band generations may use different runtimes and package formats; the app must detect supported formats instead of claiming universal compatibility.
