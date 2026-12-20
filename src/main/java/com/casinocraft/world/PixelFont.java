package com.casinocraft.world;

/** A tiny block font for casino signs: 5 rows tall, most letters 3 wide. */
public final class PixelFont {
    private PixelFont() {}

    public static String[] glyph(char c) {
        return switch (Character.toUpperCase(c)) {
            case 'A' -> new String[]{"###", "#.#", "###", "#.#", "#.#"};
            case 'B' -> new String[]{"##.", "#.#", "##.", "#.#", "##."};
            case 'C' -> new String[]{"###", "#..", "#..", "#..", "###"};
            case 'D' -> new String[]{"##.", "#.#", "#.#", "#.#", "##."};
            case 'E' -> new String[]{"###", "#..", "##.", "#..", "###"};
            case 'F' -> new String[]{"###", "#..", "##.", "#..", "#.."};
            case 'G' -> new String[]{"###", "#..", "#.#", "#.#", "###"};
            case 'H' -> new String[]{"#.#", "#.#", "###", "#.#", "#.#"};
            case 'I' -> new String[]{"###", ".#.", ".#.", ".#.", "###"};
            case 'J' -> new String[]{"..#", "..#", "..#", "#.#", "###"};
            case 'K' -> new String[]{"#.#", "#.#", "##.", "#.#", "#.#"};
            case 'L' -> new String[]{"#..", "#..", "#..", "#..", "###"};
            case 'M' -> new String[]{"#...#", "##.##", "#.#.#", "#...#", "#...#"};
            case 'N' -> new String[]{"#..#", "##.#", "#.##", "#..#", "#..#"};
            case 'O' -> new String[]{"###", "#.#", "#.#", "#.#", "###"};
            case 'P' -> new String[]{"###", "#.#", "###", "#..", "#.."};
            case 'Q' -> new String[]{"###", "#.#", "#.#", "###", "..#"};
            case 'R' -> new String[]{"##.", "#.#", "##.", "#.#", "#.#"};
            case 'S' -> new String[]{"###", "#..", "###", "..#", "###"};
            case 'T' -> new String[]{"###", ".#.", ".#.", ".#.", ".#."};
            case 'U' -> new String[]{"#.#", "#.#", "#.#", "#.#", "###"};
            case 'V' -> new String[]{"#.#", "#.#", "#.#", "#.#", ".#."};
            case 'W' -> new String[]{"#...#", "#...#", "#.#.#", "##.##", "#...#"};
            case 'X' -> new String[]{"#.#", "#.#", ".#.", "#.#", "#.#"};
            case 'Y' -> new String[]{"#.#", "#.#", ".#.", ".#.", ".#."};
            case 'Z' -> new String[]{"###", "..#", ".#.", "#..", "###"};
            case '0' -> new String[]{"###", "#.#", "#.#", "#.#", "###"};
            case '1' -> new String[]{".#", "##", ".#", ".#", ".#"};
            case '2' -> new String[]{"###", "..#", "###", "#..", "###"};
            case '3' -> new String[]{"###", "..#", ".##", "..#", "###"};
            case '4' -> new String[]{"#.#", "#.#", "###", "..#", "..#"};
            case '5' -> new String[]{"###", "#..", "###", "..#", "###"};
            case '6' -> new String[]{"###", "#..", "###", "#.#", "###"};
            case '7' -> new String[]{"###", "..#", ".#.", ".#.", ".#."};
            case '8' -> new String[]{"###", "#.#", "###", "#.#", "###"};
            case '9' -> new String[]{"###", "#.#", "###", "..#", "###"};
            case '$' -> new String[]{".##", "##.", ".#.", ".##", "##."};
            case '!' -> new String[]{"#", "#", "#", ".", "#"};
            case '&' -> new String[]{".#.", "#.#", ".#.", "#.#", ".##"};
            case '\'' -> new String[]{"#", "#", ".", ".", "."};
            case '.' -> new String[]{".", ".", ".", ".", "#"};
            case '-' -> new String[]{"...", "...", "###", "...", "..."};
            case '*' -> new String[]{"#.#", ".#.", "###", ".#.", "#.#"};
            case ' ' -> new String[]{"..", "..", "..", "..", ".."};
            default -> new String[]{"...", "...", "...", "...", "..."};
        };
    }

    /** Width in blocks of a line of text (one blank column between letters). */
    public static int width(String text) {
        int w = 0;
        for (char c : text.toCharArray()) w += glyph(c)[0].length() + 1;
        return Math.max(0, w - 1);
    }
}
