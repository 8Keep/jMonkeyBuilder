package com.ss.editor.util;

import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.ss.rlib.geom.DirectionType;
import com.ss.rlib.geom.Quaternion4f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class GeometryTest {
    @ParameterizedTest @CsvSource({"UP,DOWN", "LEFT,RIGHT", "FRONT,BEHIND"})
    void opposedBasisDirectionsAreNegatives(DirectionType first, DirectionType second) {
        var orientation = Quaternion4f.newInstance(.4f, .5f, .7f);
        var a = orientation.getVector(first, null);
        var b = orientation.getVector(second, null);
        assertEquals(-a.getX(), b.getX(), .0001);
        assertEquals(-a.getY(), b.getY(), .0001);
        assertEquals(-a.getZ(), b.getZ(), .0001);
    }

    @Test void singleMeshModelsCanBeSearchedLikeGroups() {
        var geometry = new Geometry("Roof", new Box(1, 1, 1));
        assertSame(geometry, NodeUtils.findGeometry(geometry));
        assertSame(geometry, NodeUtils.findGeometry(geometry, "Roof"));
        assertNull(NodeUtils.findGeometry(geometry, "Wall"));
        assertSame(geometry, NodeUtils.findSpatial(geometry, "Roof"));
    }

    @Test void indicesAndParentsRoundTripAcrossNestedGroups() {
        var root = new Node("root");
        var branch = new Node("branch");
        root.attachChild(branch);
        var roof = new Geometry("Roof", new Box(1, 1, 1));
        branch.attachChild(roof);
        var floor = new Geometry("Floor", new Box(5, 1, 5));
        root.attachChild(floor);
        for (var object : new Object[]{root, branch, roof, roof.getMesh(), floor, floor.getMesh()}) {
            assertSame(object, GeomUtils.getObjectByIndex(root, GeomUtils.getIndex(root, object)));
        }
        assertSame(roof, NodeUtils.findGeometry(root));
        assertSame(floor, NodeUtils.findGeometry(root, "Floor"));
        assertSame(branch, NodeUtils.findParent(roof, 1));
        assertSame(root, NodeUtils.findParent(roof, s -> "root".equals(s.getName())));
        assertNull(NodeUtils.findSpatial(root, s -> false));
        assertFalse(GeomUtils.canAttach(branch, root));
        assertTrue(GeomUtils.canAttach(branch, floor));
    }
}
