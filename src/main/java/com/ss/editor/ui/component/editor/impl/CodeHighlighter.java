package com.ss.editor.ui.component.editor.impl;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;

/** Single-pass lexer shared by GLSL and j3md. Incomplete tokens are normal while typing. */
record CodeHighlighter(Set<String> keywords, Set<String> types, Set<String> values) {
    private static final List<String> PLAIN = List.of("plain-code");

    StyleSpans<Collection<String>> highlight(String source) {
        var spans = new StyleSpansBuilder<Collection<String>>();
        int plainStart = 0;
        int end = 0;
        while (end < source.length()) {
            int start = end;
            char c = source.charAt(end++);
            String style;
            if (Character.isJavaIdentifierPart(c)) {
                while (end < source.length() && Character.isJavaIdentifierPart(source.charAt(end))) end++;
                String word = source.substring(start, end);
                if (keywords.contains(word)) style = "keyword";
                else if (types.contains(word)) style = "value-type";
                else if (values.contains(word)) style = "value-value";
                else continue;
            } else if (source.startsWith("//", start)) {
                int newline = source.indexOf('\n', end);
                end = newline < 0 ? source.length() : newline;
                style = "comment";
            } else if (source.startsWith("/*", start)) {
                int close = source.indexOf("*/", start + 2);
                end = close < 0 ? source.length() : close + 2;
                style = "comment";
            } else if (c == '"') {
                while (end < source.length()) {
                    char next = source.charAt(end++);
                    if (next == '"' || next == '\n') break;
                    if (next == '\\' && end < source.length()) end++;
                }
                style = "string";
            } else {
                style = switch (c) {
                    case '(', ')' -> "paren";
                    case '{', '}' -> "brace";
                    case '[', ']' -> "bracket";
                    case ';' -> "semicolon";
                    default -> null;
                };
                if (style == null) continue;
            }
            if (plainStart < start) spans.add(PLAIN, start - plainStart);
            spans.add(List.of(style), end - start);
            plainStart = end;
        }
        if (plainStart < end || end == 0) spans.add(PLAIN, end - plainStart);
        return spans.create();
    }
}
