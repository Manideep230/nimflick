# Safety and privacy

## Use a low-risk test window first

Start with Guide. In Act, inspect the highlight and the action label before approving. Keep other windows stable. Use a blank document when testing text entry. Do not run as administrator. Avoid terminals, password fields, payment flows, and destructive or externally visible actions.

Nimflick has no OS-level control over which field receives a key. A screen comparison cannot prove focus or prevent a fast change after verification. Held modifiers, alternate layouts and Caps Lock may change the meaning of input. A model or visual match may point at the wrong control. The supported operations can still have real consequences.

## Data handling

- Full primary-display captures are held in process memory. The UI clears the preview after an action or cancellation, and expires idle previews after three minutes. A pending operation may still hold a reference until it returns.
- Teaching a spot retains its named 57 × 37 patch across captures until Clear, Forget all spots, switching to Practice, or quitting. Do not teach a patch with private information.
- The program does not intentionally save screen, audio or prompt histories. It disables the image disk cache. OS swap, crash reports and other software are outside its control. Clearing a reference does not securely erase memory.
- On approval, the selected region and prompt go to the local Ollama service. Recording and sending an audio clip are separately confirmed. These requests use loopback with proxies and redirects disabled. Verify which programs own the ports and how they handle data. Local services can log, retain, or forward requests. A model name alone cannot guarantee offline inference.
- Screen contents and model replies are untrusted. The action allowlist and Guide restrictions are enforced in code. Review every suggested target even when the explanation sounds plausible.

## Stop behavior

Esc works while Nimflick has keyboard focus. Use Stop on the countdown banner before it disappears. Keep the pointer in the upper-left six pixels to abort before input, or move it during typing. Input checks occur at discrete times. An event already delivered cannot be undone. A cancelled network operation may already have sent its data.

## Report a security issue

Use **Report a vulnerability** on the [Security tab](https://github.com/Manideep230/nimflick/security) when available. Otherwise, ask the [maintainer](https://github.com/Manideep230) for a private contact channel without describing the vulnerability publicly.

Include the affected commit or build, OS, Java version, and the smallest synthetic example that shows the unexpected behavior. Explain what input was approved and what actually happened. Omit private recordings, real screenshots, credentials, and documents.

The current development branch is the active target for fixes. Retest with a clean build from `main` when safe.
