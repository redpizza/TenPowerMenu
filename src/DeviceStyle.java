package app.tenpowermenu;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.view.ContextThemeWrapper;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Surface;
import android.view.WindowManager;

final class DeviceStyle {
    private DeviceStyle() {}

    // SystemUI may omit the resource, or supply a generic rather than calibrated value.
    static MenuGeometry.Position position(Context context) {
        String pkg = "com.android.systemui";
        try {
            Resources res = context.getPackageManager().getResourcesForApplication(pkg);
            return new MenuGeometry.Position(
                    dimension(res, pkg, "physical_power_button_center_screen_location_y"),
                    dimension(res, pkg, "global_actions_top_padding"), topCutout(context));
        } catch (PackageManager.NameNotFoundException | SecurityException e) {
            return MenuGeometry.Position.NONE;
        }
    }

    private static int topCutout(Context context) {
        Display display = context.getSystemService(WindowManager.class).getDefaultDisplay();
        DisplayCutout cutout = display.getCutout();
        if (cutout == null) return 0;
        switch (display.getRotation()) {
            case Surface.ROTATION_90: return cutout.getSafeInsetLeft();
            case Surface.ROTATION_270: return cutout.getSafeInsetRight();
            case Surface.ROTATION_180: return cutout.getSafeInsetBottom();
            default: return cutout.getSafeInsetTop();
        }
    }

    private static int dimension(Resources res, String pkg, String name) {
        try {
            int id = res.getIdentifier(name, "dimen", pkg);
            return id == 0 ? 0 : res.getDimensionPixelOffset(id);
        } catch (Resources.NotFoundException | SecurityException e) {
            return 0;
        }
    }

    static float radius(Context context, boolean system) {
        float fallback = context.getResources().getDisplayMetrics().density * 8;
        if (!system) return fallback;
        Context device = new ContextThemeWrapper(context, android.R.style.Theme_DeviceDefault);
        TypedArray values = device.obtainStyledAttributes(new int[]{android.R.attr.dialogCornerRadius});
        try {
            return values.getDimension(0, fallback);
        } finally {
            values.recycle();
        }
    }
}
