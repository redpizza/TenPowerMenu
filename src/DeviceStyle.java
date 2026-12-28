package app.tenpowermenu;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.view.ContextThemeWrapper;

final class DeviceStyle {
    private DeviceStyle() {}

    // SystemUI may omit the resource, or supply a generic rather than calibrated value.
    static int powerCenter(Context context) {
        String pkg = "com.android.systemui";
        try {
            Resources res = context.getPackageManager().getResourcesForApplication(pkg);
            int id = res.getIdentifier("physical_power_button_center_screen_location_y", "dimen", pkg);
            return id == 0 ? 0 : res.getDimensionPixelOffset(id);
        } catch (PackageManager.NameNotFoundException | Resources.NotFoundException | SecurityException e) {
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
