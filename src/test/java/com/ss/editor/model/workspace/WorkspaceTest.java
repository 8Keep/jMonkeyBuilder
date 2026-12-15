package com.ss.editor.model.workspace;

import com.ss.editor.ui.component.editor.state.EditorState;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class WorkspaceTest {
    record Scene(int slot) implements EditorState {}
    record Material(int index) implements EditorState {}

    @TempDir Path assets;

    @Test void folderMovePreservesClosedAndOpenSceneStateAndLeavesSiblingsAlone() {
        var workspace = new Workspace();
        workspace.setAssetFolder(assets);
        var before = assets.resolve("town");
        var after = assets.resolve("city");
        var level = before.resolve("harbour.j3s");
        var outside = assets.resolve("township/other.j3s");
        workspace.updateExpandedFolders(List.of(before, before.resolve("docks")));
        workspace.addOpenedFile(level, "scene");
        workspace.updateCurrentEditedFile(level);
        workspace.getEditorState(level, new Scene(1));
        workspace.getEditorState(before.resolve("closed.j3s"), new Scene(2));
        workspace.getEditorState(outside, new Scene(3));

        workspace.relocate(before, after);
        assertEquals("city/harbour.j3s", workspace.getCurrentEditedFile());
        assertEquals(Map.of("city/harbour.j3s", "scene"), workspace.getOpenedFiles());
        assertEquals(List.of(after, after.resolve("docks")), workspace.getExpandedAbsoluteFolders());
        assertEquals(1, workspace.getEditorState(after.resolve("harbour.j3s"), new Scene(0)).slot());
        assertEquals(2, workspace.getEditorState(after.resolve("closed.j3s"), new Scene(0)).slot());
        assertEquals(3, workspace.getEditorState(outside, new Scene(0)).slot());
        assertEquals(0, workspace.getEditorState(level, new Scene(0)).slot());
    }

    @Test void aReusedPathGetsTheCorrectEditorState() {
        var workspace = new Workspace();
        workspace.setAssetFolder(assets);
        var file = assets.resolve("asset");
        workspace.getEditorState(file, new Scene(2));
        assertEquals(5, workspace.getEditorState(file, new Material(5)).index());
    }
}
