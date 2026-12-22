# How Nimflick works

[Home](../README.md) · [User guide](guide.md) · [Safety and privacy](../SECURITY.md)

Nimflick makes a single proposal from a screenshot, a learned spot, or a direct command. The approval screen separates target selection from native desktop input.

```mermaid
flowchart TD
  A[Desktop capture] --> B{Choose a target}
  B --> C[Select a point]
  B --> D[Match a saved spot]
  B --> E[Approve a crop for Ollama]
  C --> F[Review proposal]
  D --> F
  E --> F
  F --> G{Approved?}
  G -->|Cancel| H[Discard preview]
  G -->|Guide| I[Show marker]
  G -->|Act| J[Recheck screen and pointer]
  J -->|Changed| H
  J -->|Stable| K[Send one input step]
```

| Interaction | Implementation | Boundary |
| --- | --- | --- |
| Type or speak | Swing task field, Java Sound, optional whisper.cpp | Speech becomes editable text |
| See the screen | AWT Robot on the primary display | Explicit capture and three-minute preview lifetime |
| Identify a control | Manual selection, a learned patch, or Ollama vision | A model receives only an approved crop |
| Guide | Transparent Swing window with a ring and pointer | No mouse input |
| Act | One reviewed click, scroll or user-entered line | No action chain, shell, file API or model keystrokes |
| Interrupt | Cancel, countdown Stop, pointer checks | Already dispatched events cannot be recalled |

## How a spot is learned

[Spot](../src/nimflick/Spot.java) copies a 57 × 37 rectangle centered on the chosen icon. For each size (75%, 100%, 125%, 150% and 200%) the matcher samples both sides of strong edges in a four-by-four grid. It tries the strongest edges first. A coarse contrast check rules out flat backgrounds for resized candidates. Promising candidates receive a full RGB comparison. Resized matches have a separate error limit bounded by the variation of the patch. No learned image leaves the search routine for inference.

The search continues after finding a match, including at other sizes. Distinct hits more than six pixels apart cause a refusal. Only an original-size match can propose a click. Resized hits report their scale and can only show a marker. The matcher can miss rerendered glyphs, theme changes and intermediate sizes. Test fixtures cover independently resized screens with three interpolation methods. They measure synthetic cases only.

## What the model can return

[LocalAI](../src/nimflick/LocalAI.java) resizes the crop to at most 1440 pixels on its longest side. It uses the [Ollama generate API](https://docs.ollama.com/api/generate) with streaming off and a JSON schema that bounds the coordinates, explanation and action names. In Guide, or unless the user starts an Act task with `click `, the schema allows only markers and answers. Nimflick enforces the same rule again after decoding and rejects truncated replies. A successful proposal might look like this.

```json
{"action":"point","x":750,"y":220,"note":"The paragraph menu is near the upper right."}
```

[Action](../src/nimflick/Action.java) accepts only the four named fields. For pointer and click requests, coordinates must be integers from 0 through 1000. It maps the endpoints to the first and last pixels of the selection. Guide downgrades any proposed click to a pointer. Extra fields, unknown operations and duplicate keys are rejected. The model has no tool connection to the OS.

## Where execution happens

[Studio](../src/nimflick/Studio.java) owns the interface state on the Swing event thread. A version number drops late model results after cancellation. [Session](../src/nimflick/Session.java) hides the studio, counts down and schedules one background operation. [DesktopIO](../src/nimflick/DesktopIO.java) implements the native event boundary and exposes a small device interface for testing.

Before input it compares screen dimensions, samples the full display on a six-pixel grid and checks a denser region around a target. It checks pointer position before input, after pointer movement, and between characters. These checks can miss changes to focus, a small control or a newly opened window. The model cannot verify the outcome. The user inspects the result and decides whether to capture again.

## Where to start reading

Run `java Build.java test` and open [Tests.java](../test/nimflick/Tests.java). The tests generate synthetic targets, move them, introduce duplicates, simulate a human moving the pointer, and send dummy data to an ephemeral loopback server. Run `java Build.java preview` to regenerate the practice graphics from the same Swing components used by the app.


## Design reference

The public [Skydive overview](https://openai.com/index/meet-skydive/) inspired the distinction between guidance and desktop actions. Nimflick is an independent implementation with its own code, artwork, and local service interfaces. It has no affiliation with OpenAI.
