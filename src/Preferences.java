package app.tenpowermenu;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import java.util.List;

final class Preferences {
    private final SharedPreferences prefs;
    final boolean flash;
    private final KeyguardManager keyguard;
    Preferences(Context context) {
        keyguard = context.getSystemService(KeyguardManager.class);
        prefs = context.getSharedPreferences("menu", Context.MODE_PRIVATE);
        flash = context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
    }
    boolean root() { return prefs.getBoolean("root", false); }
    void root(boolean on) { prefs.edit().putBoolean("root", on).apply(); }
    boolean confirmPower() { return prefs.getBoolean("confirmPower", true); }
    void confirmPower(boolean on) { prefs.edit().putBoolean("confirmPower", on).apply(); }
    boolean longPressSettings() { return prefs.getBoolean("longPressSettings", true); }
    void longPressSettings(boolean on) { prefs.edit().putBoolean("longPressSettings", on).apply(); }
    boolean hideBars() { return prefs.getBoolean("hideBars", false); }
    IconStyle iconStyle() {
        String saved = prefs.getString("iconStyle", "");
        for (IconStyle style : IconStyle.values()) if (style.name().equals(saved)) return style;
        return IconStyle.FILLED;
    }
    void iconStyle(IconStyle style) { prefs.edit().putString("iconStyle", style.name()).apply(); }
    int position() { return prefs.getInt("position", -1); }
    void position(int value) { prefs.edit().putInt("position", value).apply(); }
    boolean left() { return prefs.getBoolean("left", false); }
    void left(boolean on) { prefs.edit().putBoolean("left", on).apply(); }
    boolean systemRadius() { return prefs.getBoolean("systemRadius", false); }
    void systemRadius(boolean on) { prefs.edit().putBoolean("systemRadius", on).apply(); }
    void hideBars(boolean on) { prefs.edit().putBoolean("hideBars", on).apply(); }
    boolean keepOpenAfterTorch() { return prefs.getBoolean("keepOpenAfterTorch", false); }
    void keepOpenAfterTorch(boolean on) { prefs.edit().putBoolean("keepOpenAfterTorch", on).apply(); }
    boolean enabled(Item item) { return prefs.getBoolean(item.name(), item.defaultEnabled()); }
    void enable(Item item, boolean on) { prefs.edit().putBoolean(item.name(), on).apply(); }
    private List<Item> order() { return Item.order(prefs.getString("order", "")); }
    void move(List<Item> shown, int from, int to) {
        prefs.edit().putString("order", Item.move(order(), shown, from, to)).apply();
    }
    void resetOrder() { prefs.edit().remove("order").apply(); }
    boolean secure() { return keyguard != null && keyguard.isDeviceSecure(); }
    List<Item> configurableItems() {
        return Item.visible(order(), root(), flash, false, i -> i != Item.LOCKDOWN || secure());
    }
    List<Item> items(boolean reverse) {
        return Item.visible(order(), root(), flash, reverse, i -> enabled(i)
                && (i != Item.LOCKDOWN || (secure() && !keyguard.isDeviceLocked())));
    }
}
