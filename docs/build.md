# Build and verify

[Home](../README.md) · [User guide](guide.md) · [Contributing](../CONTRIBUTING.md)

## Get a development build

Open [Desktop builds](https://github.com/Manideep230/nimflick/actions/workflows/desktop.yml), choose a successful run on `main`, and select the artifact for your platform. GitHub may ask you to sign in. Extract the artifact, then unpack its native ZIP before launching the application. Keep the Windows executable alongside the bundled runtime.

| Artifact | Native application |
| --- | --- |
| `Nimflick-windows-x64` | `Nimflick/Nimflick.exe` |
| `Nimflick-macos-arm64` | `Nimflick.app` for Apple silicon |
| `Nimflick-macos-x64` | `Nimflick.app` for Intel Macs |

The workflow launches each native app in Practice and checks the ZIP for errors. On macOS it also verifies the processor architecture, ad hoc signature and microphone permission description.

These are development snapshots. Windows builds are unsigned. macOS builds use an ad hoc signature and have no Apple notarization. If your OS blocks a download, build locally from reviewed source. Avoid disabling system protections.

## Build locally

Install a complete [JDK 21](https://adoptium.net/temurin/releases/?version=21) and run the commands from the project root. Java source-file mode runs the build script. No build tool or external Java dependency is required.

```sh
java --version
java Build.java test
java -jar build/app/Nimflick.jar --smoke-test
java -jar build/app/Nimflick.jar
```

The tests require a temporary loopback socket and run without desktop input. The smoke test requires a graphical session. It creates a window, exercises Practice and checks that entering Desktop does not initiate capture. It exits without sending input to any external application.

## Package a native app

Run `java Package.java` on the intended operating system after a successful test build. Use a JDK matching the target CPU. Move any previous app out of `build/native` first.

The packager invokes `jpackage`, bundles a Java runtime, and smoke-tests the launcher. Inspect `build/native/Nimflick/Nimflick.exe` on Windows or `build/native/Nimflick.app` on macOS. For the portable build, use `java -jar build/app/Nimflick.jar` with Java 17 or newer.

To regenerate the banner, icon, screenshot, practice animation, and social preview from the app’s own artwork, run `java Build.java preview`. Check for platform font differences before committing regenerated assets.
