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

## Check the editor

```sh
./gradlew build
./gradlew editorSmoke -PrequirePbo
./gradlew editorSmoke -PsyncReadback
```

The build runs unit tests. The separate smoke task opens a real window and uses a disposable user home, preferences directory and assets under `build/tmp/editorSmoke`. It checks material pixels in the composed scene, resizes the window, saves a material, opens and round-trips model and scene geometry, saves text and checks that a text tab stops viewport copies. It writes a snapshot to `build/reports/editorSmoke.png`.

For software rendering on Ubuntu CI, install Mesa with its EGL driver, Xvfb and Xauth.

```sh
sudo apt-get install xvfb xauth libgtk-3-0t64 libgl1 libegl1 libegl-mesa0 libgl1-mesa-dri
LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a ./gradlew editorSmoke -PprismOrder=sw -PrequirePbo
```

## Profile rendering

The main viewport uses [jme-jfx](https://github.com/8Keep/jme-jfx) and an offscreen jME context. A single-sample framebuffer feeds a JavaFX ImageView through PixelBuffer. The bridge prefers asynchronous pixel buffer object (PBO) readback. It can fall back to synchronous readback. CPU-visible pixel storage and a possible Prism upload remain. The current editor does not require private Prism APIs.

```sh
./gradlew run -Pprofile
./gradlew editorSmoke -Pprofile -PrequirePbo
./gradlew editorSmoke -Pprofile -PjavafxSdk=/absolute/path/to/jfx/build/sdk/lib
jfr view hot-methods build/profiles/editorSmoke.jfr
```

Flight Recorder writes `build/profiles/run.jfr` or `build/profiles/editorSmoke.jfr` on exit. Copy the recording before repeating the same task. A smoke recording includes startup and work on several different files. Use a consistent project, window size and recording interval when comparing interactive frame times.

| Gradle option | Effect |
| --- | --- |
| `-PjavafxSdk=/path/to/sdk/lib` | Use a built OpenJFX SDK for run or editorSmoke. Match the host and JDK. |
| `-PjavafxVersion=...` | Change the JavaFX version resolved from Maven Central. |
| `-PprismOrder=sw` or `-PprismOrder=es2` | Select the JavaFX pipeline. jME still needs OpenGL. |
| `-PforceGpu` | Force Prism acceleration for driver testing, including Mesa software GL. |
| `-PsyncReadback` | Use synchronous viewport copies as a comparison. |
| `-PrequirePbo` | Fail editorSmoke if the model or scene uses the fallback. |
| `-PnoAudio` | Start without an audio device. |
| `-PglDebug` | Enable jME graphics diagnostics. Logging affects frame timing. |

## Dependency layout and compatibility

* Maven Central supplies the engine, LWJGL, JavaFX, jBullet, Lemur, RichTextFX, Groovy, Batik and image codecs. The only tracked jar is Gradle's bootstrap wrapper. Its properties pin the distribution checksum.
* `integrations/jme-jfx` is a Git submodule and Gradle included build. To test bridge changes, build the editor with the submodule at the desired revision. Commit the submodule pointer to share that revision.
* [support](support/README.md) builds legacy editor extensions and the required utility classes from source. The editor no longer replaces engine classes on the classpath.
* XBuf import has been retired. The physics backend uses jME's jBullet module. Old native Bullet object IDs and per-axis linear-factor controls are unavailable. Test existing physics and legacy animation assets before migrating a project.
* Only open trusted projects. Editors can load project classes and run Groovy scripts. The legacy Google Analytics client has been removed.

See [LICENSE](LICENSE) and [third-party notices](libraries-licenses).
