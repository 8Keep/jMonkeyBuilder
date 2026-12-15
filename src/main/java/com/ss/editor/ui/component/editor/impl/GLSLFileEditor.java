package com.ss.editor.ui.component.editor.impl;

import com.ss.editor.FileExtensions;
import com.ss.editor.Messages;
import com.ss.editor.ui.component.editor.EditorDescription;
import java.util.Set;
import org.jetbrains.annotations.NotNull;

/**
 * The implementation of editor to edit GLSL files.
 *
 * @author JavaSaBr
 */
public final class GLSLFileEditor extends CodeAreaFileEditor {

    public static final EditorDescription DESCRIPTION = new EditorDescription(
            "glsl", Messages.GLSL_FILE_EDITOR_NAME, GLSLFileEditor::new,
            FileExtensions.GLSL_FRAGMENT, FileExtensions.GLSL_VERTEX, FileExtensions.GLSL_TESSELLATION_CONTROL,
            FileExtensions.GLSL_TESSELLATION_EVALUATION, FileExtensions.GLSL_GEOM, FileExtensions.GLSL_LIB);

    private static final Set<String> KEYWORDS = Set.of(
            "define", "undef", "if", "ifdef", "ifndef",
            "else", "elif", "endif", "error", "pragma",
            "extension", "version", "line", "attribute", "const",
            "uniform", "varying", "layout", "centroid", "flat",
            "smooth", "noperspective", "patch", "sample", "break",
            "continue", "do", "for", "while", "switch",
            "case", "default", "subroutine", "in", "out", "inout",
            "void", "true", "false", "invariant", "discard", "return", "struct"
    );

    private static final Set<String> VALUE_TYPES = Set.of(
            "float", "double", "int", "bool", "mat2", "mat3", "mat4", "uint", "uvec2", "uvec3", "uvec4",
            "sampler1D", "sampler2D", "sampler3D", "samplerCube", "vec2", "vec3", "vec4"
    );

    private static final CodeHighlighter SYNTAX = new CodeHighlighter(KEYWORDS, VALUE_TYPES, Set.of());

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
