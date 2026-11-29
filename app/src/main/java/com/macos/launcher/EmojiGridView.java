package com.macos.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.OverScroller;
import java.util.List;

/** Horizontally scrolling emoji grid drawn on one canvas: thousands of emoji stay smooth (no view per emoji). */
class EmojiGridView extends View {
    interface Cb {
        void tap(String emoji);
        void hold(String emoji, RectF cell);
    }

    private List<String> items;
    private int rows = 4;
    private float cell, textSize;
    private float off;
    private int pressed = -1;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final OverScroller sc;
    private final GestureDetector gd;
    private Cb cb;

    EmojiGridView(Context c) {
        super(c);
        sc = new OverScroller(c);
        paint.setTypeface(Emoji.tf(c, false));
        paint.setTextAlign(Paint.Align.CENTER);
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { sc.forceFinished(true); return true; }
            @Override public void onShowPress(MotionEvent e) { pressed = hit(e.getX(), e.getY()); invalidate(); }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                int i = hit(e.getX(), e.getY());
                pressed = -1; invalidate();
                if (i >= 0 && cb != null) cb.tap(items.get(i));
                return true;
            }
            @Override public void onLongPress(MotionEvent e) {
                int i = hit(e.getX(), e.getY());
                pressed = -1; invalidate();
                if (i >= 0 && cb != null) cb.hold(items.get(i), cellRect(i));
            }
            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                pressed = -1;
                off = clamp(off + dx);
                invalidate();
                return true;
            }
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                sc.fling((int) off, 0, (int) -vx, 0, 0, (int) maxOff(), 0, 0);
                invalidate();
                return true;
            }
        });
    }

    void setData(List<String> list, int rows, float cellPx, float textPx, int highlight, Cb cb) {
        items = list; this.rows = rows; cell = cellPx; textSize = textPx; this.cb = cb;
        hi.setColor(highlight);
        paint.setTextSize(textPx);
        off = 0;
        invalidate();
    }

    private float maxOff() {
        if (items == null) return 0;
        int cols = (items.size() + rows - 1) / rows;
        return Math.max(0, cols * cell - getWidth());
    }

    private float clamp(float v) { return Math.max(0, Math.min(maxOff(), v)); }

    private int hit(float x, float y) {
        if (items == null || cell <= 0) return -1;
        int col = (int) ((x + off) / cell), row = (int) (y / cell);
        if (row < 0 || row >= rows) return -1;
        int i = col * rows + row;
        return i >= 0 && i < items.size() ? i : -1;
    }

    private RectF cellRect(int i) {
        int col = i / rows, row = i % rows;
        return new RectF(col * cell - off, row * cell, col * cell - off + cell, row * cell + cell);
    }

    @Override public void computeScroll() {
        if (sc.computeScrollOffset()) { off = clamp(sc.getCurrX()); invalidate(); }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        boolean r = gd.onTouchEvent(e);
        if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) { pressed = -1; invalidate(); }
        return r || super.onTouchEvent(e);
    }

    @Override protected void onDraw(Canvas c) {
        if (items == null || cell <= 0) return;
        int first = Math.max(0, (int) (off / cell)), last = (int) ((off + getWidth()) / cell) + 1;
        Paint.FontMetrics fm = paint.getFontMetrics();
        float base = (cell - (fm.descent - fm.ascent)) / 2f - fm.ascent;
        for (int col = first; col <= last; col++)
            for (int r = 0; r < rows; r++) {
                int i = col * rows + r;
                if (i >= items.size()) return;
                float x = col * cell - off, y = r * cell;
                if (i == pressed) c.drawRoundRect(x + cell * .06f, y + cell * .06f, x + cell * .94f, y + cell * .94f, cell * .22f, cell * .22f, hi);
                c.drawText(items.get(i), x + cell / 2f, y + base, paint);
            }
    }
}
