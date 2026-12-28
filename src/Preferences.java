package app.tenpowermenu;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import java.util.Collections;
import java.util.List;

final class Preferences {
    private final SharedPreferences prefs;
    final boolean flash;
    Preferences(Context context) {
        prefs = context.getSharedPreferences("menu", Context.MODE_PRIVATE);
        flash = context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
    }
    boolean root() { return prefs.getBoolean("root", false); }
    void root(boolean on) { prefs.edit().putBoolean("root", on).apply(); }
    boolean confirmPower() { return prefs.getBoolean("confirmPower", true); }
    void confirmPower(boolean on) { prefs.edit().putBoolean("confirmPower", on).apply(); }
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
    void swap(Item a, Item b) {
        List<Item> order = order();
        Collections.swap(order, order.indexOf(a), order.indexOf(b));
        StringBuilder saved = new StringBuilder();
        for (Item item : order) {
            if (saved.length() > 0) saved.append(',');
            saved.append(item.name());
        }
        prefs.edit().putString("order", saved.toString()).apply();
    }
    void resetOrder() { prefs.edit().remove("order").apply(); }
    List<Item> configurableItems() {
        return Item.visible(order(), root(), flash, false, i -> true);
    }
    List<Item> items(boolean reverse) {
        return Item.visible(order(), root(), flash, reverse, this::enabled);
    }
}
