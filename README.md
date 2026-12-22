<p align="center">
  <a href="https://manideep230.github.io/nimflick/"><img src="docs/banner.png" width="100%" alt="Nimflick — Point once. Find it again. Try the interactive demo."></a>
</p>

<p align="center">
  <a href="https://github.com/Manideep230/nimflick/actions/workflows/desktop.yml"><img alt="Desktop builds" src="https://github.com/Manideep230/nimflick/actions/workflows/desktop.yml/badge.svg?branch=main"></a>
  <a href="https://adoptium.net/temurin/releases/?version=21"><img alt="Build with JDK 21" src="https://img.shields.io/badge/JDK-21-394481?style=flat"></a>
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/license-MIT-17765c?style=flat"></a>
</p>

<h1 align="center">Nimflick · Offline desktop assistant for Windows and macOS</h1>

<p align="center">
  <strong><a href="https://manideep230.github.io/nimflick/">Try the live demo</a></strong> &nbsp;·&nbsp;
  <a href="#quick-start">Quick start</a> &nbsp;·&nbsp;
  <a href="docs/guide.md">User guide</a> &nbsp;·&nbsp;
  <a href="docs/guide.md#optional-local-ai">Local AI</a> &nbsp;·&nbsp;
  <a href="docs/design.md">Architecture</a> &nbsp;·&nbsp;
  <a href="CONTRIBUTING.md">Contribute</a>
</p>

**Teach Nimflick a toolbar button once. Move the window, change the zoom and ask “Where is Bold?”** Nimflick searches the new screenshot on your computer. A marker shows where it found the button. If two icons match, it asks you to narrow the search.

Visual matching works offline without an account, an API key or a GPU. For local AI assistance, ask an **Ollama** vision model about a selected area or dictate a task with **whisper.cpp**. Review each action before it runs.

**New in the 0.2 preview** · Five-size image matching, natural-language shortcuts for learned buttons and structured replies from local vision models. [See how matching works](docs/design.md#how-a-spot-is-learned).

<p align="center">
  <a href="docs/practice.gif"><img src="docs/preview.png" width="94%" alt="The Practice canvas highlights the first checkbox and shows the proposed click for approval."></a>
  <br>
  <a href="docs/practice.gif">Watch the practice demo</a> · <a href="docs/preview.png">Full-size screenshot</a>
</p>

## Quick start

**Try it in your browser.** [Remember the star, drag the note and find it again](https://manideep230.github.io/nimflick/#demo). This one-size example searches pixels inside the sample scene. It needs no install or screen permissions.

**Try the app.** [Get a development build](docs/build.md#get-a-development-build) for Windows, Apple silicon, or Intel Mac. Each native archive includes Java. Windows builds are unsigned and macOS builds are not notarized.

**Build from source.** Install a [JDK 21](https://adoptium.net/temurin/releases/?version=21). The build uses the JDK alone. Clone the repository or [download the source](https://github.com/Manideep230/nimflick/archive/refs/heads/main.zip).

```sh
git clone https://github.com/Manideep230/nimflick.git
cd nimflick
java Build.java test
java -jar build/app/Nimflick.jar
```

If you downloaded the ZIP, open a terminal in the extracted directory and run the last two commands.

**Try it without screen access.** Nimflick opens in **Practice** with the first checkbox highlighted. Choose **Run in practice**, then try **Switch theme**. The demo changes a sample note without interacting with your other apps.

## Teach a button

1. Open a blank document on your primary display. In **Desktop**, select **Capture in 3s** and switch to the editor.
2. Click the **Bold** icon in the preview. Choose **Teach spot**, inspect the small image, and name it `bold`.
3. Move the editor window and capture it again. Enter `find bold` and select **Preview**. Choose **Show on screen** to see a four-second marker.
4. To try a click, capture again, switch to **Act**, and preview `click bold`. Check the target before approving.

Nimflick keeps up to ten visual bookmarks in memory for this session. It checks 75%, 100%, 125%, 150% and 200% of the saved size. Resized matches only show a marker. Theme changes or redrawn icons may need a new example. If several controls match, drag a smaller search area over the preview.

## Choose how to work

| Mode | Try it | What happens |
| --- | --- | --- |
| **Practice** | `Check the next task` | Preview a change to the built-in sample note. |
| **Guide** | `find bold` | Locate a learned button without clicking it. |
| **Act** | `scroll down` | Review a three-tick scroll at the center of your selection. |
| **Ollama** · optional | “Where is the line spacing menu?” | Approve a crop and ask a local vision model for one suggestion. |
| **whisper.cpp** · optional | Dictate a task | Review the transcript in the task field before requesting a step. |

> [!IMPORTANT]
> This is a developer preview for the primary display. Check every target. Use **Stop** during the countdown or **Esc** while Nimflick has focus. The app cannot verify which field receives text. Avoid terminals, password fields, payments, and irreversible actions. Read [Safety and privacy](SECURITY.md) before using Act.

## Builds and development

The [desktop workflow](https://github.com/Manideep230/nimflick/actions/workflows/desktop.yml) targets Windows x64, Apple silicon, and Intel Macs. Each successful job produces a native app archive and a portable Java 17+ JAR. See the [build guide](docs/build.md) for local packaging and verification.

Automated tests use synthetic screenshots, simulated input, and local HTTP fixtures. They do not establish live recognition accuracy or validate OS permissions on your computer. [Report a bug](https://github.com/Manideep230/nimflick/issues/new/choose) with a reproducible example, or start with the [contribution guide](CONTRIBUTING.md).

## Help improve recognition

Try the same button before and after a zoom change. [Tell us what worked or failed](https://github.com/Manideep230/nimflick/issues/new?template=bug_report.yml) with your OS and zoom level. Please use a sample document and leave out personal data. If Nimflick saves you time, **star the repository** so you can find it again.

## License

[MIT](LICENSE) · Maintained by [@Manideep230](https://github.com/Manideep230) and contributors. External runtimes and models have their own licenses.
