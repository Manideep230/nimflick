# Using Nimflick

[Home](../README.md) · [Builds](build.md) · [Safety and privacy](../SECURITY.md)

## Start in Practice

Select a checkbox, the star, or the theme icon on the sample note. **Preview** shows the proposed step. **Guide** points to the control. **Act** changes the practice note after approval. **Reset** restores the original list.

Practice understands a small set of commands, including `Star this note`, `Switch theme`, `Check the next task`, and `Type See you at dawn`. The microphone is optional and has its own permission prompt.

## Capture and select

Choose **Desktop** and select **Capture in 3s**. Nimflick hides its window. Switch to the target app on your primary display. When the preview appears, click a spot to mark it or drag a rectangle to narrow the search area. A preview click only selects a target.

A fresh capture starts in the mode you selected. Guide places a marker for four seconds without moving the system pointer. Act performs one approved operation. Each operation clears the preview. Idle captures expire after three minutes.

### System permissions

- **Windows** — Use applications running at the same privilege level. Elevated windows and protected content may block capture or input.
- **macOS** — Allow Screen Recording for capture and Accessibility for input when prompted. Grant Microphone only for recording. When running a JAR, the OS may identify the Java launcher or the terminal. Restart the app if the OS asks.

## Commands without a model

| Command | Mode | Effect |
| --- | --- | --- |
| `find bold`, `locate bold`, `show me bold` or `where is bold?` | Guide or Act | Locate the spot named `bold` and propose a marker. |
| `click bold` | Act | Review one original-size match. Resized matches and Guide always use markers. |
| `scroll up` or `scroll down` | Act | Move to the center of the selected area and scroll three ticks. |
| `type Hello world` | Act | Confirm the line, then focus a blank text field during the countdown. No Enter key is sent. |

Typing supports 1–120 printable US keyboard characters. Turn off Caps Lock and release modifier keys. A visual comparison cannot verify keyboard focus. Use a disposable document for your first test.

### Manage learned spots

Click a distinctive icon in the preview, then select **Teach spot**. Inspect the 57 × 37 pixel patch and enter a unique name. Up to ten patches stay in memory across captures. Use **Spots** to recall one or forget all of them. **Clear**, switching to Practice, and quitting also forget the patches. **Cancel** discards the current preview but keeps learned spots.

### Find a button after zooming

Teach the control once, change the zoom, capture the window again and ask `where is bold?`. Nimflick compares five sizes relative to the patch you saved, from 75% to 200%. It shows the estimated size when it finds a resized control. To click a resized button, inspect and teach the new appearance first. If multiple matches are visible, narrow the search with a rectangle. If a theme or layout has changed, teach a fresh spot.

## Optional local AI

### Ask about a selection

Install a version of [Ollama](https://ollama.com/) that supports [structured outputs](https://docs.ollama.com/capabilities/structured-outputs) and choose a local vision model that fits your machine. To obtain the default model, run the following command.

```sh
ollama pull qwen2.5vl:7b
```

Start Ollama. Use Nimflick’s sliders button if you installed a different vision model. Capture the screen and drag a rectangle around the relevant controls. Enter a question such as “Where is the paragraph menu?” and review the selection before confirming.

Questions ask for a marker or explanation. To request a click proposal, select Act and start your task with `click `. A proposal still needs your approval.

The request sends the crop and your task to `127.0.0.1:11434/api/generate`. Guide accepts a pointer or explanation. Act can also propose one click. A model cannot supply keystrokes. The server and model determine how they process the request, so check their configuration before sharing private material.

### Dictate a task

Use system dictation in the task field or run a [whisper.cpp server](https://github.com/ggml-org/whisper.cpp/blob/master/examples/server/README.md) with a local model. From a built whisper.cpp checkout with the base English model available, the command is as follows. Adjust the executable path for your build on Windows.

```sh
./build/bin/whisper-server -m models/ggml-base.en.bin --host 127.0.0.1 --port 8080
```

Choose the microphone, confirm recording, speak, then press the square. Recording ends after 15 seconds. Approve transcription to send the in-memory WAV clip to `127.0.0.1:8080/inference`. Check the editable transcript before asking for a step.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Blank or stale preview | Check capture permissions, make the app visible on the primary display, and capture again. |
| Multiple matches | Drag around just one toolbar and repeat the command. |
| No close match | Restore the original zoom, theme, and display scale. Move off the icon to clear its hover state or teach it again. |
| Screen changed | Let animations finish and take a fresh capture. Keep the target visible during approval. |
| Model unavailable | Check the server port and selected model name. Try Guide with a manually chosen spot first. |
| No microphone input | Check permission and support for 16 kHz mono recording. Use system dictation as an alternative. |
