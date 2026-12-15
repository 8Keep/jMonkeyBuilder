# Editor roadmap

The goal is for someone who knows Unity, Unreal or Godot to sit down with a jME project, build a level, test it and ship it. Compare how much work a task takes, how easy it is to discover, and whether a mistake is recoverable. A native jME scene should still open in a game without JavaFX.

## Reference tasks

Use the [Unity scene view](https://docs.unity3d.com/6000.0/Documentation/Manual/SceneViewNavigation.html), [Unreal viewport controls](https://dev.epicgames.com/documentation/en-us/unreal-engine/viewport-controls-in-unreal-engine) and [Godot editor shortcuts](https://docs.godotengine.org/en/stable/tutorials/editor/default_key_mapping.html) as design references. Each editor has its own conventions. The first pass adopts Q/W/E/R tools, F to frame, End to drop, a searchable command palette and a hierarchy beside the inspector. The [walkthrough](scene-workflows.md) describes the working controls.

| User task | Available in the fork | Next acceptance test |
| --- | --- | --- |
| Lay out a level | Primitives, click and box selection, snapping, grouping, drag reparenting, drop to floor, hide and isolate | Place an asset under the pointer, align to a slope, change pivot, switch to orthographic view and undo the whole placement |
| Edit many objects | Shared and mixed local transforms, relative numeric operations, undo and redo | Edit a common material or light property across different types. Leave unrelated values intact and undo once |
| Reuse an assembly | Linked models, create, insert, select instances, edit source, refresh and unpack | Override a child's material on one instance. Rename that child in the source. Reload, inspect the override and revert it |
| Manage a large project | Project and scene search, file watching, trash, restore and external edit checks | Move a shared texture and show every affected material before writing. Interrupt the operation, recover and reopen both scenes |
| Customize a workspace | Tool tabs, splitters, per-document camera bookmarks and snap settings | Save two layouts, remap a conflicting shortcut, disconnect a monitor and recover the panels without resetting the project |
| Iterate on gameplay | Play a snapshot in a separate process, pause, step and stop | Run the project's own entry point, inspect runtime objects and copy one chosen change back as an undoable edit |
| Diagnose performance | Frame intervals, readback throughput, render counters, JFR and synthetic scenes | Select a slow frame and distinguish game logic, culling, GPU work, pixel transfer and JavaFX presentation |
| Author content | Material and shader editors, terrain tools and a scene graph | Preview a material on selected meshes, scrub animation clips, paint terrain and inspect collisions. Verify undo and reload for each asset |
| Deliver a game | Gradle packages the editor | Create a game from a project template, build a runnable distribution and launch it on a machine without the editor |

## Implementation order

1. **Keep references intact.** Give imported assets and editable objects stable identities. Index dependencies and reverse references, including material textures and linked models. Show uncertain references and block unsafe rewrites. Stage changes with recovery information before updating multiple files. Exercise collisions, interrupted moves, broken links and source reimport.
2. **Build on those identities.** Share typed property descriptions between the inspector and undo. Add multi-edit for compatible properties, component search, and explicit prefab override, apply and revert operations. Preserve orphaned overrides for review. Bake editor metadata out of game exports.
3. **Shorten the edit and test cycle.** Add placement previews, surface and vertex snapping, orthographic views, saved layouts and key bindings. Give import jobs progress, cancellation and diagnostics. Restore dirty work after a crash. Keep editing responsive during imports and indexing.
4. **Connect the game.** Add a project launch configuration and a versioned debug connection for selection, logs, runtime inspection, profiling and explicit transfer of changes. Choose project adapters for physics, scripting and packaging. A custom game can supply its own startup code and input conventions.
5. **Expand specialist tools.** Prioritize animation timelines, material graphs, terrain and foliage painting, navigation, collision and lighting by testing complete production scenes. Validate generated data in an independent jME application. GPU features such as lighting systems and streaming require a compatible renderer or project runtime.

The editor can own selection, undo, dependency tracking and authoring tools. Features that affect runtime behavior need a documented project contract and a standalone game test. Keep optional runtime dependencies out of projects that do not use them.

## How to assess each change

* Have a new user complete the reference task using visible controls, then repeat using shortcuts. Record time, wrong turns and any step that required outside help.
* Exercise a nested selection, cancellation, undo, redo, save, reopen and Play. Check object identity, references, transforms and the dirty marker. Test failed imports and read-only files.
* Measure first use separately from repeated operations. Use the same scene, camera, viewport size and graphics backend. Record input-to-visible-update latency, long pauses and memory as well as throughput. At 60 Hz a frame has 16.67 ms. Count presented frames separately from jME updates and completed readbacks.
* Run [the automated checks and benchmarks](../README.md#check-the-editor) before comparing on physical Windows, Linux and macOS machines. Verify high-DPI picking, keyboard layouts, focus changes and multiple monitors. Software rendering alone cannot establish interactive GPU performance.
