// SPDX-License-Identifier: GPL-3.0-or-later
package de.wfabia.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import de.wfabia.R;
import de.wfabia.core.MaxidotPixels;
import java.util.Arrays;

/** The two radio rows as the cluster shows them: lit dots on the yellow-green matrix, with the line under them. */
final class MaxidotView extends View {
    private final Paint paint = new Paint();
    /** the largest dot, in pixels: the preview should not fill the screen */
    private final int maxDot;
    private final String[] rows = {"", ""};
    private boolean[][] dots = MaxidotPixels.frame("", "");

    MaxidotView(Context context) {
        super(context);
        maxDot = Math.round(8 * getResources().getDisplayMetrics().density);
    }

    void show(String top, String bottom) {
        String[] next = {top, bottom};
        if (Arrays.equals(next, rows)) return;
        rows[0] = top;
        rows[1] = bottom;
        dots = MaxidotPixels.frame(top, bottom);
        setContentDescription(top.trim() + " " + bottom.trim());
        invalidate();
    }

    /** whole pixels per dot, so that every gap of the grid is equally wide */
    private int dotFor(int width) {
        return Math.max(2, Math.min(maxDot, width / MaxidotPixels.WIDTH));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = dotFor(width) * MaxidotPixels.HEIGHT;
        setMeasuredDimension(width, resolveSize(height, heightSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int dot = dotFor(getWidth());
        int gap = Math.max(1, dot / 8);
        int left = Math.max(0, (getWidth() - dot * MaxidotPixels.WIDTH) / 2);
        paint.setColor(getContext().getColor(R.color.maxidot_grid));
        canvas.drawRect(left, 0, left + dot * MaxidotPixels.WIDTH, dot * MaxidotPixels.HEIGHT, paint);
        int lit = getContext().getColor(R.color.maxidot_lit), unlit = getContext().getColor(R.color.maxidot_unlit);
        for (int y = 0; y < MaxidotPixels.HEIGHT; y++) {
            for (int x = 0; x < MaxidotPixels.WIDTH; x++) {
                paint.setColor(dots[y][x] ? lit : unlit);
                canvas.drawRect(left + x * dot, y * dot, left + (x + 1) * dot - gap, (y + 1) * dot - gap, paint);
            }
        }
    }
}
