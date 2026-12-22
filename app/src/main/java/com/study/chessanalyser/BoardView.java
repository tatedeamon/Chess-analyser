package com.study.chessanalyser;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import java.util.Arrays;

/** The editable board, always drawn with White at the bottom. */
public class BoardView extends View {
    final char[] squares = new char[64];
    char brush = '.'; // what a tap places
    private int from = -1, to = -1;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BoardView(Context context) {
        super(context);
        Arrays.fill(squares, '.');
    }

    void set(char[] s) {
        System.arraycopy(s, 0, squares, 0, 64);
        mark(-1, -1);
    }

    void mark(int from, int to) {
        this.from = from;
        this.to = to;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int side = MeasureSpec.getSize(w);
        setMeasuredDimension(side, side);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float c = getWidth() / 8f;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(c * 0.8f);
        for (int i = 0; i < 64; i++) {
            float x = (i % 8) * c, y = (i / 8) * c;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((i / 8 + i % 8) % 2 == 0 ? 0xFFF0D9B5 : 0xFFB58863);
            if (i == from || i == to) paint.setColor(0xFF8BC34A);
            canvas.drawRect(x, y, x + c, y + c, paint);
            char p = squares[i];
            if (p == '.') continue;
            // Solid chess symbols; U+FE0E stops the pawn showing as an emoji.
            String glyph = "\u265A\u265B\u265C\u265D\u265E\u265F"
                    .charAt("kqrbnp".indexOf(Character.toLowerCase(p))) + "\uFE0E";
            paint.setColor(Character.isUpperCase(p) ? Color.WHITE : Color.BLACK);
            canvas.drawText(glyph, x + c / 2, y + c * 0.79f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(Color.BLACK);
            canvas.drawText(glyph, x + c / 2, y + c * 0.79f, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP) {
            float c = getWidth() / 8f;
            int col = (int) (e.getX() / c), row = (int) (e.getY() / c);
            if (col >= 0 && col < 8 && row >= 0 && row < 8) {
                squares[row * 8 + col] = brush;
                mark(-1, -1);
            }
        }
        return true;
    }
}
