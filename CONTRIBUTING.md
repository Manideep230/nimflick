# Contributing to Nimflick

Thanks for helping improve Nimflick. A useful first contribution is a minimal example of a control that becomes hard to locate after a window moves.

## Before opening an issue

Search [existing issues](https://github.com/Manideep230/nimflick/issues) first. For a new bug, use the [issue forms](https://github.com/Manideep230/nimflick/issues/new/choose) and record the OS build, CPU, display scale, Java version and mode. Use synthetic examples. Keep real screenshots, recordings, documents, tokens and personal details out of public reports. For a security concern, follow [SECURITY.md](SECURITY.md).

## Open a pull request

1. Fork the project and make a branch for one change.
2. Follow the [build guide](docs/build.md) with JDK 21. Run `java Build.java test` before and after the change.
3. Add a regression test using the fake device in [Tests.java](test/nimflick/Tests.java) for desktop input changes. Check that malformed model output cannot trigger an action.
4. For UI changes, run `java Build.java preview` and review the generated practice assets. Do not include private captures or compiled outputs.
5. Explain the user-visible change, platforms tested, and any remaining limitations. Identify changes to permissions, network requests, data retention, or the action approval flow.

Keep review focused on behavior and reproducible evidence. Follow the [code of conduct](CODE_OF_CONDUCT.md).

## Browser demo

Open [the demo](https://manideep230.github.io/nimflick/) or serve the `docs` directory locally. With Node.js installed, run `node test/site.cjs` to check the sample matcher, page metadata, image dimensions and links. Node.js is optional for the Java app. Try dragging the note yourself, then reset and use the Move window button. Both paths should find the star. The demo only has access to the sample scene.

## Manual release checklist

Run this on each supported OS in a disposable desktop session. Record the OS build, architecture, display scale, Java version and result for each step. Avoid real accounts, messages and documents.

- [ ] Launch with no local services. Confirm Practice opens without microphone or screen prompts.
- [ ] Change the theme and check two tasks. Verify Guide does not change a checkbox.
- [ ] Capture a blank editor. Check the preview at normal and high display scaling.
- [ ] Deny and grant relevant permissions using the OS settings. Check that failed captures show a helpful error.
- [ ] Mark a harmless viewport target. Verify marker placement and automatic dismissal.
- [ ] Teach a toolbar icon, move the editor, recapture and find it. Try a duplicate and a scale change. Confirm duplicates are rejected and resized matches show only markers.
- [ ] Cancel during the countdown. Change the foreground window after capturing and check the stale-screen warning.
- [ ] Approve a single harmless click. Confirm the preview clears and no second step runs.
- [ ] Type a short test line in a blank field on a US layout. Move the pointer during a longer line and verify interruption.
- [ ] With an installed local vision model, inspect the selection confirmation, reject a proposal, and try an ambiguous prompt. Verify that a question in Act cannot request a click.
- [ ] With a local speech server, discard a clip and transcribe another. Verify that no transcript runs automatically.
- [ ] Build a native app with `java Package.java`. Launch it from a fresh folder and repeat the permission checks.
