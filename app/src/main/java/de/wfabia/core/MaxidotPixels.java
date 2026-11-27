// SPDX-License-Identifier: GPL-3.0-or-later
package de.wfabia.core;

import java.util.HashMap;
import java.util.Map;

/**
 * The top of the MaxiDot as pixels, for the preview: the two text rows and the line the cluster draws under them. The
 * display is 64 dots wide; a cell is 5 x 7 dots with one dot between cells, the text rows start at dot rows 0 and 10 and
 * the line is dot row 20.
 *
 * The shapes of A-T and these positions were read dot by dot from a photo of the cluster. The other glyphs are drawn in
 * the same style after the descriptions in reference/maxidot_can/FONT.md and have not been compared with the display.
 */
public final class MaxidotPixels {
    private MaxidotPixels() {}

    public static final int WIDTH = 64, HEIGHT = 22;
    public static final int GLYPH_WIDTH = 5, GLYPH_HEIGHT = 7, ADVANCE = 6;
    public static final int TOP_Y = 0, BOTTOM_Y = 10, LINE_Y = 20;

    /** display byte -> seven dot rows, bit 4 = the leftmost of the five dots */
    private static final Map<Integer, int[]> GLYPHS = new HashMap<>();

    private static void glyph(int code, String rows) {
        String[] r = rows.split(" ");
        int[] bits = new int[GLYPH_HEIGHT];
        for (int y = 0; y < GLYPH_HEIGHT; y++) {
            for (int x = 0; x < GLYPH_WIDTH; x++) {
                if (r[y].charAt(x) == '#') bits[y] |= 1 << (GLYPH_WIDTH - 1 - x);
            }
        }
        GLYPHS.put(code, bits);
    }

    static {
        // read from the display
        glyph('A', ".###. #...# #...# ##### #...# #...# #...#");
        glyph('B', "####. #...# #...# ####. #...# #...# ####.");
        glyph('C', ".###. #...# #.... #.... #.... #...# .###.");
        glyph('D', "###.. #..#. #...# #...# #...# #..#. ###..");
        glyph('E', "##### #.... #.... ####. #.... #.... #####");
        glyph('F', "##### #.... #.... ####. #.... #.... #....");
        glyph('G', ".###. #...# #.... #.... #..## #...# .####");
        glyph('H', "#...# #...# #...# ##### #...# #...# #...#");
        glyph('I', ".###. ..#.. ..#.. ..#.. ..#.. ..#.. .###.");
        glyph('J', ".###. ..#.. ..#.. ..#.. ..#.. #.#.. .#...");
        glyph('K', "#...# #..#. #.#.. ##... #.#.. #..#. #...#");
        glyph('L', "#.... #.... #.... #.... #.... #.... #####");
        glyph('M', "#...# ##.## #.#.# #.#.# #...# #...# #...#");
        glyph('N', "#...# #...# ##..# #.#.# #..## #...# #...#");
        glyph('O', ".###. #...# #...# #...# #...# #...# .###.");
        glyph('P', "####. #...# #...# ####. #.... #.... #....");
        glyph('Q', ".###. #...# #...# #...# #.#.# #..#. .##.#");
        glyph('R', "####. #...# #...# ####. #.#.. #..#. #...#");
        glyph('S', ".###. #...# #.... .###. ....# #...# .###.");
        glyph('T', "##### ..#.. ..#.. ..#.. ..#.. ..#.. ..#..");

        // drawn in the same style, not compared with the display
        glyph('U', "#...# #...# #...# #...# #...# #...# .###.");
        glyph('V', "#...# #...# #...# #...# #...# .#.#. ..#..");
        glyph('W', "#...# #...# #...# #.#.# #.#.# #.#.# .#.#.");
        glyph('X', "#...# #...# .#.#. ..#.. .#.#. #...# #...#");
        glyph('Y', "#...# #...# #...# .#.#. ..#.. ..#.. ..#..");
        glyph('Z', "##### ....# ...#. ..#.. .#... #.... #####");
        glyph('0', ".###. #...# #..## #.#.# ##..# #...# .###.");
        glyph('1', "..#.. .##.. ..#.. ..#.. ..#.. ..#.. .###.");
        glyph('2', ".###. #...# ....# ...#. ..#.. .#... #####");
        glyph('3', "##### ...#. ..#.. ...#. ....# #...# .###.");
        glyph('4', "...#. ..##. .#.#. #..#. ##### ...#. ...#.");
        glyph('5', "##### #.... ####. ....# ....# #...# .###.");
        glyph('6', "..##. .#... #.... ####. #...# #...# .###.");
        glyph('7', "##### ....# ...#. ..#.. .#... .#... .#...");
        glyph('8', ".###. #...# #...# .###. #...# #...# .###.");
        glyph('9', ".###. #...# #...# .#### ....# ...#. .##..");
        glyph(' ', "..... ..... ..... ..... ..... ..... .....");
        glyph('!', "..#.. ..#.. ..#.. ..#.. ..#.. ..... ..#..");
        glyph('"', ".#.#. .#.#. .#.#. ..... ..... ..... .....");
        glyph('#', ".#.#. .#.#. ##### .#.#. ##### .#.#. .#.#.");
        glyph('$', "..#.. .#### #.#.. .###. ..#.# ####. ..#..");
        glyph('%', "##... ##..# ...#. ..#.. .#... #..## ...##");
        glyph('&', ".##.. #..#. #.#.. .#... #.#.# #..#. .##.#");
        glyph('\'', ".##.. ..#.. .#... ..... ..... ..... .....");
        glyph('(', "...#. ..#.. .#... .#... .#... ..#.. ...#.");
        glyph(')', ".#... ..#.. ...#. ...#. ...#. ..#.. .#...");
        glyph('*', "..... ..#.. #.#.# .###. #.#.# ..#.. .....");
        glyph('+', "..... ..#.. ..#.. ##### ..#.. ..#.. .....");
        glyph(',', "..... ..... ..... ..... .##.. ..#.. .#...");
        glyph('-', "..... ..... ..... ##### ..... ..... .....");
        glyph('.', "..... ..... ..... ..... ..... .##.. .##..");
        glyph('/', "..... ....# ...#. ..#.. .#... #.... .....");
        glyph(':', "..... .##.. .##.. ..... .##.. .##.. .....");
        glyph(';', "..... .##.. .##.. ..... .##.. ..#.. .#...");
        glyph('<', "...#. ..#.. .#... #.... .#... ..#.. ...#.");
        glyph('=', "..... ..... ##### ..... ##### ..... .....");
        glyph('>', ".#... ..#.. ...#. ....# ...#. ..#.. .#...");
        glyph('?', ".###. #...# ....# ...#. ..#.. ..... ..#..");
        glyph('@', ".###. #...# ....# .##.# #.#.# #.#.# .###.");
        glyph('[', ".###. .#... .#... .#... .#... .#... .###.");
        glyph('\\', "..... #.... .#... ..#.. ...#. ....# .....");
        glyph(']', ".###. ...#. ...#. ...#. ...#. ...#. .###.");
        glyph('^', "..#.. .#.#. #...# ..... ..... ..... .....");
        glyph(0x5F, "#...# ..... .###. #...# ##### #...# #...#");   // Ä
        glyph(0x60, "#...# ..... .###. #...# #...# #...# .###.");   // Ö
        glyph(0x61, "#...# ..... #...# #...# #...# #...# .###.");   // Ü
        glyph(0x62, "...#. ..#.. .#... ..... ..... ..... .....");   // ’
        glyph(0x66, "..... ..... ..... ..... ..... ..... #####");   // _
        glyph(0x67, "..... ..... ....# ...#. #.#.. .#... .....");   // check mark
        glyph(0x68, "..... ..... ..... ##### ..... ..... .....");   // long arrow, shaft
        glyph(0x69, "..... ..#.. ...#. ##### ...#. ..#.. .....");   // long arrow, head
        glyph(0x6B, ".##.. #..#. #..#. .##.. ..... ..... .....");   // °
        glyph(0x70, "#.... ##... ###.. ####. ###.. ##... #....");   // triangle to the right
        glyph(0x71, "..#.. ..... .##.. ..#.. ..#.. ..#.. .###.");   // info
        glyph(0x18, "..#.. .###. #.#.# ..#.. ..#.. ..#.. ..#..");   // up
        glyph(0x19, "..#.. ..#.. ..#.. ..#.. #.#.# .###. ..#..");   // down
        glyph(0x1A, "..... ..#.. ...#. ##### ...#. ..#.. .....");   // right
        glyph(0x1B, "..... ..#.. .#... ##### .#... ..#.. .....");   // left
        glyph(0x1D, "..#.. .###. #.#.# ..#.. #.#.# .###. ..#..");   // up and down
        glyph(0x1E, "..... ..#.. ..#.. .###. .###. ##### .....");   // triangle up
        glyph(0x1F, "..... ##### .###. .###. ..#.. ..#.. .....");   // triangle down
        // the same shapes under a second code
        int[][] same = {{0x63, '.'}, {0x64, ','}, {0x6D, '*'}, {0x6E, '>'}, {0x1C, ' '}, {0x65, ' '}, {0x6A, ' '}, {0x6C, ' '}};
        for (int[] s : same) GLYPHS.put(s[0], GLYPHS.get(s[1]));
    }

    static boolean has(int code) {
        return GLYPHS.containsKey(code);
    }

    /**
     * The dots [y][x] for two rows of text, encoded exactly as they are for the cluster (MaxidotFont): what does not fit
     * into the ten cells is cut off. A byte without a shape stays blank.
     */
    public static boolean[][] frame(String top, String bottom) {
        boolean[][] dots = new boolean[HEIGHT][WIDTH];
        row(dots, TOP_Y, top);
        row(dots, BOTTOM_Y, bottom);
        for (int x = 0; x < WIDTH; x++) dots[LINE_Y][x] = true;
        return dots;
    }

    private static void row(boolean[][] dots, int y0, String text) {
        byte[] cells = MaxidotFont.padLeft(MaxidotFont.encode(text), MaxidotRenderer.ROW);
        for (int i = 0; i < cells.length; i++) {
            int[] bits = GLYPHS.get(cells[i] & 0xFF);
            if (bits == null) continue;
            for (int y = 0; y < GLYPH_HEIGHT; y++) {
                for (int x = 0; x < GLYPH_WIDTH; x++) {
                    dots[y0 + y][i * ADVANCE + x] = (bits[y] & (1 << (GLYPH_WIDTH - 1 - x))) != 0;
                }
            }
        }
    }
}
