package com.ss.editor.file.reader;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class TexturePreviewTest {
    private static byte[] tga(int width, int height, int encoding, int bits, int origin, int... data) {
        var buffer = ByteBuffer.allocate(18 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(2, (byte) encoding).position(12);
        buffer.putShort((short) width).putShort((short) height).put((byte) bits).put((byte) origin);
        for (int b : data) buffer.put((byte) b);
        return buffer.array();
    }

    @ParameterizedTest @ValueSource(ints = {0, 16, 32, 48})
    void tgaRespectsBothOriginBitsAndImageId(int descriptor) {
        byte[] file = tga(2, 2, 2, 24, descriptor, 123, 45, 1,0,0, 2,0,0, 3,0,0, 4,0,0);
        file[0] = 2;
        var image = (BufferedImage) TGAReader.getImage(file);
        for (int i = 0; i < 4; i++) {
            int x = (i % 2) ^ ((descriptor & 16) == 0 ? 0 : 1);
            int y = (i / 2) ^ ((descriptor & 32) == 0 ? 1 : 0);
            assertEquals(0xff000001 + i, image.getRGB(x, y));
        }
    }

    @Test void rawAndRepeatedTgaPacketsKeepAlphaAcrossRows() {
        var image = (BufferedImage) TGAReader.getImage(tga(2, 2, 10, 32, 40,
                0x82, 8, 9, 10, 127, 0, 4, 3, 2, 1));
        assertArrayEquals(new int[]{0x7f0a0908, 0x7f0a0908, 0x7f0a0908, 0x01020304},
                image.getRGB(0, 0, 2, 2, null, 0, 2));
    }

    @Test void invalidOrTruncatedImagesHaveNoPreview() {
        assertAll(
                () -> assertNull(TGAReader.getImage(new byte[10])),
                () -> assertNull(TGAReader.getImage(tga(1, 1, 2, 24, 0, 1, 2))),
                () -> assertNull(TGAReader.getImage(tga(1, 1, 10, 24, 0, 0x81, 1, 2, 3))),
                () -> assertNull(TGAReader.getImage(tga(0, 0, 2, 32, 0))),
                () -> assertNull(DDSReader.read(new byte[0], DDSReader.ARGB, 0)),
                () -> assertNull(DDSReader.read(dds(4, 4, 1, 7), DDSReader.ARGB, 0)));
    }

    private static byte[] dds(int w, int h, int format, int length) {
        var b = ByteBuffer.allocate(128 + length).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0, 0x20534444).putInt(4, 124).putInt(12, h).putInt(16, w);
        b.putInt(76, 32).putInt(80, 4);
        b.position(84).put((byte) 'D').put((byte) 'X').put((byte) 'T').put((byte) ('0' + format));
        return b.array();
    }

    @ParameterizedTest @ValueSource(ints = {1, 3, 5})
    void ddsPartialRowsConsumeWholeBlocks(int format) {
        int bytes = format == 1 ? 8 : 16;
        byte[] file = dds(6, 2, format, 2 * bytes);
        for (int start = 128; start < file.length; start += bytes) {
            Arrays.fill(file, start, start + bytes - 8, (byte) 0xff);
            file[start + bytes - 7] = (byte) 0xf8;
        }
        var pixels = DDSReader.read(file, DDSReader.ARGB, 0);
        assertEquals(12, pixels.length);
        for (int argb : pixels) assertEquals(0xffff0000, argb);
        assertEquals(0xff0000ff, DDSReader.read(file, DDSReader.ABGR, 0)[5]);
    }

    @ParameterizedTest @ValueSource(ints = {1, 3, 5})
    void onlyDxt1HasAThreeColorMode(int format) {
        int bytes = format == 1 ? 8 : 16;
        byte[] file = dds(4, 4, format, bytes);
        Arrays.fill(file, 128, file.length - 8, (byte) 0xff);
        Arrays.fill(file, file.length - 6, file.length, (byte) 0xff);
        int pixel = DDSReader.read(file, DDSReader.ARGB, 0)[0];
        assertEquals(format == 1 ? 0 : 0xffaaaaaa, pixel);
    }

    @ParameterizedTest
    @CsvSource({
            "16, 0x7c00,   0x03e0, 0x001f,   0x8000",
            "16, 0x7c00,   0x03e0, 0x001f,   0",
            "16, 0x0f00,   0x00f0, 0x000f,   0xf000",
            "16, 0x0f00,   0x00f0, 0x000f,   0",
            "16, 0xf800,   0x07e0, 0x001f,   0",
            "24, 0xff0000, 0xff00, 0x0000ff, 0",
            "32, 0xff0000, 0xff00, 0x0000ff, 0xff000000",
            "32, 0xff0000, 0xff00, 0x0000ff, 0",
            "32, 0x0000ff, 0xff00, 0xff0000, 0xff000000",
            "32, 0x0000ff, 0xff00, 0xff0000, 0"
    })
    void ddsUsesPixelMasksForBothColorAndAlpha(int bits, int red, int green, int blue, long alpha) {
        var bytes = dds(4, 1, 1, bits / 2);
        var file = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        file.putInt(80, alpha == 0 ? 64 : 65).putInt(88, bits);
        file.putInt(92, red).putInt(96, green).putInt(100, blue).putInt(104, (int) alpha);
        file.position(128);
        for (int pixel : new int[]{red | (int) alpha, green | (int) alpha, blue | (int) alpha, red}) {
            for (int bit = 0; bit < bits; bit += 8) file.put((byte) (pixel >>> bit));
        }
        assertArrayEquals(new int[]{0xffff0000, 0xff00ff00, 0xff0000ff, alpha == 0 ? 0xffff0000 : 0x00ff0000},
                DDSReader.read(bytes, DDSReader.ARGB, 0));
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    void dxt5UsesTheCorrectAlphaTableAtBothEndsOfTheBlock(int selector) {
        int[] ascending = {10, 60, 20, 30, 40, 50, 0, 255};
        int[] descending = {80, 10, 70, 60, 50, 40, 30, 20};
        for (int[] table : new int[][]{ascending, descending}) {
            var file = dds(4, 4, 5, 16);
            file[128] = (byte) table[0];
            file[129] = (byte) table[1];
            file[130] = (byte) selector;
            file[135] = (byte) (selector << 5);
            int[] colors = DDSReader.read(file, DDSReader.ARGB, 0);
            assertEquals(table[selector], colors[0] >>> 24);
            assertEquals(table[selector], colors[15] >>> 24);
            assertEquals(table[0], colors[7] >>> 24);
        }
    }

    @Test void narrowMipmapChainKeepsOneBlockPerLevel() {
        byte[] file = dds(1, 8, 1, 40);
        file[28] = 4;
        file[128 + 32 + 1] = (byte) 0xf8;
        assertArrayEquals(new int[]{0xffff0000}, DDSReader.read(file, DDSReader.ARGB, 3));
    }
}
