package app.tenpowermenu;

import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

final class SystemBars {
    private SystemBars() {}

    static void apply(Window window) {
        boolean force = new Preferences(window.getContext()).hideBars();
        if (Build.VERSION.SDK_INT < 30) {
            if (force) {
                View decor = window.getDecorView();
                decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
            return;
        }

        // Capture the display state before focus changes. Insets delivered to the panel
        // after it is shown can already reflect our own window's visibility requests.
        int status = WindowInsets.Type.statusBars();
        int navigation = WindowInsets.Type.navigationBars();
        int hidden = status | navigation;
        if (!force) {
            WindowInsets before = window.getWindowManager().getCurrentWindowMetrics().getWindowInsets();
            if (before.isVisible(status)) hidden &= ~status;
            if (before.isVisible(navigation)) hidden &= ~navigation;
        }
        window.getDecorView();
        WindowInsetsController controller = window.getInsetsController();
        controller.setSystemBarsBehavior(hidden != 0
                ? WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                : WindowInsetsController.BEHAVIOR_DEFAULT);
        // Android reuses the assistant window across games and the home screen.
        int visible = (status | navigation) & ~hidden;
        if (hidden != 0) controller.hide(hidden);
        if (visible != 0) controller.show(visible);
    }
}
