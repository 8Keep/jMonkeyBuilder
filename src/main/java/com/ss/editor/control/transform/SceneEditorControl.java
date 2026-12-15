package com.ss.editor.control.transform;

/** Identifiers shared by scene nodes and saved tool settings. */
public final class SceneEditorControl {
    public static final String LOADED_MODEL_KEY = SceneEditorControl.class.getName() + ".loadedModel";
    public static final String SKY_NODE_KEY = SceneEditorControl.class.getName() + ".isSkyNode";

    private SceneEditorControl() {}

    public enum TransformType {
        MOVE_TOOL, ROTATE_TOOL, SCALE_TOOL, NONE;

        public static TransformType valueOf(int index) {
            return index >= 0 && index < values().length ? values()[index] : MOVE_TOOL;
        }
    }
}
