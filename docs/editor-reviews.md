# Editor reviews and performance measurements

The review starts at [7cf4a05](https://github.com/8Keep/jMonkeyBuilder/commit/7cf4a05197ff56fa2c4cfc1850a5b5f81f4ae944), after the upstream merge, Java 25 and jME 3.10 update, and retirement of XBuf. It covers editor source, the support module, the integration boundary, the build and the release workflow.

The initial inventory covered 601 production Java files in the editor, 303 in support and two test files. Static checks looked for file writes, dynamic loading, global state, thread handoffs, frame copies, oversized classes and repeated code. Manual review followed the workflows below through the UI, worker, filesystem and render layers. The verification section separates automated coverage from remaining work. Some subsystems, especially old terrain, physics and animation tools, still need hands-on review with large real projects.

The [scene editing follow-up](scene-workflows.md) covers the subsequent transform extraction, linked models, Play process and viewport experiments. The counts and timings below refer to the original review.

## Feature selection

The reference workflows came from Godot's [editor commands and file actions](https://github.com/godotengine/godot/blob/master/editor/editor_node.cpp), [3D viewport navigation](https://github.com/godotengine/godot/blob/master/editor/scene/3d/node_3d_editor_plugin.cpp) and [debugger and performance monitors](https://github.com/godotengine/godot-docs/blob/master/tutorials/scripting/debug/debugger_panel.rst). The implementation uses JavaFX and jME's own scene graph and assets.

| Task | Implemented workflow | Where to try it |
| --- | --- | --- |
| Learn commands without memorizing shortcuts | Search enabled commands and see key bindings | Navigate → Command palette |
| Locate an asset in a large project | Ranked search over the project index with multi-word queries | Navigate → Quick open asset |
| Get back to the part of a scene being edited | Search the hierarchy, select an object and frame it or the whole scene | Navigate → Find scene object, Frame selection, Frame entire scene |
| Compare three views while iterating | Store and recall three camera poses per model or scene | Navigate → Camera bookmarks |
| Keep multiple documents safe | Dirty indicators, Save All, Close All, external-change prompts and save-aware undo | File menu and tab close |
| Recover a mistaken deletion | Search the project trash and restore the original path | File → Restore deleted asset |
| Edit shaders and material definitions | Background highlighting, clean undo state on load and UTF-8 round trips | Open a GLSL or j3md file |
| Inspect viewport cost | Frame intervals, readback rate, estimated payload, render counters and delivery limits | View menu, F8 and statistics toolbar button |
| Compare renderer changes | Reproducible district scene, index benchmark, JFR and SDK substitution | [Run and profile](../README.md#profile-rendering) |

## 1. Document integrity

**High risk.** A save that truncates its destination before export succeeds can destroy the previous good revision. Counting undo steps also confuses a different edit at the same depth with the saved document.

* [AtomicFiles](../src/main/java/com/ss/editor/file/AtomicFiles.java) verifies identity, size and modification time, stages beside the target, forces the file, preserves POSIX permissions where available, checks the revision again and requests atomic replacement. A filesystem without atomic rename support reports failure.
* [EditHistory](../src/main/java/com/ss/editor/model/undo/EditHistory.java) gives each edit its own revision. Undo and redo advance history only after their callbacks return. [EditorAreaComponent](../src/main/java/com/ss/editor/ui/component/editor/area/EditorAreaComponent.java) coordinates saves, tab closure and workspace changes. Cancelling a conflict leaves the dirty tab open.
* [AbstractTextEditor](../src/main/java/com/ss/editor/ui/component/editor/impl/AbstractTextEditor.java) handles UTF-8, the optional BOM and LF or CRLF in one place. Mixed line endings are normalized. Reloading a clean text file and overwriting a changed file are separate operations.

**Limits.** Metadata checks can miss an equal-size change with the same timestamp and file identity. Another process can write after the last check. Save All stops on failure and leaves earlier successful saves in place. A terrain texture and its scene are separate writes. Keep backups and use version control.

## 2. Project isolation, asset deletion and recovery

**High risk.** A downloaded asset folder could previously influence executable class loading and serialized workspace state. Deleting a model could also remove materials referenced by other assets.

* [WorkspaceManager](../src/main/java/com/ss/editor/manager/WorkspaceManager.java) loads user-local preferences keyed by the normalized project path. No state is migrated from the asset directory. [ClasspathManager](../src/main/java/com/ss/editor/manager/ClasspathManager.java) uses the explicitly configured additional classpath. [ProjectPaths](../src/main/java/com/ss/editor/file/ProjectPaths.java) checks resolved paths on the main project load and save paths, including the parent of a recreated document.
* [AssetTrash](../src/main/java/com/ss/editor/file/AssetTrash.java) moves only the selected file or directory. Cross-volume moves fail safely. Recovery requires an existing parent and an unused destination name. The store is local, per project and has no automatic expiry.
* [Workspace](../src/main/java/com/ss/editor/model/workspace/Workspace.java) moves tab IDs, expanded folders and settings, including closed documents, when the editor moves a subtree. A watcher deletion alone no longer destroys bookmarks during file replacement.

**Limits.** Only open trusted projects. Groovy, configured libraries, binary scene loaders and media codecs run with the editor's permissions. Local workspace preferences still use Java serialization. Path checks do not provide a sandbox against hostile concurrent directory changes. External renames lack a reliable mapping to the old path.

## 3. Maintainability and editor APIs

**Finding.** Mutable descriptors, repeated editor lifecycle code and lookups by display name made behavior hard to trace. The previous workspace incremented a change counter even when nothing read it.

* [EditorDescription](../src/main/java/com/ss/editor/ui/component/editor/EditorDescription.java) declares a stable ID, label, factory and normalized extensions. [EditorRegistry](../src/main/java/com/ss/editor/ui/component/editor/EditorRegistry.java) rejects duplicate IDs, keeps specific handlers ahead of the universal text fallback and creates editors without reflective construction.
* Document preparation can load detached data on a worker and return an FX action. Pending opens are checked against the active workspace and the original file revision. The workspace no longer needs a callback from every camera or tool setter.
* [CodeHighlighter](../src/main/java/com/ss/editor/ui/component/editor/impl/CodeHighlighter.java) replaces duplicated matching code with a forward scan for GLSL and material definitions. Highlighting runs on a snapshot after a short typing pause. Stale completions are ignored. A test covers a 600,000-character unfinished comment.

**Remaining work.** The production editor is roughly 4,900 lines smaller. It still has 23 Java files over 500 lines and more than 500 imports of legacy RLib types. The largest are the scene app state and scene file editor. Extracting their transform handling and tool panels should come with interaction tests for each tool. New commands and dialogs have English labels. Existing German and Russian bundles resolve their keys, with fallback to the base bundle.

## 4. Interaction and navigation

**Finding.** Whole-window coordinates and viewport coordinates diverge when panels or toolbars occupy part of the window. A model that fits a landscape viewport can be cropped after a resize.

* [ViewportPane](../src/main/java/com/ss/editor/ui/component/editor/ViewportPane.java) defines the local 3D area for rendering and input. [CameraFraming](../src/main/java/com/ss/editor/model/CameraFraming.java) uses the narrower frustum dimension, bounding volume and near plane. The window test dispatches mouse input and checks an actual jME ray pick.
* [EditorMenuBarComponent](../src/main/java/com/ss/editor/ui/component/bar/EditorMenuBarComponent.java) supplies menu actions, shortcuts and command search from the same definitions. [SearchPalette](../src/main/java/com/ss/editor/ui/navigation/SearchPalette.java) supports keyboard selection, debounced queries and stale-result rejection. Scene search takes a hierarchy snapshot on the render thread. Text matching uses the snapshot on a worker.
* Camera bookmarks store an immutable pose. The scene grid follows the target in whole cell steps. Cell spacing doubles at increasing camera distances. The model grid stays fixed.

**Remaining work.** Verify keyboard navigation and focus with assistive technology, non-US layouts, HiDPI monitor changes and native window managers. The synthetic pick test covers one projected position after resize.

## 5. Rendering, scheduling and memory

**High risk.** The render thread can still have an edit queued when JavaFX receives Save. Traversing the live graph concurrently could lose that edit or export transient editor state.

* [ExecutorManager](../src/main/java/com/ss/editor/manager/ExecutorManager.java) orders scene export and material capture after earlier jME edits. Waiting for export to start is bounded. Once it starts, staging stays valid until completion. The window test queues a change immediately before Save and verifies it after reimport.
* [EditorViewport](../src/main/java/com/ss/editor/EditorViewport.java) sizes the framebuffer to the visible pane, disables inactive views and supports PBO and synchronous transfer. [ViewportMetrics](../src/main/java/com/ss/editor/model/ViewportMetrics.java) samples only when requested. The separate [statistics panel](../src/main/java/com/ss/editor/state/editor/impl/StatsAppState.java) reads jME's own labels and sends a snapshot to FX once per second while enabled.
* [JavaFXImageManager](../src/main/java/com/ss/editor/manager/JavaFXImageManager.java) decodes previews on workers with a revision and size key, skips stale requests on recycled views and avoids temporary PNG files. The cache evicts at 1,024 entries or 8,388,608 pixels, about 32 MiB of raw four-byte pixels. Decoder scratch memory, animated frames, native objects and retained views can exceed this estimate.

**Remaining work.** The synchronous save API waits for export. Large scene and terrain saves may pause interaction. Measure those pauses with representative projects before introducing background saves with immutable snapshots. There is still a CPU-visible pixel path, a mailbox copy and potential Prism upload.

## 6. Project scale and resource changes

**Finding.** Repeated traversals and per-query sorting are easy to miss on a small test project.

* [AssetWatcher](../src/main/java/com/ss/editor/file/AssetWatcher.java) registers directories and indexes regular files in one background walk, watches populated folders moved into the project and coalesces changes. It skips staging files, version-control internals and workspace metadata. Overflow requests a refresh.
* [AssetIndex](../src/main/java/com/ss/editor/file/AssetIndex.java) maintains path order as files arrive. Searches reuse a snapshot, release the watcher lock before matching, and retain bounded results per rank. Exact file names precede prefixes, name fragments and directory matches.
* [ResourceManager](../src/main/java/com/ss/editor/manager/ResourceManager.java) invalidates loaded jME keys for affected paths and ignores callbacks from a replaced watcher.

**Remaining work.** Watch services vary across operating systems and network mounts. F5 forces a rescan. A long-running stress test with a build tool repeatedly replacing whole output trees would provide additional coverage.

## 7. Release and verification

The [workflow](../.github/workflows/build.yml) builds and packages with JDK 25, then runs the real editor under Xvfb with both readback paths. [EditorSmoke](../src/test/java/com/ss/editor/EditorSmoke.java) uses a temporary home, a generated project and a real jME context. [NavigationSmoke](../src/test/java/com/ss/editor/NavigationSmoke.java) drives the menus and search windows. The [unit tests](../src/test/java/com/ss/editor) also exercise failed writes, history branching, hidden layers, index changes, trash recovery, editor selection, workspace moves, camera math and metrics.

Before a public release, confirm redistribution rights for the RLib-FX and emitter snapshots identified in [support](../support/README.md). Run native Windows, macOS and Linux checks with hardware graphics, high-DPI input and large representative projects. Test legacy animation imports, jBullet behavior, terrain paint, audio devices and distribution launchers. The current Linux test uses a null audio driver. XBuf has been retired.

## Measurements and reproduction

These are development measurements on one Linux container with a four-CPU quota, JDK 25, stock JavaFX 25.0.5.1, software Prism, Xvfb and Mesa software OpenGL. They establish a repeatable workload. They cannot predict native GPU performance.

### Viewport

In the resize check a 980 × 800 window has a 429 × 678 viewport. Rendering that pane removes 62.9% of the pixels previously covered by the full window. At 60 complete four-byte frames per second, the implied payload falls from 179.4 to 66.6 MiB/s. Actual readback throughput depends on completed frames, and the graphics driver can move additional data.

[BenchScene](../src/test/java/com/ss/editor/BenchScene.java) adds roads and 256 towers to the test scene. The 1,026 geometries, including the original cube, use shared meshes and separate draws. A fixed seed keeps placement and materials reproducible. The test frames the district, discards two measurement intervals and records four roughly one-second intervals with JFR and the F8 overlay enabled. The table gives means, including the mean of the four individual p95 frame intervals.

| Scene grid and readback | jME frames/s | Completed readbacks/s | Mean interval p95 (ms) | Estimated MiB/s |
| --- | ---: | ---: | ---: | ---: |
| 1,000 lines per axis, PBO | 45.99 | 41.03 | 37.66 | 45.45 |
| 1,000 lines per axis, synchronous | 46.41 | 41.93 | 33.76 | 46.46 |
| Adaptive 121 lines, PBO | 59.04 | 50.38 | 25.63 | 55.82 |
| Adaptive 121 lines, synchronous | 55.62 | 48.71 | 31.56 | 53.96 |

The later runs include the statistics panel rewrite. One run per configuration cannot isolate each change or establish a reliable winner between transfer modes. Completed readbacks count frames published to the bridge. JavaFX may skip an intermediate frame. Measuring display presentation requires a separate trace. The 25.63 ms p95 is still above a 16.67 ms frame budget.

The whole-process JFR profile also covers startup and file operations. Environment-map prefiltering and cube-map lookups accounted for 5.29% and 4.41% of sampled Java method executions in the adaptive PBO run. The frame mailbox copy accounted for 1.43%. Software Prism texture allocation appeared among the top allocation sites. Java samples alone cannot establish driver wait time or GPU cost.

### Asset index

[AssetIndexBenchmark](../src/test/java/com/ss/editor/file/AssetIndexBenchmark.java) creates 100 directories with 1,000 empty files each. It times registration and indexing, the first search, then 100 queries after 20 warmups across five search patterns. Each query returns at most 50 results. Dataset creation, cleanup, asset parsing and UI latency are excluded.

| Design tried | Scan (ms) | First search (ms) | Warm p50 (ms) | Warm p95 (ms) |
| --- | ---: | ---: | ---: | ---: |
| Unordered index | 933.1 | Unmeasured | 5.54 | 22.02 |
| Sort on first request | 1,095.5 | 357.08 | 2.51 | 6.35 |
| Maintain order incrementally | 1,115.9 | 47.90 | 1.79 | 5.13 |

The incremental version spends more time indexing. It avoids a noticeable first-use sorting pause and keeps matching off the FX thread.

### Run locally

Use the [build prerequisites](../README.md#run-from-source). Each smoke run overwrites the same JFR path, so copy the first recording before starting the second. For a desktop GPU omit the software-rendering flags and record the driver, graphics card, display scaling and JavaFX pipeline alongside results.

```sh
./gradlew clean build installDist
./gradlew editorSmoke -PrequirePbo
./gradlew editorSmoke -PsyncReadback
./gradlew assetIndexBenchmark
export LIBGL_ALWAYS_SOFTWARE=1
xvfb-run -a ./gradlew editorSmoke -PsceneBenchmark -PprismOrder=sw -PrequirePbo -Pprofile
cp build/profiles/editorSmoke.jfr build/profiles/district-pbo.jfr
xvfb-run -a ./gradlew editorSmoke -PsceneBenchmark -PprismOrder=sw -PsyncReadback -Pprofile
jfr view hot-methods build/profiles/district-pbo.jfr
jfr view allocation-by-site build/profiles/district-pbo.jfr
```
