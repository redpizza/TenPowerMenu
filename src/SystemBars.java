package app.tenpowermenu;

import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

final class SystemBars {
    private SystemBars() {}

    static boolean hasHiddenBar(View view, boolean forceHidden) {
        if (forceHidden) return true;
        if (Build.VERSION.SDK_INT < 30) return false;
        WindowInsets insets = view.getRootWindowInsets();
        // isVisible returns true only when both requested types are visible.
        return insets == null || !insets.isVisible(
                WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
    }

    /** The owner handles focus and bar visibility. MenuHost draws in an attached panel. */
    static void apply(Window window) {
        boolean force = new Preferences(window.getContext()).hideBars();
        // Install the decor first: the voice session theme supplies translucent bar flags.
        View decor = window.getDecorView();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setNavigationBarDividerColor(Color.TRANSPARENT);
        window.setStatusBarContrastEnforced(false);
        window.setNavigationBarContrastEnforced(false);

        if (Build.VERSION.SDK_INT < 30) {
            int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            int flags = decor.getSystemUiVisibility() & ~light;
            int mode = decor.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            if (mode != Configuration.UI_MODE_NIGHT_YES) flags |= light;
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (force) {
                flags |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
            }
            decor.setSystemUiVisibility(flags);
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
        // Keep the owner clear of both bar regions even while they are hidden. A reused
        // assistant window must not claim their colors on the way out of a game.
        int visible = (status | navigation) & ~hidden;
        window.setDecorFitsSystemWindows(false);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
        attrs.setFitInsetsTypes(status | navigation | WindowInsets.Type.displayCutout());
        attrs.setFitInsetsIgnoringVisibility(true);
        attrs.setFitInsetsSides(WindowInsets.Side.all());
        window.setAttributes(attrs);
        WindowInsetsController controller = window.getInsetsController();
        controller.setSystemBarsBehavior(hidden != 0
                ? WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                : WindowInsetsController.BEHAVIOR_DEFAULT);
        // Android reuses the assistant window across games and the home screen.
        if (hidden != 0) controller.hide(hidden);
        if (visible != 0) controller.show(visible);
    }
}
