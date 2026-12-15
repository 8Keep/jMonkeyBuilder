package com.ss.rlib.io.impl;

import com.ss.rlib.io.ReusableStream;
import java.io.ByteArrayInputStream;
import java.util.Objects;

/** A reusable, zero-copy view of a byte slice. Reset returns to the slice's first byte. */
public final class ReuseBytesInputStream extends ByteArrayInputStream implements ReusableStream {
    public ReuseBytesInputStream() {
        this(new byte[0]);
    }

    public ReuseBytesInputStream(byte[] buffer) {
        super(buffer);
    }

    public ReuseBytesInputStream(byte[] buffer, int offset, int length) {
        super(buffer, Objects.checkFromIndexSize(offset, length, buffer.length), length);
    }

    @Override
    public synchronized void initFor(byte[] buffer, int offset, int length) {
        Objects.checkFromIndexSize(offset, length, buffer.length);
        buf = buffer;
        pos = mark = offset;
        count = offset + length;
    }
}
