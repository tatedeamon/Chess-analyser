package com.study.chessanalyser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Locale;

/** Talks to Stockfish using the UCI text protocol. */
public final class Engine {
    public static final class Result {
        public final String move, score;
        Result(String move, String score) { this.move = move; this.score = score; }
    }

    public static Result analyse(String path, String fen, boolean whiteToMove, int millis)
            throws IOException {
        Process process = new ProcessBuilder(path).redirectErrorStream(true).start();
        try (Writer in = new OutputStreamWriter(process.getOutputStream());
             BufferedReader out = new BufferedReader(
                     new InputStreamReader(process.getInputStream()))) {
            in.write("uci\nisready\nposition fen " + fen + "\ngo movetime " + millis + "\n");
            in.flush();
            String score = "", line;
            while ((line = out.readLine()) != null) {
                String[] w = line.split(" ");
                if (w[0].equals("bestmove")) return new Result(w[1], score);
                for (int i = 0; i + 2 < w.length; i++)
                    if (w[i].equals("score")) {
                        // Stockfish scores for the side to move; show it from White's side.
                        int v = Integer.parseInt(w[i + 2]) * (whiteToMove ? 1 : -1);
                        score = w[i + 1].equals("mate")
                                ? "mate in " + Math.abs(v) + (v > 0 ? " for White" : " for Black")
                                : String.format(Locale.US, "%+.2f", v / 100.0);
                    }
            }
            throw new IOException("Stockfish stopped unexpectedly");
        } finally {
            process.destroy();
        }
    }
}
