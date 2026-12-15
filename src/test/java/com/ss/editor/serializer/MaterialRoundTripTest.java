package com.ss.editor.serializer;

import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.asset.plugins.FileLocator;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector2f;
import com.jme3.texture.Texture;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class MaterialRoundTripTest {
    @TempDir Path project;

    private DesktopAssetManager assets() {
        var manager = new DesktopAssetManager(true);
        manager.registerLocator(project.toString(), FileLocator.class);
        return manager;
    }

    private Material roundTrip(Material material) throws IOException {
        Files.writeString(project.resolve("saved.j3m"), MaterialSerializer.serializeToString(material));
        return assets().loadMaterial("saved.j3m");
    }

    @Test void preservesNameParametersAndRenderState() throws IOException {
        var mat = new Material(assets(), "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setName("Glass blue");
        mat.setColor("Color", ColorRGBA.Cyan.clone());
        mat.setBoolean("VertexColor", true);
        var state = mat.getAdditionalRenderState();
        state.setWireframe(true);
        state.setBlendMode(RenderState.BlendMode.Alpha);
        state.setDepthWrite(false);
        state.setFaceCullMode(RenderState.FaceCullMode.Off);
        state.setPolyOffset(-2, 3);
        var loaded = roundTrip(mat);
        var result = loaded.getAdditionalRenderState();
        assertAll(() -> assertEquals(mat.getName(), loaded.getName()),
                () -> assertEquals(ColorRGBA.Cyan, loaded.getParamValue("Color")),
                () -> assertEquals(Boolean.TRUE, loaded.getParamValue("VertexColor")),
                () -> assertEquals(state.getBlendMode(), result.getBlendMode()),
                () -> assertEquals(state.getFaceCullMode(), result.getFaceCullMode()),
                () -> assertTrue(result.isWireframe()),
                () -> assertFalse(result.isDepthWrite()),
                () -> assertEquals(-2f, result.getPolyOffsetFactor()),
                () -> assertEquals(3f, result.getPolyOffsetUnits()));
    }

    @Test void loadsTextureWithSpacesAndIndependentWrapAxes() throws IOException {
        ImageIO.write(new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png", project.resolve("sea foam.png").toFile());
        var manager = assets();
        var mat = new Material(manager, "Common/MatDefs/Misc/Unshaded.j3md");
        var texture = manager.loadTexture(new TextureKey("sea foam.png", true));
        texture.setWrap(Texture.WrapAxis.S, Texture.WrapMode.Repeat);
        texture.setMagFilter(Texture.MagFilter.Nearest);
        mat.setTexture("ColorMap", texture);
        Texture loaded = roundTrip(mat).getParamValue("ColorMap");
        assertEquals(texture.getKey().getName(), loaded.getKey().getName());
        assertTrue(((TextureKey) loaded.getKey()).isFlipY());
        assertEquals(Texture.WrapMode.Repeat, loaded.getWrap(Texture.WrapAxis.S));
        assertEquals(Texture.WrapMode.EdgeClamp, loaded.getWrap(Texture.WrapAxis.T));
        assertEquals(Texture.MagFilter.Nearest, loaded.getMagFilter());
    }

    @Test void customMaterialSupportsVector2() throws IOException {
        Files.writeString(project.resolve("Test.j3md"), """
                MaterialDef Test {
                    MaterialParameters {
                        Vector2 Offset
                    }
                }
                """);
        Material mat = new Material(assets(), "Test.j3md");
        var offset = new Vector2f(-8.5f, 0.5f);
        mat.setVector2("Offset", offset);
        assertEquals(offset, roundTrip(mat).getParamValue("Offset"));
    }
}
