package com.study.chessanalyser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Matches the 64 squares of a board picture against saved piece pictures. */
public final class Recognizer {
    public static final int CELL = 64, BOARD = CELL * 8;
    private static final int M = CELL / 10, N = CELL - 2 * M;
    private static final String START =
            "rnbqkbnrpppppppp................................PPPPPPPPRNBQKBNR";

    /** One learned picture of a piece. */
    public static final class Template {
        public final char piece;
        public final float[] image;
        public Template(char piece, float[] image) { this.piece = piece; this.image = image; }
    }

    /** Removes the square's background colour. Returns null for an empty square. */
    private static float[] features(int[] board, int row, int col) {
        int[][] rgb = new int[3][N * N];
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++) {
                int p = board[(row * CELL + M + y) * BOARD + col * CELL + M + x];
                rgb[0][y * N + x] = (p >> 16) & 255;
                rgb[1][y * N + x] = (p >> 8) & 255;
                rgb[2][y * N + x] = p & 255;
            }
        int[] bg = new int[3];
        for (int c = 0; c < 3; c++) {
            int[] edge = new int[N * N];
            int count = 0;
            for (int y = 0; y < N; y++)
                for (int x = 0; x < N; x++)
                    if (x < 3 || y < 3 || x >= N - 3 || y >= N - 3) edge[count++] = rgb[c][y * N + x];
            Arrays.sort(edge, 0, count);
            bg[c] = edge[count / 2];
        }
        float[] out = new float[N * N];
        int covered = 0;
        for (int i = 0; i < out.length; i++) {
            int diff = 0;
            for (int c = 0; c < 3; c++) diff = Math.max(diff, Math.abs(rgb[c][i] - bg[c]));
            if (diff > 30) {
                out[i] = 0.299f * rgb[0][i] + 0.587f * rgb[1][i] + 0.114f * rgb[2][i];
                covered++;
            } else {
                out[i] = 128;
            }
        }
        return covered < 0.04 * N * N ? null : out;
    }

    /**
     * Learns pieces from a picture of the starting position.
     * Returns null if a square that should hold a piece looks empty.
     */
    public static List<Template> calibrate(int[] board, boolean flipped) {
        List<Template> list = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            char piece = START.charAt(flipped ? 63 - i : i);
            if (piece == '.') continue;
            float[] image = features(board, i / 8, i % 8);
            if (image == null) return null;
            list.add(new Template(piece, image));
        }
        return list;
    }

    /** Returns 64 characters, a8 first and h1 last; '.' is an empty square. */
    public static char[] read(int[] board, List<Template> templates, boolean flipped) {
        char[] result = new char[64];
        for (int i = 0; i < 64; i++) {
            char found = '.';
            float[] image = features(board, i / 8, i % 8);
            if (image != null) {
                double best = Double.MAX_VALUE;
                for (Template t : templates) {
                    double sum = 0;
                    for (int k = 0; k < image.length; k++) sum += Math.abs(image[k] - t.image[k]);
                    if (sum < best) { best = sum; found = t.piece; }
                }
            }
            result[flipped ? 63 - i : i] = found;
        }
        return result;
    }
}
