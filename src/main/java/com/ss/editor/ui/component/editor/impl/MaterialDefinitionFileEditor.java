package com.ss.editor.ui.component.editor.impl;

import com.ss.editor.FileExtensions;
import com.ss.editor.Messages;
import com.ss.editor.ui.component.editor.EditorDescription;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * The implementation of editor to edit material definition files.
 *
 * @author JavaSaBr
 */
public final class MaterialDefinitionFileEditor extends CodeAreaFileEditor {

    public static final EditorDescription DESCRIPTION = new EditorDescription(
            "materialdefinition", Messages.MATERIAL_DEFINITION_FILE_EDITOR_NAME, MaterialDefinitionFileEditor::new,
            FileExtensions.JME_MATERIAL_DEFINITION);

    private static final Set<String> KEYWORDS = Set.of(
            "MaterialDef", "MaterialParameters", "RenderState", "Technique", "WorldParameters", "Defines", "ForcedRenderState"
    );

    private static final Set<String> VALUE_TYPES = Set.of(
            "Texture2D", "Float", "Boolean", "Int", "Color", "Vector3", "TextureCubeMap", "Matrix4", "Vector4", "Vector2",
            "VertexShader", "TessellationEvaluationShader", "TessellationControlShader", "FragmentShader", "LightMode",
            "WorldViewProjectionMatrix", "Time", "NormalMatrix", "WorldViewMatrix",
            "ViewMatrix", "CameraPosition", "WorldMatrix", "FaceCull", "DepthTest", "DepthWrite", "PolyOffset",
            "ColorWrite", "Blend", "Resolution", "ViewProjectionMatrix",
            "IntArray", "FloatArray", "Vector2Array", "Vector3Array", "Vector4Array", "Matrix3",
            "Matrix3Array", "Matrix4Array", "TextureBuffer", "Texture3D", "TextureArray", "GeometryShader"
    );

    private static final Set<String> VALUES = Set.of(
            "true", "false", "Off", "On", "True", "False", "Disable", "SinglePass", "MultiPass",
            "SinglePassAndImageBased", "FixedPipeline", "StaticPass", "InPass", "PostPass", "World", "View",
            "Legacy", "GLSL100", "GLSL110", "GLSL120", "GLSL130", "GLSL140", "GLSL150", "GLSL400", "GLSL330",
            "GLSL410", "GLSL420", "GLSL430", "GLSL440", "GLSL450", "GLSL460"
    );

    private static final CodeHighlighter SYNTAX = new CodeHighlighter(KEYWORDS, VALUE_TYPES, VALUES);

    @Override
    protected CodeHighlighter highlighter() {
        return SYNTAX;
    }

    @NotNull
    @Override
    public EditorDescription getDescription() {
        return DESCRIPTION;
    }
}
