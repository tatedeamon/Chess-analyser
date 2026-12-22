package com.study.chessanalyser;

/** Position checks and FEN text. Squares are 0 = a8 ... 63 = h1. */
public final class Position {
    public static String fen(char[] s, boolean whiteToMove) {
        StringBuilder out = new StringBuilder();
        for (int r = 0; r < 8; r++) {
            int empty = 0;
            for (int c = 0; c < 8; c++) {
                char p = s[r * 8 + c];
                if (p == '.') { empty++; continue; }
                if (empty > 0) out.append(empty);
                empty = 0;
                out.append(p);
            }
            if (empty > 0) out.append(empty);
            if (r < 7) out.append('/');
        }
        String castle = "";
        if (s[60] == 'K' && s[63] == 'R') castle += "K";
        if (s[60] == 'K' && s[56] == 'R') castle += "Q";
        if (s[4] == 'k' && s[7] == 'r') castle += "k";
        if (s[4] == 'k' && s[0] == 'r') castle += "q";
        return out + (whiteToMove ? " w " : " b ") + (castle.isEmpty() ? "-" : castle) + " - 0 1";
    }

    /** Returns null if the position can be analysed, otherwise what is wrong. */
    public static String problem(char[] s, boolean whiteToMove) {
        int[] kings = new int[2], pieces = new int[2], pawns = new int[2];
        for (int i = 0; i < 64; i++) {
            char p = s[i];
            if (p == '.') continue;
            int side = Character.isUpperCase(p) ? 0 : 1;
            pieces[side]++;
            if (Character.toLowerCase(p) == 'k') kings[side]++;
            if (Character.toLowerCase(p) == 'p') {
                pawns[side]++;
                if (i < 8 || i >= 56) return "A pawn cannot be on the first or last rank.";
            }
        }
        if (kings[0] != 1 || kings[1] != 1) return "Each side needs exactly one king.";
        if (pieces[0] > 16 || pieces[1] > 16 || pawns[0] > 8 || pawns[1] > 8)
            return "Too many pieces.";
        char king = whiteToMove ? 'k' : 'K'; // the side that just moved
        for (int i = 0; i < 64; i++)
            if (s[i] == king && attacked(s, i, whiteToMove))
                return "The side that just moved is in check. Change whose turn it is.";
        return null;
    }

    private static boolean attacked(char[] s, int square, boolean byWhite) {
        int r = square / 8, c = square % 8;
        int pawnRow = byWhite ? 1 : -1;
        if (is(s, r + pawnRow, c - 1, 'p', byWhite) || is(s, r + pawnRow, c + 1, 'p', byWhite))
            return true;
        int[][] knight = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
        for (int[] d : knight)
            if (is(s, r + d[0], c + d[1], 'n', byWhite)) return true;
        for (int dr = -1; dr <= 1; dr++)
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                if (is(s, r + dr, c + dc, 'k', byWhite)) return true;
                char slider = dr == 0 || dc == 0 ? 'r' : 'b';
                int y = r + dr, x = c + dc;
                while (y >= 0 && y < 8 && x >= 0 && x < 8) {
                    if (s[y * 8 + x] != '.') {
                        if (is(s, y, x, slider, byWhite) || is(s, y, x, 'q', byWhite)) return true;
                        break;
                    }
                    y += dr;
                    x += dc;
                }
            }
        return false;
    }

    private static boolean is(char[] s, int r, int c, char type, boolean white) {
        if (r < 0 || r > 7 || c < 0 || c > 7) return false;
        return s[r * 8 + c] == (white ? Character.toUpperCase(type) : type);
    }
}
