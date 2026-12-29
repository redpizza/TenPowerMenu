package app.tenpowermenu;

/** Android 10 column dimensions in pixels, with the long axis following the screen edge. */
final class MenuGeometry {
    static final class Position {
        static final Position NONE = new Position(0, 0, 0);
        final int center, padding, cutout;
        Position(int center, int padding, int cutout) {
            this.center = center;
            this.padding = padding;
            this.cutout = cutout;
        }
        boolean hasCenter(int span) { return center > 0 && center < span; }
        boolean hasPadding(int span) { return padding > 0 && padding < span; }
        int top(int span) { return hasPadding(span) ? padding + cutout : 330; }
    }
    final int cell, thickness, step, inset, side, icon, gap;
    private final int iconTop;
    final int outer, edge, groupGap;
    private final float density;

    MenuGeometry(int smallestWidthDp, float density) {
        this(smallestWidthDp, density, 0, 0, 0);
    }

    MenuGeometry(int smallestWidthDp, float density, int availableDp, int count, int groups) {
        this.density = density;
        boolean large = smallestWidthDp >= 410;
        boolean small = smallestWidthDp < 392;
        cell = px(small ? 64 : 72);
        icon = px(large ? 24 : small ? 20 : 22);
        iconTop = px(large ? 18 : small ? 12 : 14);
        gap = px(4);
        side = px(large ? 4 : 3);
        thickness = cell + 2 * (side + px(large ? 12 : small ? 5 : 10));
        outer = px(8);
        edge = groupGap = px(4);
        int normalInset = px(large ? 8 : small ? 3 : 6);
        int normalStep = cell + 2 * px(large ? 8 : small ? 4 : 6);
        int room = px(availableDp - 80) - Math.max(0, groups - 1) * groupGap;
        int minimum = px(48);
        // Compress group padding before sacrificing the minimum touch target.
        inset = groups == 0 ? normalInset : Math.min(normalInset,
                Math.max(0, (room - count * minimum) / (2 * groups)));
        step = count == 0 ? normalStep : Math.min(normalStep,
                Math.max(minimum, (room - 2 * groups * inset) / count));
    }

    private int px(int dp) { return Math.round(dp * density); }

    static final class Key {
        final int width, height, left, top, right, bottom;
        Key(int width, int height, int left, int top, int right, int bottom) {
            this.width = width;
            this.height = height;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }

    // Put the group's padding inside the keys so their ripples reach the rounded outline.
    Key key(boolean wide, boolean first, boolean last) {
        int before = first ? inset : 0;
        int after = last ? inset : 0;
        int length = before + step + after;
        int top = contentTop(wide ? thickness - 2 * side : step);
        return new Key(wide ? length : thickness, wide ? thickness : length,
                wide ? before : side, (wide ? side : before) + top,
                wide ? after : side, wide ? side : after);
    }

    private int contentTop(int height) {
        return Math.max(0, Math.min((height - cell) / 2 + iconTop, height - icon - gap - px(19)));
    }

    int firstCenter(boolean wide) {
        return inset + (wide ? step / 2 : contentTop(step) + icon / 2);
    }

    // Axis starts at the physical top of a portrait phone, including after rotation.
    int start(int span, int length, int near, int far, boolean wide,
              Position detected, int manualPercent) {
        int first = firstCenter(wide);
        int offset;
        if (manualPercent >= 0) {
            offset = Math.round(span * (manualPercent / 100f)) - first;
        } else if (detected.hasCenter(span)) {
            offset = detected.center - first;
        } else {
            // Android 10 positions the container, with an additional portrait margin.
            offset = detected.top(span) + (wide ? 0 : outer);
            if (offset + length + far > span) offset = (span - length) / 2;
        }
        return Math.max(near, Math.min(offset, span - length - far));
    }

    // SystemUI LogAccelerateInterpolator, base 100 and zero drift.
    static float exit(float fraction) {
        return (float) ((Math.pow(100.0, fraction) - 1.0) / 99.0);
    }
}
