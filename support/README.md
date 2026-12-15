# Editor support sources

This Gradle library builds the legacy types still used by the editor or serialized into existing jME assets. Keep the package names intact when moving code. Replacing a serialized class requires testing an existing asset.

The source snapshots below came from the source archives already distributed in [8Keep/jMonkeyBuilder at 4baf162](https://github.com/8Keep/jMonkeyBuilder/tree/4baf162/libs). They are ordinary Java and resource files in this project. Their old build scripts and binary archives do not participate in the build.

| Source archive in the previous tree | Scope |
| --- | --- |
| extensions/rlib-6.1.2-sources.jar | [RLib 6.1.2](https://github.com/JavaSaBr/RLib/tree/6.1.2) utilities needed by the editor and extensions |
| rlib-fx-4.1.2-sources.jar | FX utilities and numeric inputs |
| extensions/jme3-spaceshift-extension-1.0.1-sources.jar | [Scene extension](https://github.com/JavaSaBr/jme3-spaceshift-extension) with the original scene, control and property types |
| extensions/toneg0d/toneg0d.emitter-2.2.3-sources.jar | [Emitter 2.2.3](https://github.com/JavaSaBr/tonegodemitter/tree/2.2.3), shaders, messages and default texture |
| extensions/simsilica/sim-fx-1.0.4-sources.jar | Lighting, sky, shadow and material support. The unused settings example is omitted. |

Unused networking, compiler, monitoring and database sources were excluded. The lock implementations omit the obsolete internal JDK annotation sun.misc.Contended. Lemur comes from Maven Central.

RLib and the scene extension upstream use the Apache 2.0 license in the repository root. SimFX and jME source files retain their own notices. The original RLib-FX and emitter source archives lacked standalone license texts. Confirm the redistribution terms of these snapshots before publishing a binary release.
