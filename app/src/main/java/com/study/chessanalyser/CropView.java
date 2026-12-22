package com.study.chessanalyser;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Shows the screenshot with a square box that you drag over the board. */
public class CropView extends View {
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Bitmap image;
    private float scale, left, top, x, y, size, lastX, lastY; // box is in image pixels
    private boolean resizing;

    public CropView(Context context) { super(context); }

    public void setImage(Bitmap bitmap) {
        image = bitmap;
        size = Math.min(bitmap.getWidth(), bitmap.getHeight());
        x = (bitmap.getWidth() - size) / 2f;
        y = (bitmap.getHeight() - size) / 2f;
        invalidate();
    }

    public Bitmap crop() {
        if (image == null) return null;
        int s = (int) size;
        return Bitmap.createBitmap(image, (int) x, (int) y, s, s);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (image == null) return;
        scale = Math.min((float) getWidth() / image.getWidth(),
                (float) getHeight() / image.getHeight());
        left = (getWidth() - image.getWidth() * scale) / 2;
        top = (getHeight() - image.getHeight() * scale) / 2;
        paint.setStyle(Paint.Style.FILL);
        canvas.drawBitmap(image, null, new RectF(left, top,
                left + image.getWidth() * scale, top + image.getHeight() * scale), paint);
        paint.setColor(Color.GREEN);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        float l = left + x * scale, t = top + y * scale, step = size * scale / 8;
        for (int i = 0; i <= 8; i++) {
            canvas.drawLine(l + i * step, t, l + i * step, t + 8 * step, paint);
            canvas.drawLine(l, t + i * step, l + 8 * step, t + i * step, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(l + 8 * step, t + 8 * step, 28, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (image == null || scale == 0) return false;
        float px = (e.getX() - left) / scale, py = (e.getY() - top) / scale;
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            resizing = Math.hypot(px - x - size, py - y - size) * scale < 80;
            getParent().requestDisallowInterceptTouchEvent(true);
        } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
            if (resizing) {
                float max = Math.min(image.getWidth() - x, image.getHeight() - y);
                size = Math.max(64, Math.min(max, size + Math.max(px - lastX, py - lastY)));
            } else {
                x = Math.max(0, Math.min(image.getWidth() - size, x + px - lastX));
                y = Math.max(0, Math.min(image.getHeight() - size, y + py - lastY));
            }
            invalidate();
        }
        lastX = px;
        lastY = py;
        return true;
    }
}
