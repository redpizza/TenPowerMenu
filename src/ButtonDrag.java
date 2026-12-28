package app.tenpowermenu;

import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import java.util.function.BiConsumer;

/** Preview moves with translations so the handle keeps the touch until release. */
final class ButtonDrag implements View.OnTouchListener, View.OnClickListener {
    private final LinearLayout list;
    private final ScrollView scroll;
    private final BiConsumer<Integer, Integer> move;
    private final int slop, edge;
    private final int[] location = new int[2];
    private final Runnable autoScroll = this::update;
    private View row;
    private int from, to;
    private float downY, fingerY, grab;
    private boolean dragging;

    ButtonDrag(LinearLayout list, ScrollView scroll, BiConsumer<Integer, Integer> move) {
        this.list = list;
        this.scroll = scroll;
        this.move = move;
        slop = ViewConfiguration.get(list.getContext()).getScaledTouchSlop();
        edge = Math.round(48 * list.getResources().getDisplayMetrics().density);
    }

    @Override public void onClick(View handle) {
        int index = list.indexOfChild((View) handle.getParent());
        if (index < 0) return;
        PopupMenu menu = new PopupMenu(handle.getContext(), handle);
        if (index > 0) menu.getMenu().add("上へ移動").setOnMenuItemClickListener(item -> {
            move.accept(index, index - 1);
            return true;
        });
        if (index + 1 < list.getChildCount()) menu.getMenu().add("下へ移動").setOnMenuItemClickListener(item -> {
            move.accept(index, index + 1);
            return true;
        });
        menu.show();
    }

    @Override public boolean onTouch(View handle, MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (row != null) return false;
            row = (View) handle.getParent();
            from = to = list.indexOfChild(row);
            downY = event.getRawY();
            row.getLocationOnScreen(location);
            grab = downY - location[1];
            handle.getParent().requestDisallowInterceptTouchEvent(true);
            handle.setPressed(true);
            return true;
        }
        if (row == null || handle.getParent() != row) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                fingerY = event.getRawY();
                if (!dragging && Math.abs(fingerY - downY) > slop) {
                    dragging = true;
                    TypedValue color = new TypedValue();
                    handle.getContext().getTheme().resolveAttribute(android.R.attr.colorBackground, color, true);
                    row.setBackgroundColor(color.data);
                    row.setTranslationZ(edge / 8f);
                }
                if (dragging) update();
                break;
            case MotionEvent.ACTION_UP:
                boolean tap = !dragging;
                finish(handle);
                if (tap) handle.performClick();
                else if (from != to) move.accept(from, to);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                finish(handle);
                break;
        }
        return true;
    }

    private void update() {
        list.removeCallbacks(autoScroll);
        if (!dragging || !row.isAttachedToWindow()) return;
        scroll.getLocationOnScreen(location);
        int top = location[1] + scroll.getPaddingTop();
        int bottom = location[1] + scroll.getHeight() - scroll.getPaddingBottom();
        list.getLocationOnScreen(location);
        int start = location[1];
        int end = start + list.getHeight();
        int step = Math.max(1, edge / 10);
        int dy = 0;
        if (fingerY < top + edge && start < top) dy = Math.max(-step, start - top);
        if (fingerY > bottom - edge && end > bottom) dy = Math.min(step, end - bottom);
        if (dy != 0) {
            int before = scroll.getScrollY();
            scroll.scrollBy(0, dy);
            start -= scroll.getScrollY() - before;
            if (scroll.getScrollY() != before) list.postOnAnimation(autoScroll);
        }

        float y = Math.max(0, Math.min(fingerY - grab - start, list.getHeight() - row.getHeight()));
        row.setY(y);
        // Compare the leading edge with each original midpoint, even for wrapped labels.
        int next = from;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            float mid = (child.getTop() + child.getBottom()) / 2f;
            if (i < from && y < mid) next = Math.min(next, i);
            if (i > from && y + row.getHeight() > mid) next = i;
        }
        if (next == to) return;
        to = next;
        for (int i = 0; i < list.getChildCount(); i++) {
            if (i == from) continue;
            int shift = i >= to && i < from ? row.getHeight()
                    : i <= to && i > from ? -row.getHeight() : 0;
            list.getChildAt(i).animate().translationY(shift).setDuration(120);
        }
    }

    private void finish(View handle) {
        list.removeCallbacks(autoScroll);
        handle.setPressed(false);
        handle.getParent().requestDisallowInterceptTouchEvent(false);
        row.setTranslationZ(0);
        row.setBackground(null);
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            child.animate().cancel();
            child.setTranslationY(0);
        }
        row = null;
        dragging = false;
    }
}
