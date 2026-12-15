# Editing a scene

Open a trusted asset folder and a `.j3s` scene. For a quick test, choose a model, duplicate it, move the copy, then link the pair as a prefab and run the scene with F6. Transform tools also work in the `.j3o` model editor. The table in the [README](../README.md#work-in-the-editor) lists shortcuts.

## Block out a level

1. Use **+ Add → Floor** to create a 10 × 10 platform at the camera target. Add a cube or cylinder. Press W and drag the blue Y arrow to raise it clear of the floor.
2. Press Ctrl+D to duplicate. Drag the red X or green Z arrow to move the copy sideways. Press End to drop it. Each selected object casts a ray straight down from the center of the bottom of its world bounds. Other selected branches and hidden surfaces are ignored. An object stays put if there is no support below it.
3. Shift-click the original and press Ctrl+G to group the pair. The pivot starts at the mean of their origins. Press F to frame it and Shift+H to isolate it. Use **Show all hidden objects** or Alt+H to return to the level.
4. Drag a group onto another parent in the hierarchy. Its world position, rotation and scale stay fixed. Ctrl+Shift+G ungroups a plain node. Nodes with controls, lights, metadata or special render settings stay intact. Ctrl+Z reverses a hierarchy edit.

## Select and inspect

* Click a mesh to pick it. Ctrl-click or Shift-click toggles membership. Right-click also picks. In the hierarchy, Ctrl-click toggles and Shift-click extends a range. **Find** searches by name, parent and type.
* Press **Q** for selection without handles. Drag a box around the projected centers of object bounds. Shift adds hits and Ctrl toggles them. The box can reach behind other surfaces. Hidden branches are excluded. A linked model counts as one object. Above 48 selected roots, one box encloses the selection to limit overlay draws.
* **H** hides the selection. **Shift+H** isolates the selection by hiding its sibling branches. The hierarchy remains available. These temporary changes only affect the viewport. They leave the file, undo history, scene layers and Play snapshot alone.
* Select several objects. In the Inspector, a dash marks a mixed value. Enter a local position, rotation in degrees or scale for a single axis and press Enter. Esc or leaving the field cancels uncommitted text. The remaining axes retain their individual values. A parent and its selected children move once as a unit.

## Transform a selection

**W** moves, **E** rotates and **R** scales. G and S still select move and scale. **Local** uses the first selected root's orientation for movement and rotation. Per-axis scaling uses each object's own local axis. Esc or loss of focus cancels a drag.

Use **Snap** or Ctrl+Alt+S to toggle snapping. Hold Ctrl while dragging to invert the current setting. **Scene → Snap increments** changes the defaults of 1 unit, 15° and 0.1 scale steps for this document. Steps are relative to the initial pose. Ctrl+Alt+G moves each origin to the nearest world grid point even when Snap is off.

Ctrl+M applies a uniform factor and a world-axis rotation about the mean of the selected origins, followed by a world-space offset. **Reset local transforms** sets local position to zero, rotation to identity and scale to one. Each drag, numeric edit, duplication or deletion takes one undo step. A zero-scale parent can make a world-to-local conversion impossible. The editor cancels the gesture in that case.

[TransformBatch](../src/main/java/com/ss/editor/control/transform/TransformBatch.java) stores the initial poses and checks all computed poses before applying them. [GizmoDrag](../src/main/java/com/ss/editor/control/transform/GizmoDrag.java) projects the axis at mouse-down, skips unchanged input and samples the release position. [HierarchyEdit](../src/main/java/com/ss/editor/model/scene/HierarchyEdit.java) checks child indices before mutation. Its change list lets the editor update the trees and selection after the render thread applies the edit.

## Reuse a group as a prefab

1. Select one or more siblings on the same layer in a scene. Keep the full subtree visible, with no conflicting layer assignments.
2. Press Ctrl+Shift+E and enter a name without an extension. The editor writes a new `Prefabs/<name>.j3o` and replaces the group with a native jME `AssetLinkNode`. The instance origin is the mean of the sibling positions. Existing assets are never overwritten by this command. Undo restores the original group and keeps the new file so other scenes can still reference it.
3. Press Ctrl+I to insert another project model at the camera focus. Move, rotate and scale the wrapper to place the instance. The wrapper holds the placement and source key. Children belong to the source model.
4. Select one link and choose **Scene → Select all instances** to select visible instances of the same source. Press Shift+H and F to inspect them together.
5. Select a link and choose **Scene → Open prefab source**. Save the source, return to the scene and press Ctrl+F5. The editor loads all top-level single-source links before replacing any contents. A load failure leaves the current instances intact. Refresh does not dirty the scene.
6. Choose **Unpack prefab** for an independent copy. The wrapper becomes an ordinary node, retaining its transform. Undo restores the link. Instances with their own lights or controls must move those into the source first.

Keep model paths stable. Renaming a source on disk does not rewrite references in other scenes. There is no per-child override system.

## Play an unsaved scene

Press **F6** in a scene. The editor exports the current graph and camera to a temporary snapshot. A second JVM starts a jME application with its own renderer, scene graph and asset cache. It attaches the scene's app states and filters. Unsaved node edits are included. Referenced files, including linked models and textures, come from disk. Save changes to those assets before testing them.

| In the editor | In the Play window | Effect |
| --- | --- | --- |
| F7 | P | Pause or resume simulation |
| Shift+F7 while paused | N | Advance one update and stay paused |
| F6 | Esc | Stop and discard the running scene |

Drag to look around and use WASD to fly. Closing the scene tab stops its session. Play does not save the document or add an undo step. The child runs trusted project code with your permissions. Scripts and controls can still write files. The player starts the exported scene, so custom startup code in a separate game's main class will not run automatically.

## Shared GPU preview

On Linux with the Prism ES2 pipeline and desktop GL, launch from a recursive checkout.

```sh
./gradlew run -PsharedTexture
```

Press **F9** in a model or scene. Drag to orbit, scroll to zoom, or turn on **Orbit**. Esc closes the preview. This separate window displays geometry from a snapshot. It omits editor overlays, controls, game simulation and post-processing. Use F6 to test scene behavior. Close and reopen the preview after editing the scene.

The optional Gradle sources patch `javafx.graphics` using the pinned jme-jfx integration. [PrismGameView](../src/shared/java/com/ss/editor/preview/PrismGameView.java) loads a detached graph. The bridge creates a sibling GL context, attaches Prism's texture to a jME framebuffer and renders into it. This avoids application CPU pixel readback for the preview. Context synchronization and Prism composition still cost time. The editor suspends the main viewport until the preview releases its GL resources. The smoke test uses a JavaFX snapshot only to verify pixels.

The normal launcher and packaged application do not include the patch. The main editable viewport uses asynchronous PBO readback with synchronous fallback. With `-PmappedPbo`, FX copies from the completed GL mapping into its PixelBuffer, avoiding one intermediate CPU copy. A Prism upload may still occur. The editor releases the mapping on the jME thread before closing its context. `-PsyncReadback` takes precedence.

## Reproduce large selections

Run `./gradlew editorSmoke -PsceneBenchmark -PprismOrder=sw -PrequirePbo`. After the four steady rendering samples, the benchmark selects all 1,026 mesh objects in the generated district, clears the selection and repeats five times. It verifies the identities after each selection. The first pass reveals collapsed branches. The remaining passes reuse the expanded hierarchy.

An example run on Linux with Xvfb, Mesa software rendering and JavaFX 25 took 121.47 ms on the first call. The next five calls took 32.42, 20.94, 27.13, 24.65 and 22.22 ms, with a median of 24.65 ms. These values measure only the synchronous JavaFX selection call. They exclude scene traversal, subsequent inspector updates, layout and presentation. Even the median exceeds a 16.67 ms frame budget. Use repeat runs on the target hardware when judging changes.

[AbstractNodeTree](../src/main/java/com/ss/editor/ui/controller/tree/AbstractNodeTree.java) computes the rows to reveal in one traversal, before submitting the selection to JavaFX. [SelectionOverlay](../src/main/java/com/ss/editor/state/editor/impl/scene/SelectionOverlay.java) caps the number of outline geometries. Large groups still require a pass over their bounds each frame.

## Measurements and reproduction

These short runs used JDK 25, JavaFX 25.0.5.1, Linux Xvfb and Mesa software GL with a four-CPU quota. The district contains 1,026 geometries. For each pass the 429×678 editable viewport used software Prism and JFR. We discarded two intervals and averaged the next four roughly one-second intervals, then reversed the run order. The p95 column averages the four individual interval percentiles. [Raw interval samples](scene-readback.csv) include the estimated RGBA payload.

| Pass | Order | Transfer | jME frames/s | Readbacks/s | Mean interval p95 (ms) |
| --- | --- | --- | ---: | ---: | ---: |
| 1 | First | Mapped PBO | 52.32 | 42.40 | 34.58 |
| 1 | Second | Staged PBO | 60.13 | 50.43 | 22.97 |
| 2 | First | Staged PBO | 59.98 | 47.87 | 22.73 |
| 2 | Second | Mapped PBO | 58.55 | 51.20 | 25.15 |

Staged PBO remains the default. It had steadier frame intervals in both passes. Mapped readback delivered more frames in the second pass only. Completed readbacks measure bridge publication. JavaFX may skip frames, and neither counter measures display presentation. Even the best p95 exceeded the 16.67 ms budget for 60 Hz.

A separate ES2 run rotated the district in the shared preview. After two warmup intervals the 800×480 producer reported 50.78, 54.89, 47.37 and 47.99 draws/s. The main readback count stayed constant. The resolution, camera motion, overlays and Prism pipeline differed from the editable viewport, so the rates cannot establish a speedup. The window checks also passed with a local OpenJFX 28 SDK on X11. Physical GPU drivers, native Wayland, Windows and macOS still need validation.

Run from a graphical session. On a headless Linux host use the [Mesa and Xvfb setup](../README.md#check-the-editor), prefix each command with `xvfb-run -a` and add `-PforceGpu` to the ES2 commands if required for Mesa. Save each `build/profiles/editorSmoke.jfr` before repeating a profile.

```sh
./gradlew clean build installDist
./gradlew editorSmoke -PrequirePbo -PplaySmoke
./gradlew editorSmoke -PsyncReadback
./gradlew editorSmoke -PsharedTexture -PmappedPbo -PrequirePbo
./gradlew editorSmoke -PsceneBenchmark -Pprofile -PprismOrder=sw -PrequirePbo
./gradlew editorSmoke -PsceneBenchmark -Pprofile -PprismOrder=sw -PrequirePbo -PmappedPbo
./gradlew editorSmoke -PsceneBenchmark -Pprofile -PsharedTexture -PrequirePbo
```

The regular smoke path checks the rendered handle, release and Escape, grouped undo and redo, prefab round trips, and optional Play or GPU preview. Benchmark mode skips the interactive edits to keep the district fixed. It saves `build/reports/district.png` and, with the preview enabled, `build/reports/shared-district.png`.
