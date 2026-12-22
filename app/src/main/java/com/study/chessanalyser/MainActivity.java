package com.study.chessanalyser;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PICK = 1;
    private CropView crop;
    private BoardView board;
    private CheckBox flipped;
    private Switch whiteTurn;
    private TextView status;
    private Button analyse;
    private List<Recognizer.Template> templates = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 24, 24, 48);

        button(page, "1. Pick screenshot", v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*");
            startActivityForResult(intent, PICK);
        });
        crop = new CropView(this);
        page.addView(crop, new LinearLayout.LayoutParams(-1,
                getResources().getDisplayMetrics().heightPixels / 2));
        flipped = new CheckBox(this);
        flipped.setText("Black is at the bottom of the screenshot");
        page.addView(flipped);
        button(page, "2. Calibrate (starting position, once)", v -> calibrate());
        button(page, "3. Read board", v -> read());

        TextView hint = new TextView(this);
        hint.setText("Fix mistakes: choose below, then tap a square.");
        page.addView(hint);
        String[] names = {"Empty square", "White king", "White queen", "White rook",
                "White bishop", "White knight", "White pawn", "Black king", "Black queen",
                "Black rook", "Black bishop", "Black knight", "Black pawn"};
        Spinner brush = new Spinner(this);
        brush.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, names));
        brush.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
                board.brush = ".KQRBNPkqrbnp".charAt(i);
            }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        page.addView(brush);
        board = new BoardView(this);
        page.addView(board);

        whiteTurn = new Switch(this);
        whiteTurn.setText("White to move (turn off for Black)");
        whiteTurn.setChecked(true);
        page.addView(whiteTurn);
        analyse = button(page, "4. Best move", v -> analyse());
        status = new TextView(this);
        status.setTextSize(20);
        page.addView(status);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
        load();
    }

    private Button button(LinearLayout page, String text, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(action);
        page.addView(b);
        return b;
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != PICK || result != RESULT_OK || data == null) return;
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            open(data.getData(), options);
            options.inSampleSize = Math.max(1, Math.max(options.outWidth, options.outHeight) / 2048);
            options.inJustDecodeBounds = false;
            Bitmap image = open(data.getData(), options);
            if (image == null) throw new IOException("not a picture");
            crop.setImage(image);
            status.setText("Drag the green box over the 64 squares. Drag the dot to resize.");
        } catch (IOException e) {
            status.setText("Could not open that picture.");
        }
    }

    private Bitmap open(Uri uri, BitmapFactory.Options options) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    private int[] pixels() {
        Bitmap cut = crop.crop();
        if (cut == null) {
            status.setText("Pick a screenshot first.");
            return null;
        }
        Bitmap small = Bitmap.createScaledBitmap(cut, Recognizer.BOARD, Recognizer.BOARD, true);
        int[] out = new int[Recognizer.BOARD * Recognizer.BOARD];
        small.getPixels(out, 0, Recognizer.BOARD, 0, 0, Recognizer.BOARD, Recognizer.BOARD);
        return out;
    }

    private void calibrate() {
        int[] p = pixels();
        if (p == null) return;
        List<Recognizer.Template> learned = Recognizer.calibrate(p, flipped.isChecked());
        if (learned == null) {
            status.setText("That does not look like the starting position. Check the box.");
            return;
        }
        templates = learned;
        save();
        status.setText("Calibrated.");
    }

    private void read() {
        int[] p = pixels();
        if (p == null) return;
        if (templates.isEmpty()) {
            status.setText("Calibrate first, using a starting position.");
            return;
        }
        board.set(Recognizer.read(p, templates, flipped.isChecked()));
        status.setText("Check the board and whose turn it is.");
    }

    private void analyse() {
        char[] squares = board.squares.clone();
        boolean white = whiteTurn.isChecked();
        String problem = Position.problem(squares, white);
        if (problem != null) {
            status.setText(problem);
            return;
        }
        String path = getApplicationInfo().nativeLibraryDir + "/libstockfish.so";
        String fen = Position.fen(squares, white);
        analyse.setEnabled(false);
        status.setText("Thinking...");
        new Thread(() -> {
            String text;
            String move = null;
            try {
                Engine.Result r = Engine.analyse(path, fen, white, 1500);
                if (r.move.equals("(none)")) {
                    text = "Game over: no legal moves.";
                } else {
                    move = r.move;
                    text = "Best move: " + move.substring(0, 2) + " to " + move.substring(2, 4)
                            + (move.length() > 4 ? " (promote to " + move.substring(4) + ")" : "")
                            + "\nEvaluation: " + r.score;
                }
            } catch (Exception e) {
                text = "Engine error: " + e.getMessage();
            }
            String shown = text, best = move;
            runOnUiThread(() -> {
                analyse.setEnabled(true);
                status.setText(shown);
                if (best != null) board.mark(square(best, 0), square(best, 2));
            });
        }).start();
    }

    private static int square(String move, int at) {
        return (8 - (move.charAt(at + 1) - '0')) * 8 + move.charAt(at) - 'a';
    }

    private void save() {
        try (DataOutputStream out = new DataOutputStream(openFileOutput("pieces", MODE_PRIVATE))) {
            out.writeInt(templates.size());
            for (Recognizer.Template t : templates) {
                out.writeChar(t.piece);
                out.writeInt(t.image.length);
                for (float f : t.image) out.writeFloat(f);
            }
        } catch (IOException e) {
            status.setText("Could not save calibration.");
        }
    }

    private void load() {
        try (DataInputStream in = new DataInputStream(openFileInput("pieces"))) {
            List<Recognizer.Template> list = new ArrayList<>();
            for (int n = in.readInt(); n > 0; n--) {
                char piece = in.readChar();
                float[] image = new float[in.readInt()];
                for (int i = 0; i < image.length; i++) image[i] = in.readFloat();
                list.add(new Recognizer.Template(piece, image));
            }
            templates = list;
        } catch (IOException ignored) {
            // Not calibrated yet.
        }
    }
}
