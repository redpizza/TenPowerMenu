package app.tenpowermenu;

import android.graphics.PixelFormat;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import static android.view.WindowManager.LayoutParams.*;

/** The owner handles focus and Back. Its attached panel can shade the full display
 * without taking over the status and navigation bar colors. */
final class MenuHost extends FrameLayout {
    private final WindowManager manager;
    private final Panel panel;
    private boolean attachedPanel;

    MenuHost(Window window, Runnable dismiss) {
        super(window.getContext());
        manager = window.getWindowManager();
        SystemBars.apply(window);
        panel = new Panel(getContext(), dismiss);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (panel.getParent() != null) return;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                MATCH_PARENT, MATCH_PARENT, TYPE_APPLICATION_PANEL,
                FLAG_LAYOUT_IN_SCREEN | FLAG_NOT_FOCUSABLE | FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.token = getWindowToken();
        if (Build.VERSION.SDK_INT >= 30) {
            lp.setFitInsetsTypes(0);
            lp.layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else {
            lp.layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            lp.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        }
        lp.setTitle("TenPowerMenu panel");
        try {
            manager.addView(panel, lp);
            attachedPanel = true;
        } catch (WindowManager.BadTokenException | WindowManager.InvalidDisplayException | SecurityException e) {
            // Some vendor assistant windows reject attached panels.
            addView(panel);
        }
    }

    @Override protected void onDetachedFromWindow() {
        dispose();
        super.onDetachedFromWindow();
    }

    void dispose() {
        if (attachedPanel) {
            attachedPanel = false;
            manager.removeViewImmediate(panel);
        }
        panel.dispose();
    }

    void back() { panel.back(); }
    void refresh() { panel.refresh(); }
}
