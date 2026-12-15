package com.ss.editor.ui.component.editor.state.impl;

import com.ss.editor.ui.component.editor.impl.scene.SceneFileEditor;

/**
 * The implementation of a state container for the {@link SceneFileEditor}.
 *
 * @author JavaSaBr
 */
public class SceneFileEditorState extends AbstractModelFileEditorState {

    /**
     * The constant serialVersionUID.
     */
    public static final long serialVersionUID = 2;

    /**
     * Is showed light.
     */
    private volatile boolean showedLight;

    /**
     * Is showed audio.
     */
    private volatile boolean showedAudio;

    /**
     * Instantiates a new Scene file editor state.
     */
    public SceneFileEditorState() {
        this.showedAudio = true;
        this.showedLight = true;
    }

    /**
     * Sets showed light.
     *
     * @param showedLight true if the light is showed.
     */
    public void setShowedLight(final boolean showedLight) {
        this.showedLight = showedLight;
    }

    /**
     * Is showed light boolean.
     *
     * @return true if the light is showed.
     */
    public boolean isShowedLight() {
        return showedLight;
    }

    /**
     * Sets showed audio.
     *
     * @param showedAudio true if the audio is showed.
     */
    public void setShowedAudio(final boolean showedAudio) {
        this.showedAudio = showedAudio;
    }

    /**
     * Is showed audio boolean.
     *
     * @return true if the audio is showed.
     */
    public boolean isShowedAudio() {
        return showedAudio;
    }

    @Override
    public String toString() {
        return "SceneFileEditorState{" + "showedLight=" + showedLight + ", showedAudio=" + showedAudio + '}';
    }
}
