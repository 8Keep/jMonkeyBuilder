# jMonkeyBuilder

A desktop asset editor for jMonkeyEngine. Open an asset folder to work with models, scenes, materials, shaders, textures and text. Based on the SpaceShift editor by JavaSaBr and the [Electrostat-Lab 1.0-RM-Version branch](https://github.com/Electrostat-Lab/jMonkeyBuilder/tree/61c71c44bba2e52a47f60d3f0a31c2901ee41321) maintained by pavl_g.

## Run from source

Use a JDK 25 installation and a graphical session with desktop OpenGL 3.2 or newer. Linux also needs GTK 3, libGL, libEGL and the EGL driver for your graphics stack. The Gradle 9.5 wrapper selects jME 3.10.0-stable and JavaFX 25.0.5.1.

```sh
git clone --recurse-submodules https://github.com/8Keep/jMonkeyBuilder.git
cd jMonkeyBuilder
./gradlew run
```

On Windows use `gradlew.bat run`. For an existing checkout run `git submodule update --init --recursive` after pulling. Use **File → Open Asset Folder** and select the directory that contains your asset paths. Double-click a file in the asset tree to open it. Work on a copy of older projects until you have tested their import and save behavior with jME 3.10.

Use `./gradlew installDist` for a host-specific distribution in `build/install/jMonkeyBuilder`. Run the launcher inside its `bin` directory with JDK 25. Keep the sibling JavaFX and library directories with it. The first build needs internet access to download Gradle, plugins and published dependencies.

## Work in the editor

Open **Navigate → Command palette** to search available commands. A space separates search terms. Use ↑ and ↓ to select, Enter to choose, and Esc to cancel. The table uses Ctrl for the platform shortcut key. On macOS that key is Command.

| Shortcut | Action |
| --- | --- |
| Ctrl+Shift+P | Find a command and see its shortcut |
| Ctrl+P | Find a project asset by file name, extension or folder |
| Ctrl+Shift+F | Find an object by name, parent or type in the active model or scene |
| F or Ctrl+F | Frame the selection |
| Ctrl+Home | Frame the entire scene |
| Ctrl+Shift+1 through 3 | Store one of three camera views for the current document |
| Ctrl+1 through 3 | Recall a saved camera view |
| Ctrl+S or Ctrl+Shift+S | Save the active document or all edited documents |
| Ctrl+W or Ctrl+Shift+W | Close the active tab or all tabs |
| Ctrl+Shift+T | Find and restore an asset from the editor trash |
| Q, W, E or R | Select, move, rotate or scale. Esc cancels a drag |
| H, Shift+H or Alt+H | Hide selection, isolate selection or show all temporarily hidden objects |
| End | Drop each selected object onto the visible surface below it |
| Ctrl+D or Delete | Duplicate or remove selected objects |
| Ctrl+M | Enter translation, rotation and scale together |
| Ctrl+G or Ctrl+Shift+G | Group siblings or ungroup a plain node |
| Ctrl+Alt+S or Ctrl+Alt+G | Toggle snapping or align object origins to the grid |
| Ctrl+Shift+E or Ctrl+I | Create a linked prefab or insert one in a scene |
| Ctrl+F5 | Reload linked models from disk |
| F6, F7 or Shift+F7 | Play or stop a scene, pause or resume, or step once while paused |
| F5 | Rescan the project and refresh the asset browser |
| F8 | Toggle the viewport performance monitor |

Use **+ Add** to place a shape at the camera target. Click to pick or drag a box to select several objects. Shift adds a box selection and Ctrl toggles its members. The Inspector shows a dash where values differ. Edit one axis and press Enter to apply it to the whole selection.

See [scene editing, Play and GPU preview](docs/scene-workflows.md) for examples and measurements. The [editor roadmap](docs/editor-roadmap.md) tracks how everyday workflows compare with Unity, Unreal and Godot.

### Protecting work

An asterisk marks an edited tab. Save All stops at the first cancellation or failure. If a file has changed on disk, check the other version before choosing Overwrite. Cancel keeps the local edit open. The editor checks each file separately. Keep versioned backups for work that spans multiple files, including terrain textures.

Use **Move to editor trash** in the asset tree to remove a file or folder. This moves only your selection. **File → Restore deleted asset** restores it to its original location if the parent still exists and the name is free. A project on another volume from your home directory cannot use this move. The editor leaves the original in place in that case.

Workspace files and trash live under `~/.jmonkeybuilder/workspaces/`, keyed by the project's absolute path. A relocated project starts with fresh preferences. Old in-project workspace files are ignored. Trash is retained until recovered or removed manually. Back up that directory before cleaning it.

See the [engineering reviews and measurements](docs/editor-reviews.md) for the design, limitations and verification steps.

## Check the editor

```sh
./gradlew build
./gradlew editorSmoke -PrequirePbo -PplaySmoke
./gradlew editorSmoke -PsyncReadback
```

The build runs unit tests. The separate smoke task opens a real window and uses a disposable user home, preferences directory and assets under `build/tmp/editorSmoke`. It checks material pixels, resize, picking, box selection, a snapped drag, cancellation, grouping, multi-object editing, viewport visibility, floor placement, prefab edits, queued edits, model and scene round trips, navigation, Save All, file conflicts, thumbnail reuse, shader highlighting and idle readbacks. It writes snapshots to `build/reports/editorSmoke.png` and `build/reports/scene.png`.

For software rendering on Ubuntu CI, install Mesa with its EGL driver, Xvfb and Xauth.

```sh
sudo apt-get install xvfb xauth libgtk-3-0t64 libgl1 libegl1 libegl-mesa0 libgl1-mesa-dri
LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a ./gradlew editorSmoke -PprismOrder=sw -PrequirePbo
```

## Profile rendering

The editor renders only the visible 3D pane. A text tab disables the main viewport. **View → Viewport delivery** limits readbacks to 30, 60 or 120 per second, or lets jME deliver without that cap. F8 reports jME frames per second, p95 frame interval, completed readbacks per second and estimated raw RGBA payload. Display presentation can run at a different rate.

The main viewport uses [jme-jfx](https://github.com/8Keep/jme-jfx) and an offscreen jME context. A single-sample framebuffer feeds a JavaFX ImageView through PixelBuffer. The bridge prefers asynchronous pixel buffer object (PBO) readback. It can fall back to synchronous readback. CPU-visible pixel storage and a possible Prism upload remain. The default editor uses public JavaFX APIs. The optional [shared GPU preview](docs/scene-workflows.md#shared-gpu-preview) patches Prism for a separate view.

```sh
./gradlew run -Pprofile
./gradlew editorSmoke -PsceneBenchmark -Pprofile -PrequirePbo
./gradlew editorSmoke -PsceneBenchmark -Pprofile -PsyncReadback
./gradlew assetIndexBenchmark
./gradlew editorSmoke -Pprofile -PjavafxSdk=/absolute/path/to/jfx/build/sdk/lib
jfr view hot-methods build/profiles/editorSmoke.jfr
```

The scene benchmark generates a district of 256 towers, prints four steady intervals and saves `build/reports/district.png`. It then times one 1,026-object selection and five repetitions with the hierarchy expanded. The separate index benchmark creates and removes 100,000 temporary files. Allow enough free space and filesystem entries for that test.

Flight Recorder writes `build/profiles/run.jfr` or `build/profiles/editorSmoke.jfr` on exit. Copy the recording before repeating the same task. A smoke recording includes startup and work on several different files. Use a consistent project, window size and recording interval when comparing interactive frame times.

| Gradle option | Effect |
| --- | --- |
| `-PjavafxSdk=/path/to/sdk/lib` | Use a built OpenJFX SDK for run or editorSmoke. Match the host and JDK. |
| `-PjavafxVersion=...` | Change the JavaFX version resolved from Maven Central. |
| `-PprismOrder=sw` or `-PprismOrder=es2` | Select the JavaFX pipeline. jME still needs OpenGL. |
| `-PforceGpu` | Force Prism acceleration for driver testing, including Mesa software GL. |
| `-PmappedPbo` | Let FX read the completed GL mapping directly. Experimental. |
| `-PsharedTexture` | Enable the Linux ES2 preview for run or editorSmoke. Open it with F9. |
| `-PplaySmoke` | Exercise Play and the child JVM in the regular window test. |
| `-PsyncReadback` | Use synchronous viewport copies as a comparison. |
| `-PrequirePbo` | Fail editorSmoke if the model or scene uses the fallback. |
| `-PnoAudio` | Start without an audio device. |
| `-PglDebug` | Enable jME graphics diagnostics. Logging affects frame timing. |

## Dependency layout and compatibility

* Maven Central supplies the engine, LWJGL, JavaFX, jBullet, Lemur, RichTextFX, Groovy, Batik and image codecs. The only tracked jar is Gradle's bootstrap wrapper. Its properties pin the distribution checksum.
* `integrations/jme-jfx` is a Git submodule and Gradle included build. To test bridge changes, build the editor with the submodule at the desired revision. Commit the submodule pointer to share that revision.
* [support](support/README.md) builds legacy editor extensions and the required utility classes from source. The editor no longer replaces engine classes on the classpath.
* XBuf import has been retired. The physics backend uses jME's jBullet module. Old native Bullet object IDs and per-axis linear-factor controls are unavailable. Test existing physics and legacy animation assets before migrating a project.
* Only open trusted projects. The editor can run Groovy scripts and load libraries from the additional classpath configured in Settings. It no longer adds every JAR in a project automatically. The legacy Google Analytics client has been removed.

See [LICENSE](LICENSE) and [third-party notices](libraries-licenses).
