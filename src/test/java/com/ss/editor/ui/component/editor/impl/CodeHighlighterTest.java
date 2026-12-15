package com.ss.editor.ui.component.editor.impl;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodeHighlighterTest {
    private final CodeHighlighter syntax = new CodeHighlighter(Set.of("if"), Set.of("float"), Set.of("On"));

    @Test void skipsTokensInsideCommentsAndStringsAndDoesNotSplitIdentifiers() {
        var text = "if ifdef float On \"\\\"//if\" /* if */\n//float";
        var spans = syntax.highlight(text);
        assertEquals(text.length(), spans.length());
        assertEquals(List.of("keyword", "plain-code", "value-type", "plain-code", "value-value", "plain-code",
                "string", "plain-code", "comment", "plain-code", "comment"),
                spans.stream().map(span -> span.getStyle().iterator().next()).toList());
    }

    @Test void acceptsEmptyDocumentsAndLargeUnfinishedComments() {
        assertEquals(0, syntax.highlight("").length());
        var text = "/*" + "if /*\n".repeat(100_000);
        var spans = syntax.highlight(text);
        assertEquals(1, spans.getSpanCount());
        assertEquals(text.length(), spans.getStyleSpan(0).getLength());
        assertTrue(spans.getStyleSpan(0).getStyle().contains("comment"));
    }
}
