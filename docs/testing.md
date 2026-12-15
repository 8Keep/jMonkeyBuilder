# Testing jMonkeyBuilder

Use a recursive checkout and JDK 25. Tests use the same jME 3.10 and JavaFX versions as the application. The first build downloads dependencies from Maven Central. Keep one verification run active per checkout. A new window test run clears its previous logs and execution data.

## Choose a test

| Command | Purpose | Display |
| --- | --- | --- |
| `./gradlew test bridgeTest` | JUnit Jupiter tests for the editor, support behavior and pinned jme-jfx build | No |
| `./gradlew :test --tests '*MaterialRoundTripTest'` | Run a test class by name | No |
| `./gradlew :test --rerun --tests '*Asset*Test'` | Repeat the real filesystem tests even if nothing changed | No |
| `./gradlew jacocoTestReport` | Run the unit tests and report editor unit coverage | No |
| `./gradlew e2eTest` | Run the JUnit scenarios against a fresh Gradle installation of the editor | Yes |
| `./gradlew e2eTest --tests '*PackagedEditorTest.saveRestart*'` | Exercise native mouse and keyboard events across a restart | Yes |
| `./gradlew build allTests --continue` | Package, run unit, bridge and installed application tests, then check combined coverage | Yes |
| `./gradlew reviewEditor` | Run SpotBugs over compiled editor and support classes | No |
| `./gradlew verifyEditorAnalysis` | Check that analysis is complete and free of high-priority findings | No |

On Windows use `gradlew.bat`. The window tests take control of the mouse and send keyboard input to the focused window. Use a dedicated graphical session. The CI setup uses Xvfb and Mesa on Linux.

```sh
sudo apt-get install xvfb xauth libgtk-3-0t64 libgl1 libegl1 libegl-mesa0 libgl1-mesa-dri
export LIBGL_ALWAYS_SOFTWARE=1
xvfb-run -a ./gradlew clean build allTests jacocoTestReport --continue
xvfb-run -a ./gradlew editorSmoke -PprismOrder=sw -PsyncReadback
xvfb-run -a ./gradlew editorSmoke -PsharedTexture -PforceGpu -PmappedPbo -PrequirePbo
```

The two final commands run the main workflow from compiled sources with alternative graphics configurations. The ordinary installation does not patch JavaFX. See [viewport profiling](../README.md#profile-rendering) for JFR, local OpenJFX substitution and the district benchmark.

## What the suites verify

* **Unit and integration tests** exercise real jME objects, model and material loaders, byte-level texture fixtures, clip extraction, undo, terrain paint revisions, layer visibility, snapshots, resource indexing, workspace persistence and atomic writes. Filesystem tests use temporary directories. The watcher test holds event delivery with a latch while a folder is replaced and waits for a later event as a barrier.
* **Model export** injects an exception from a jME component, changes the output during import and reloads exported models and materials through a fresh asset manager. The converter stages each file independently. If model export fails, material files written earlier can remain in the project.
* **Seeded tests** compare 20,000 undo, redo, edit and save operations against document snapshots at four history limits. A further 400 hierarchy operations check ordered siblings, live references, repeated undo and redo and local and world transforms. Keep failing seeds when extending these tests.
* **Packaged workflows** start a new JVM using the libraries and JavaFX modules in `build/install/jMonkeyBuilder`. The only extra classes are the test drivers. The supervisor provides a disposable home, preferences and temporary directory. It checks process exit status, completion markers and screenshots. A forced Play exit is a failure even during a requested stop. The main scenario measures rendered pixels and exercises the viewport, selection, transforms, prefab editing, Play in a child JVM, menus, shader editing and conflicts.
* **Workspace restart** uses a real JavaFX Robot for a toolbar click and keyboard shortcuts. The second JVM must reopen the saved project, tab, scene, snap values and tool without a manual open request.
* **Document recovery** opens a file twice, waits for an external edit through the watcher, renames a dirty document, overwrites a conflict, recreates a deleted file, discards changes and reopens the saved text.

## Inspect a failure

1. Start with the failing test in `build/reports/tests/test/index.html` or `build/reports/tests/e2eTest/index.html`. The bridge writes its own report under `integrations/jme-jfx/build/reports/tests/test/`.
2. For a window failure, check `build/reports/editor/<scenario>/editor.log`. Each run records a screenshot on success and attempts `failure.png` if the window is available on failure. The timer reports the last step. A separate process deadline covers blocked UI threads. Save these files before rerunning.
3. Run the failing method on its own. Verify the fix with the full suite. Do not use a filtered run to establish a coverage baseline. For a graphics failure, record JDK, JavaFX, GPU, display scaling, Prism backend and transfer mode.
4. For possible code defects, open `build/reports/spotbugs/editor.html`. The report includes inherited support code. Inspect each warning and write a reproducer before treating it as a confirmed bug. Linux CI runs `verifyEditorAnalysis` on pushes and pull requests. Download the HTML and matching `editor.xml` in the `linux-editor-reports` artifact. Both include the remaining medium-priority findings.

## Coverage

The combined JaCoCo [configuration](../gradle/verification.gradle) counts production code in the editor and support module. It merges the unit JVM and installed editor sessions, including the Play subprocess. The independent bridge suite, optional patched preview and test drivers are outside this report. The HTML, XML and CSV outputs are in `build/reports/jacoco/editorCoverage/`.

The baseline requires 28% line and 23% branch coverage across both modules. The file, scene model, transform, workspace and undo packages each require 85% line and 65% branch coverage. The package rules apply to the named packages themselves. Increase thresholds as more features get reliable tests. A passing baseline guards against losing coverage. It cannot establish workflow completeness.

The current tests leave gaps in terrain brush gestures, physics simulation, particle effects, platform-specific dialogs, external conversion tools and hardware rendering. Validate those on representative projects and real GPUs. Performance measurements on shared runners are diagnostic and have no fixed frame-rate assertion.
