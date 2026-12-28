package app.tenpowermenu;

/** Android 10 column dimensions in pixels, with the long axis following the screen edge. */
final class MenuGeometry {
    final int cell, thickness, step, inset, side, icon, iconTop, gap;
    final int outer, edge, groupGap;
    private final float density;

    MenuGeometry(int smallestWidthDp, float density) {
        this.density = density;
        boolean large = smallestWidthDp >= 410;
        boolean small = smallestWidthDp < 392;
        cell = px(small ? 64 : 72);
        icon = px(large ? 24 : small ? 20 : 22);
        iconTop = px(large ? 18 : small ? 12 : 14);
        gap = px(4);
        inset = px(large ? 8 : small ? 3 : 6);
        side = px(large ? 4 : 3);
        thickness = cell + 2 * (side + px(large ? 12 : small ? 5 : 10));
        step = cell + 2 * px(large ? 8 : small ? 4 : 6);
        outer = px(8);
        edge = groupGap = px(4);
    }

    private int px(int dp) { return Math.round(dp * density); }

    int firstCenter(boolean wide) {
        return inset + (step - cell) / 2 + (wide ? cell / 2 : iconTop + icon / 2);
    }

    // Axis starts at the physical top of a portrait phone, including after rotation.
    int start(int span, int length, int near, int far, boolean wide,
              int detected, int manualPercent) {
        int first = firstCenter(wide);
        int offset;
        if (manualPercent >= 0) {
            offset = Math.round(span * (manualPercent / 100f)) - first;
        } else if (detected > 0 && detected < span) {
            offset = detected - first;
        } else {
            offset = 330 + (wide ? 0 : outer);
            if (offset + length + far > span) offset = (span - length) / 2;
        }
        return Math.max(near, Math.min(offset, span - length - far));
    }

    // SystemUI LogAccelerateInterpolator, base 100 and zero drift.
    static float exit(float fraction) {
        return (float) ((Math.pow(100.0, fraction) - 1.0) / 99.0);
    }
}
