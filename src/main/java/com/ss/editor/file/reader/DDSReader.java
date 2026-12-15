/**
 * DDSReader.java
 * <p>
 * Copyright (c) 2015 Kenji Sasaki
 * Released under the MIT license.
 * https://github.com/npedotnet/DDSReader/blob/master/LICENSE
 * <p>
 * English document
 * https://github.com/npedotnet/DDSReader/blob/master/README.md
 * <p>
 * Japanese document
 * http://3dtech.jp/wiki/index.php?DDSReader
 */

package com.ss.editor.file.reader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * The type Dds reader.
 */
public final class DDSReader {

    /**
     * The constant ARGB.
     */
    public static final Order ARGB = new Order(16, 8, 0, 24);
    /**
     * The constant ABGR.
     */
    public static final Order ABGR = new Order(0, 8, 16, 24);

    /**
     * Gets height.
     *
     * @param buffer the buffer
     * @return the height
     */
    public static int getHeight(byte[] buffer) {
        return (buffer[12] & 0xFF) | (buffer[13] & 0xFF) << 8 | (buffer[14] & 0xFF) << 16 | (buffer[15] & 0xFF) << 24;
    }

    /**
     * Gets width.
     *
     * @param buffer the buffer
     * @return the width
     */
    public static int getWidth(byte[] buffer) {
        return (buffer[16] & 0xFF) | (buffer[17] & 0xFF) << 8 | (buffer[18] & 0xFF) << 16 | (buffer[19] & 0xFF) << 24;
    }

    private static int getMipmap(byte[] buffer) {
        return (buffer[28] & 0xFF) | (buffer[29] & 0xFF) << 8 | (buffer[30] & 0xFF) << 16 | (buffer[31] & 0xFF) << 24;
    }

    private static int getPixelFormatFlags(byte[] buffer) {
        return (buffer[80] & 0xFF) | (buffer[81] & 0xFF) << 8 | (buffer[82] & 0xFF) << 16 | (buffer[83] & 0xFF) << 24;
    }

    private static int getFourCC(byte[] buffer) {
        return (buffer[84] & 0xFF) << 24 | (buffer[85] & 0xFF) << 16 | (buffer[86] & 0xFF) << 8 | (buffer[87] & 0xFF);
    }

    private static int getBitCount(byte[] buffer) {
        return (buffer[88] & 0xFF) | (buffer[89] & 0xFF) << 8 | (buffer[90] & 0xFF) << 16 | (buffer[91] & 0xFF) << 24;
    }

    private static int getRedMask(byte[] buffer) {
        return (buffer[92] & 0xFF) | (buffer[93] & 0xFF) << 8 | (buffer[94] & 0xFF) << 16 | (buffer[95] & 0xFF) << 24;
    }

    private static int getGreenMask(byte[] buffer) {
        return (buffer[96] & 0xFF) | (buffer[97] & 0xFF) << 8 | (buffer[98] & 0xFF) << 16 | (buffer[99] & 0xFF) << 24;
    }

    private static int getBlueMask(byte[] buffer) {
        return (buffer[100] & 0xFF) | (buffer[101] & 0xFF) << 8 | (buffer[102] & 0xFF) << 16 |
                (buffer[103] & 0xFF) << 24;
    }

    private static int getAlphaMask(byte[] buffer) {
        return (buffer[104] & 0xFF) | (buffer[105] & 0xFF) << 8 | (buffer[106] & 0xFF) << 16 |
                (buffer[107] & 0xFF) << 24;
    }

    /**
     * Read int [ ].
     *
     * @param buffer      the buffer
     * @param order       the order
     * @param mipmapLevel the mipmap level
     * @return the int [ ]
     */
    public static int[] read(byte[] buffer, Order order, int mipmapLevel) {

        if (buffer.length < 128 || mipmapLevel < 0) return null;
        var input = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN);
        if (input.getInt(0) != 0x20534444 || input.getInt(4) != 124 || input.getInt(76) != 32) return null;
        int width = getWidth(buffer);
        int height = getHeight(buffer);
        if (width <= 0 || height <= 0 || mipmapLevel >= Math.max(1, getMipmap(buffer))) return null;
        int type = getType(buffer);
        if (type == 0 || ((getPixelFormatFlags(buffer) & 4) != 0 && (type < DXT1 || type > DXT5))) return null;
        boolean compressed = type >= DXT1 && type <= DXT5;
        int offset = 128;
        for (int level = 0; ; level++) {
            long size = compressed
                    ? ((width + 3L) / 4) * ((height + 3L) / 4) * (type == DXT1 ? 8 : 16)
                    : (long) width * height * (type & 255);
            if (size <= 0 || size > buffer.length - offset) return null;
            if (level == mipmapLevel) break;
            if (width == 1 && height == 1) return null;
            offset += (int) size;
            width = Math.max(1, width / 2);
            height = Math.max(1, height / 2);
        }
        if ((long) width * height > 64L * 1024 * 1024) return null;
        return switch (type) {
            case DXT1, DXT2, DXT3, DXT4, DXT5 -> decodeBlocks(width, height, input.position(offset), type, order);
            case A1R5G5B5 -> readA1R5G5B5(width, height, offset, buffer, order);
            case X1R5G5B5 -> readX1R5G5B5(width, height, offset, buffer, order);
            case A4R4G4B4 -> readA4R4G4B4(width, height, offset, buffer, order);
            case X4R4G4B4 -> readX4R4G4B4(width, height, offset, buffer, order);
            case R5G6B5 -> readR5G6B5(width, height, offset, buffer, order);
            case R8G8B8 -> readR8G8B8(width, height, offset, buffer, order);
            case A8B8G8R8 -> readA8B8G8R8(width, height, offset, buffer, order);
            case X8B8G8R8 -> readX8B8G8R8(width, height, offset, buffer, order);
            case A8R8G8B8 -> readA8R8G8B8(width, height, offset, buffer, order);
            case X8R8G8B8 -> readX8R8G8B8(width, height, offset, buffer, order);
            default -> null;
        };
    }

    private static int getType(byte[] buffer) {

        int type = 0;

        int flags = getPixelFormatFlags(buffer);

        if ((flags & 0x04) != 0) {
            // DXT
            type = getFourCC(buffer);
        } else if ((flags & 0x40) != 0) {
            // RGB
            int bitCount = getBitCount(buffer);
            int redMask = getRedMask(buffer);
            int greenMask = getGreenMask(buffer);
            int blueMask = getBlueMask(buffer);
            int alphaMask = ((flags & 0x01) != 0) ? getAlphaMask(buffer) : 0; // 0x01 alpha
            if (bitCount == 16) {
                if (redMask == A1R5G5B5_MASKS[0] && greenMask == A1R5G5B5_MASKS[1] && blueMask == A1R5G5B5_MASKS[2] &&
                        alphaMask == A1R5G5B5_MASKS[3]) {
                    // A1R5G5B5
                    type = A1R5G5B5;
                } else if (redMask == X1R5G5B5_MASKS[0] && greenMask == X1R5G5B5_MASKS[1] &&
                        blueMask == X1R5G5B5_MASKS[2] && alphaMask == X1R5G5B5_MASKS[3]) {
                    // X1R5G5B5
                    type = X1R5G5B5;
                } else if (redMask == A4R4G4B4_MASKS[0] && greenMask == A4R4G4B4_MASKS[1] &&
                        blueMask == A4R4G4B4_MASKS[2] && alphaMask == A4R4G4B4_MASKS[3]) {
                    // A4R4G4B4
                    type = A4R4G4B4;
                } else if (redMask == X4R4G4B4_MASKS[0] && greenMask == X4R4G4B4_MASKS[1] &&
                        blueMask == X4R4G4B4_MASKS[2] && alphaMask == X4R4G4B4_MASKS[3]) {
                    // X4R4G4B4
                    type = X4R4G4B4;
                } else if (redMask == R5G6B5_MASKS[0] && greenMask == R5G6B5_MASKS[1] && blueMask == R5G6B5_MASKS[2] &&
                        alphaMask == R5G6B5_MASKS[3]) {
                    // R5G6B5
                    type = R5G6B5;
                } else {
                    // Unsupported 16bit RGB image
                }
            } else if (bitCount == 24) {
                if (redMask == R8G8B8_MASKS[0] && greenMask == R8G8B8_MASKS[1] && blueMask == R8G8B8_MASKS[2] &&
                        alphaMask == R8G8B8_MASKS[3]) {
                    // R8G8B8
                    type = R8G8B8;
                } else {
                    // Unsupported 24bit RGB image
                }
            } else if (bitCount == 32) {
                if (redMask == A8B8G8R8_MASKS[0] && greenMask == A8B8G8R8_MASKS[1] && blueMask == A8B8G8R8_MASKS[2] &&
                        alphaMask == A8B8G8R8_MASKS[3]) {
                    // A8B8G8R8
                    type = A8B8G8R8;
                } else if (redMask == X8B8G8R8_MASKS[0] && greenMask == X8B8G8R8_MASKS[1] &&
                        blueMask == X8B8G8R8_MASKS[2] && alphaMask == X8B8G8R8_MASKS[3]) {
                    // X8B8G8R8
                    type = X8B8G8R8;
                } else if (redMask == A8R8G8B8_MASKS[0] && greenMask == A8R8G8B8_MASKS[1] &&
                        blueMask == A8R8G8B8_MASKS[2] && alphaMask == A8R8G8B8_MASKS[3]) {
                    // A8R8G8B8
                    type = A8R8G8B8;
                } else if (redMask == X8R8G8B8_MASKS[0] && greenMask == X8R8G8B8_MASKS[1] &&
                        blueMask == X8R8G8B8_MASKS[2] && alphaMask == X8R8G8B8_MASKS[3]) {
                    // X8R8G8B8
                    type = X8R8G8B8;
                } else {
                    // Unsupported 32bit RGB image
                }
            }
        } else {
            // YUV or LUMINANCE image
        }

        return type;

    }

    /** Every block occupies a full 4x4 packet, even at a partial row or column. */
    private static int[] decodeBlocks(int width, int height, ByteBuffer input, int type, Order order) {
        int[] pixels = new int[width * height];
        for (int y = 0; y < height; y += 4) {
            for (int x = 0; x < width; x += 4) {
                long alpha = type == DXT1 ? 0 : input.getLong();
                int c0 = Short.toUnsignedInt(input.getShort());
                int c1 = Short.toUnsignedInt(input.getShort());
                int selectors = input.getInt();
                boolean fourColors = type != DXT1 || c0 > c1;
                for (int row = 0; row < 4 && y + row < height; row++) {
                    for (int col = 0; col < 4 && x + col < width; col++) {
                        int i = row * 4 + col;
                        int opacity = switch (type) {
                            case DXT1 -> 255;
                            case DXT2, DXT3 -> (int) (alpha >>> (i * 4) & 15) * 17;
                            default -> getDXT5Alpha((int) alpha & 255, (int) (alpha >>> 8) & 255,
                                    (int) (alpha >>> (16 + i * 3)) & 7);
                        };
                        int color = (selectors >>> (2 * i)) & 3;
                        pixels[(y + row) * width + x + col] = getDXTColor(c0, c1, opacity, color, order, fourColors);
                    }
                }
            }
        }
        return pixels;
    }

    private static int[] readA1R5G5B5(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int rgba = (buffer[index] & 0xFF) | (buffer[index + 1] & 0xFF) << 8;
            index += 2;
            int r = BIT5[(rgba & A1R5G5B5_MASKS[0]) >> 10];
            int g = BIT5[(rgba & A1R5G5B5_MASKS[1]) >> 5];
            int b = BIT5[(rgba & A1R5G5B5_MASKS[2])];
            int a = 255 * ((rgba & A1R5G5B5_MASKS[3]) >> 15);
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readX1R5G5B5(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int rgba = (buffer[index] & 0xFF) | (buffer[index + 1] & 0xFF) << 8;
            index += 2;
            int r = BIT5[(rgba & X1R5G5B5_MASKS[0]) >> 10];
            int g = BIT5[(rgba & X1R5G5B5_MASKS[1]) >> 5];
            int b = BIT5[(rgba & X1R5G5B5_MASKS[2])];
            int a = 255;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readA4R4G4B4(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int rgba = (buffer[index] & 0xFF) | (buffer[index + 1] & 0xFF) << 8;
            index += 2;
            int r = 17 * ((rgba & A4R4G4B4_MASKS[0]) >> 8);
            int g = 17 * ((rgba & A4R4G4B4_MASKS[1]) >> 4);
            int b = 17 * ((rgba & A4R4G4B4_MASKS[2]));
            int a = 17 * ((rgba & A4R4G4B4_MASKS[3]) >> 12);
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readX4R4G4B4(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int rgba = (buffer[index] & 0xFF) | (buffer[index + 1] & 0xFF) << 8;
            index += 2;
            int r = 17 * ((rgba & A4R4G4B4_MASKS[0]) >> 8);
            int g = 17 * ((rgba & A4R4G4B4_MASKS[1]) >> 4);
            int b = 17 * ((rgba & A4R4G4B4_MASKS[2]));
            int a = 255;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readR5G6B5(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int rgba = (buffer[index] & 0xFF) | (buffer[index + 1] & 0xFF) << 8;
            index += 2;
            int r = BIT5[((rgba & R5G6B5_MASKS[0]) >> 11)];
            int g = BIT6[((rgba & R5G6B5_MASKS[1]) >> 5)];
            int b = BIT5[((rgba & R5G6B5_MASKS[2]))];
            int a = 255;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readR8G8B8(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int b = buffer[index++] & 0xFF;
            int g = buffer[index++] & 0xFF;
            int r = buffer[index++] & 0xFF;
            int a = 255;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readA8B8G8R8(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int r = buffer[index++] & 0xFF;
            int g = buffer[index++] & 0xFF;
            int b = buffer[index++] & 0xFF;
            int a = buffer[index++] & 0xFF;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readX8B8G8R8(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int r = buffer[index++] & 0xFF;
            int g = buffer[index++] & 0xFF;
            int b = buffer[index++] & 0xFF;
            int a = 255;
            index++;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readA8R8G8B8(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int b = buffer[index++] & 0xFF;
            int g = buffer[index++] & 0xFF;
            int r = buffer[index++] & 0xFF;
            int a = buffer[index++] & 0xFF;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int[] readX8R8G8B8(int width, int height, int offset, byte[] buffer, Order order) {
        int index = offset;
        int[] pixels = new int[width * height];
        for (int i = 0; i < height * width; i++) {
            int b = buffer[index++] & 0xFF;
            int g = buffer[index++] & 0xFF;
            int r = buffer[index++] & 0xFF;
            int a = 255;
            index++;
            pixels[i] =
                    (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
        }
        return pixels;
    }

    private static int getDXTColor(int c0, int c1, int a, int t, Order order, boolean fourColors) {
        switch (t) {
            case 0:
                return getDXTColor1(c0, a, order);
            case 1:
                return getDXTColor1(c1, a, order);
            case 2:
                return fourColors ? getDXTColor2_1(c0, c1, a, order) : getDXTColor1_1(c0, c1, a, order);
            case 3:
                return fourColors ? getDXTColor2_1(c1, c0, a, order) : 0;
        }
        return 0;
    }

    private static int getDXTColor2_1(int c0, int c1, int a, Order order) {
        // 2*c0/3 + c1/3
        int r = (2 * BIT5[(c0 & 0xFC00) >> 11] + BIT5[(c1 & 0xFC00) >> 11]) / 3;
        int g = (2 * BIT6[(c0 & 0x07E0) >> 5] + BIT6[(c1 & 0x07E0) >> 5]) / 3;
        int b = (2 * BIT5[c0 & 0x001F] + BIT5[c1 & 0x001F]) / 3;
        return (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
    }

    private static int getDXTColor1_1(int c0, int c1, int a, Order order) {
        // (c0+c1) / 2
        int r = (BIT5[(c0 & 0xFC00) >> 11] + BIT5[(c1 & 0xFC00) >> 11]) / 2;
        int g = (BIT6[(c0 & 0x07E0) >> 5] + BIT6[(c1 & 0x07E0) >> 5]) / 2;
        int b = (BIT5[c0 & 0x001F] + BIT5[c1 & 0x001F]) / 2;
        return (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
    }

    private static int getDXTColor1(int c, int a, Order order) {
        int r = BIT5[(c & 0xFC00) >> 11];
        int g = BIT6[(c & 0x07E0) >> 5];
        int b = BIT5[(c & 0x001F)];
        return (a << order.alphaShift) | (r << order.redShift) | (g << order.greenShift) | (b << order.blueShift);
    }

    private static int getDXT5Alpha(int a0, int a1, int t) {
        if (a0 > a1) switch (t) {
            case 0:
                return a0;
            case 1:
                return a1;
            case 2:
                return (6 * a0 + a1) / 7;
            case 3:
                return (5 * a0 + 2 * a1) / 7;
            case 4:
                return (4 * a0 + 3 * a1) / 7;
            case 5:
                return (3 * a0 + 4 * a1) / 7;
            case 6:
                return (2 * a0 + 5 * a1) / 7;
            case 7:
                return (a0 + 6 * a1) / 7;
        }
        else switch (t) {
            case 0:
                return a0;
            case 1:
                return a1;
            case 2:
                return (4 * a0 + a1) / 5;
            case 3:
                return (3 * a0 + 2 * a1) / 5;
            case 4:
                return (2 * a0 + 3 * a1) / 5;
            case 5:
                return (a0 + 4 * a1) / 5;
            case 6:
                return 0;
            case 7:
                return 255;
        }
        return 0;
    }

    // Image Type
    private static final int DXT1 = (0x44585431);
    private static final int DXT2 = (0x44585432);
    private static final int DXT3 = (0x44585433);
    private static final int DXT4 = (0x44585434);
    private static final int DXT5 = (0x44585435);
    private static final int A1R5G5B5 = ((1 << 16) | 2);
    private static final int X1R5G5B5 = ((2 << 16) | 2);
    private static final int A4R4G4B4 = ((3 << 16) | 2);
    private static final int X4R4G4B4 = ((4 << 16) | 2);
    private static final int R5G6B5 = ((5 << 16) | 2);
    private static final int R8G8B8 = ((1 << 16) | 3);
    private static final int A8B8G8R8 = ((1 << 16) | 4);
    private static final int X8B8G8R8 = ((2 << 16) | 4);
    private static final int A8R8G8B8 = ((3 << 16) | 4);
    private static final int X8R8G8B8 = ((4 << 16) | 4);

    // RGBA Masks
    private static final int[] A1R5G5B5_MASKS = {0x7C00, 0x03E0, 0x001F, 0x8000};
    private static final int[] X1R5G5B5_MASKS = {0x7C00, 0x03E0, 0x001F, 0x0000};
    private static final int[] A4R4G4B4_MASKS = {0x0F00, 0x00F0, 0x000F, 0xF000};
    private static final int[] X4R4G4B4_MASKS = {0x0F00, 0x00F0, 0x000F, 0x0000};
    private static final int[] R5G6B5_MASKS = {0xF800, 0x07E0, 0x001F, 0x0000};
    private static final int[] R8G8B8_MASKS = {0xFF0000, 0x00FF00, 0x0000FF, 0x000000};
    private static final int[] A8B8G8R8_MASKS = {0x000000FF, 0x0000FF00, 0x00FF0000, 0xFF000000};
    private static final int[] X8B8G8R8_MASKS = {0x000000FF, 0x0000FF00, 0x00FF0000, 0x00000000};
    private static final int[] A8R8G8B8_MASKS = {0x00FF0000, 0x0000FF00, 0x000000FF, 0xFF000000};
    private static final int[] X8R8G8B8_MASKS = {0x00FF0000, 0x0000FF00, 0x000000FF, 0x00000000};

    // BIT4 = 17 * index;
    private static final int[] BIT5 = {0, 8, 16, 25, 33, 41, 49, 58, 66, 74, 82, 90, 99, 107, 115, 123, 132, 140, 148, 156, 165, 173, 181, 189, 197, 206, 214, 222, 230, 239, 247, 255};
    private static final int[] BIT6 = {0, 4, 8, 12, 16, 20, 24, 28, 32, 36, 40, 45, 49, 53, 57, 61, 65, 69, 73, 77, 81, 85, 89, 93, 97, 101, 105, 109, 113, 117, 121, 125, 130, 134, 138, 142, 146, 150, 154, 158, 162, 166, 170, 174, 178, 182, 186, 190, 194, 198, 202, 206, 210, 215, 219, 223, 227, 231, 235, 239, 243, 247, 251, 255};

    private DDSReader() {
    }

    private static final class Order {
        /**
         * Instantiates a new Order.
         *
         * @param redShift   the red shift
         * @param greenShift the green shift
         * @param blueShift  the blue shift
         * @param alphaShift the alpha shift
         */
        Order(int redShift, int greenShift, int blueShift, int alphaShift) {
            this.redShift = redShift;
            this.greenShift = greenShift;
            this.blueShift = blueShift;
            this.alphaShift = alphaShift;
        }

        /**
         * The Red shift.
         */
        public int redShift;
        /**
         * The Green shift.
         */
        public int greenShift;
        /**
         * The Blue shift.
         */
        public int blueShift;
        /**
         * The Alpha shift.
         */
        public int alphaShift;
    }

}