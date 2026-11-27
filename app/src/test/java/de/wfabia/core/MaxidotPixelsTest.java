// SPDX-License-Identifier: GPL-3.0-or-later
package de.wfabia.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MaxidotPixelsTest {
    /** read dot by dot from a photo of the cluster showing ABCDEFGHIJ / KLMNOPQRST */
    private static final String[] PHOTOGRAPHED = {
        ".###..####...###..###...#####.#####..###..#...#..###...###......",
        "#...#.#...#.#...#.#..#..#.....#.....#...#.#...#...#.....#.......",
        "#...#.#...#.#.....#...#.#.....#.....#.....#...#...#.....#.......",
        "#####.####..#.....#...#.####..####..#.....#####...#.....#.......",
        "#...#.#...#.#.....#...#.#.....#.....#..##.#...#...#.....#.......",
        "#...#.#...#.#...#.#..#..#.....#.....#...#.#...#...#...#.#.......",
        "#...#.####...###..###...#####.#......####.#...#..###...#........",
        "................................................................",
        "................................................................",
        "................................................................",
        "#...#.#.....#...#.#...#..###..####...###..####...###..#####.....",
        "#..#..#.....##.##.#...#.#...#.#...#.#...#.#...#.#...#...#.......",
        "#.#...#.....#.#.#.##..#.#...#.#...#.#...#.#...#.#.......#.......",
        "##....#.....#.#.#.#.#.#.#...#.####..#...#.####...###....#.......",
        "#.#...#.....#...#.#..##.#...#.#.....#.#.#.#.#.......#...#.......",
        "#..#..#.....#...#.#...#.#...#.#.....#..#..#..#..#...#...#.......",
        "#...#.#####.#...#.#...#..###..#......##.#.#...#..###....#.......",
        "................................................................",
        "................................................................",
        "................................................................",
        "################################################################",
        "................................................................",
    };

    private static String[] draw(String top, String bottom) {
        boolean[][] dots = MaxidotPixels.frame(top, bottom);
        String[] out = new String[dots.length];
        for (int y = 0; y < dots.length; y++) {
            StringBuilder b = new StringBuilder();
            for (boolean dot : dots[y]) b.append(dot ? '#' : '.');
            out[y] = b.toString();
        }
        return out;
    }

    @Test
    public void matchesThePhotographedDisplay() {
        String[] drawn = draw("ABCDEFGHIJ", "KLMNOPQRST");
        assertEquals(MaxidotPixels.HEIGHT, drawn.length);
        for (int y = 0; y < drawn.length; y++) assertEquals("dot row " + y, PHOTOGRAPHED[y], drawn[y]);
    }

    @Test
    public void everyByteTheEncoderCanProduceHasAShape() {
        for (int c = 0x20; c <= 0x5E; c++) assertTrue("0x" + Integer.toHexString(c), MaxidotPixels.has(c));
        String extra = "ÄÖÜäöü’_✓°▶ℹ↑↓→←↕▲▼➔ß";
        for (byte b : MaxidotFont.encode(extra)) assertTrue("0x" + Integer.toHexString(b & 0xFF), MaxidotPixels.has(b & 0xFF));
    }
}
