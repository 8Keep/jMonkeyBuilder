package com.ss.editor.ui.component.editor.state.impl;

import com.ss.editor.control.transform.SnapSettings;
import com.ss.editor.model.CameraPose;
import com.ss.editor.ui.component.editor.impl.scene.AbstractSceneFileEditor;
import java.util.HashMap;
import java.util.Map;

/**
 * The base implementation of a state container for the {@link AbstractSceneFileEditor}.
 *
 * @author JavaSaBr
 */
public abstract class AbstractModelFileEditorState extends AbstractEditorState {

    /**
     * The constant serialVersionUID.
     */
    public static final long serialVersionUID = 3;
    private final Map<Integer, CameraPose> bookmarks = new HashMap<>();

    private SnapSettings snapping = SnapSettings.DEFAULT;
    private boolean localAxes;

    public SnapSettings snapping() { return snapping == null ? SnapSettings.DEFAULT : snapping; }
    public void setSnapping(SnapSettings settings) { snapping = settings; }
    public boolean localAxes() { return localAxes; }
    public void setLocalAxes(boolean localAxes) { this.localAxes = localAxes; }

    public synchronized void bookmark(int slot, CameraPose pose) {
        bookmarks.put(slot, pose);
    }

    public synchronized CameraPose bookmark(int slot) {
        return bookmarks.get(slot);
    }

    /**
     * The transformation type.
     */
    private volatile int transformationType;

    /**
     * Is enabled grid.
     */
    private volatile boolean enableGrid;

    /**
     * Is enabled selection.
     */
    private volatile boolean enableSelection;

    /**
     * Is enabled showing statistics.
     */
    private volatile boolean showStatistics;

    /**
     * Instantiates a new Abstract model file editor state.
     */
    public AbstractModelFileEditorState() {
        this.enableGrid = true;
        this.enableSelection = true;
    }

    /**
     * Sets enable grid.
     *
     * @param enableGrid true is the grid is enabled.
     */
    public void setEnableGrid(final boolean enableGrid) {
        this.enableGrid = enableGrid;
    }

    /**
     * Is enable grid boolean.
     *
     * @return true is the grid is enabled.
     */
    public boolean isEnableGrid() {
        return enableGrid;
    }

    /**
     * Sets enable selection.
     *
     * @param enableSelection true if the selection is enabled.
     */
    public void setEnableSelection(final boolean enableSelection) {
        this.enableSelection = enableSelection;
    }

    /**
     * Is enable selection boolean.
     *
     * @return true if the selection is enabled.
     */
    public boolean isEnableSelection() {
        return enableSelection;
    }

    /**
     * Gets transformation type.
     *
     * @return the transformation type.
     */
    public int getTransformationType() {
        return transformationType;
    }

    /**
     * Sets transformation type.
     *
     * @param transformationType the transformation type.
     */
    public void setTransformationType(final int transformationType) {
        this.transformationType = transformationType;
    }

    /**
     * Sets show statistics.
     *
     * @param showStatistics true if the statistics is need to show.
     */
    public void setShowStatistics(final boolean showStatistics) {
        this.showStatistics = showStatistics;
    }

    /**
     * Is show statistics boolean.
     *
     * @return true if the statistics is need to show.
     */
    public boolean isShowStatistics() {
        return showStatistics;
    }

    @Override
    public String toString() {
        return "AbstractModelFileEditorState{" +
                ", transformationType=" + transformationType +
                ", enableGrid=" + enableGrid +
                ", enableSelection=" + enableSelection +
                "} " + super.toString();
    }

}
