package app.tenpowermenu;

import android.graphics.PixelFormat;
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
        boolean separatePanel = SystemBars.apply(window);
        panel = new Panel(getContext(), dismiss);
        if (!separatePanel) addView(panel);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (panel.getParent() != null) return;
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                MATCH_PARENT, MATCH_PARENT, TYPE_APPLICATION_PANEL,
                FLAG_LAYOUT_IN_SCREEN | FLAG_NOT_FOCUSABLE | FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.token = getWindowToken();
        lp.setFitInsetsTypes(0);
        lp.layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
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
