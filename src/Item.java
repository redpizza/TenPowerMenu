package app.tenpowermenu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

enum Item {
    POWER("電源メニュー"), OFF("電源を切る"), RESTART("再起動"),
    SCREENSHOT("スクリーンショット"), LIGHT("フラッシュライト"), EMERGENCY("緊急通報");

    final String label;
    Item(String label) { this.label = label; }

    static List<Item> visible(boolean root, boolean flash, boolean reverse, Predicate<Item> enabled) {
        List<Item> items = new ArrayList<>();
        for (Item item : values()) {
            if (item == POWER && root) continue;
            if ((item == OFF || item == RESTART) && !root) continue;
            if (item == LIGHT && !flash) continue;
            if (enabled.test(item)) items.add(item);
        }
        if (reverse) Collections.reverse(items);
        return items;
    }
}
