package com.ss.editor.file.reader;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.jetbrains.annotations.Nullable;

/** Decode uncompressed or RLE true-color TGA previews in top-left image coordinates. */
public final class TGAReader {
    private TGAReader() {}

    @Nullable
    public static BufferedImage getImage(byte[] buffer) {
        if (buffer.length < 18 || buffer[1] != 0) return null;
        var input = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN);
        int width = Short.toUnsignedInt(input.getShort(12));
        int height = Short.toUnsignedInt(input.getShort(14));
        int bits = buffer[16] & 255;
        int descriptor = buffer[17] & 255;
        boolean compressed = buffer[2] == 10;
        if ((!compressed && buffer[2] != 2) || (bits != 24 && bits != 32) || (descriptor & 0xc0) != 0) return null;
        if (width == 0 || height == 0 || (long) width * height > 64L * 1024 * 1024) return null;

        int start = 18 + Byte.toUnsignedInt(buffer[0]);
        int total = width * height;
        int bytes = bits / 8;
        int minimum = compressed ? ((total + 127) / 128) * (bytes + 1) : total * bytes;
        if (buffer.length - start < minimum) return null;
        input.position(start);
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        boolean right = (descriptor & 16) != 0;
        boolean top = (descriptor & 32) != 0;
        int column = 0;
        int row = top ? 0 : height - 1;
        for (int remaining = total; remaining > 0;) {
            if (!input.hasRemaining()) return null;
            int packet = compressed ? Byte.toUnsignedInt(input.get()) : 0;
            int count = compressed ? (packet & 127) + 1 : remaining;
            boolean repeat = packet >= 128;
            if (count > remaining || input.remaining() < (repeat ? 1 : count) * bytes) return null;
            int pixel = 0;
            for (int i = 0; i < count; i++) {
                if (!repeat || i == 0) {
                    int blue = Byte.toUnsignedInt(input.get());
                    int green = Byte.toUnsignedInt(input.get());
                    int red = Byte.toUnsignedInt(input.get());
                    int alpha = bits == 32 ? Byte.toUnsignedInt(input.get()) : 255;
                    pixel = alpha << 24 | red << 16 | green << 8 | blue;
                }
                pixels[row * width + (right ? width - 1 - column : column)] = pixel;
                if (++column == width) {
                    column = 0;
                    row += top ? 1 : -1;
                }
            }
            remaining -= count;
        }
        return image;
    }
}
