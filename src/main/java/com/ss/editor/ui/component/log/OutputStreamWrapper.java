package com.ss.editor.ui.component.log;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.util.function.Consumer;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Mirror stderr to the editor without splitting UTF-8 characters at write boundaries. */
public final class OutputStreamWrapper extends PrintStream {
    private final Consumer<String> consumer;
    private final CharsetDecoder decoder = UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE);
    private final ByteBuffer input = ByteBuffer.allocate(4096);
    private final CharBuffer text = CharBuffer.allocate(4096);
    private boolean closed;

    public OutputStreamWrapper(OutputStream out, Consumer<String> consumer) {
        super(out, true, UTF_8);
        this.consumer = consumer;
    }

    @Override
    public synchronized void write(int b) {
        super.write(b);
        if (closed) return;
        input.put((byte) b);
        decode(false);
    }

    @Override
    public synchronized void write(byte[] bytes, int offset, int length) {
        super.write(bytes, offset, length);
        if (closed) return;
        while (length > 0) {
            int size = Math.min(length, input.remaining());
            input.put(bytes, offset, size);
            decode(false);
            offset += size;
            length -= size;
        }
    }

    private void decode(boolean end) {
        input.flip();
        decoder.decode(input, text.clear(), end);
        input.compact();
        if (text.position() > 0) consumer.accept(text.flip().toString());
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        super.close();
        closed = true;
        decode(true);
    }
}
