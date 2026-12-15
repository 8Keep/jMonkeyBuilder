package com.ss.editor.config;

import com.jme3.math.Vector3f;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class EditorConfigTest {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "4,5", "4,broken,6", "4,5,NaN", "1,2,Infinity", "1,2,3,4"})
    void incompleteOrInvalidSettingsUseTheWholeDefault(String text) {
        assertEquals(new Vector3f(11, 11, 11), EditorConfig.parseWhitePoint(text));
    }

    @Test void validSettingsKeepAllThreeComponents() {
        assertEquals(new Vector3f(1, 2, 3.5f), EditorConfig.parseWhitePoint("1,2,3.5"));
    }

    @Test void callersCannotMutateTheSavedWhitePoint() {
        var config = new EditorConfig();
        var original = new Vector3f(1, 2, 3);
        config.setToneMapFilterWhitePoint(original);
        original.zero();
        config.getToneMapFilterWhitePoint().zero();
        assertEquals(new Vector3f(1, 2, 3), config.getToneMapFilterWhitePoint());
    }

    @Test void recentProjectsAreStableSnapshotsInMostRecentOrder() {
        var config = new EditorConfig();
        config.addOpenedAsset(Path.of("First"));
        var snapshot = config.getLastOpenedAssets();
        config.addOpenedAsset(Path.of("Second"));
        assertEquals(List.of("First"), snapshot);
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        config.addOpenedAsset(Path.of("First"));
        assertEquals(List.of("First", "Second"), config.getLastOpenedAssets());
    }
}
