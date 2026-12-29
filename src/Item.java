package app.tenpowermenu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;

enum Item {
    POWER("電源メニュー"), OFF("電源を切る"), RESTART("再起動"),
    LOCKDOWN("ロックダウン"), BUGREPORT("バグレポート"), SCREENSHOT("画面の保存"), LIGHT("ライト"), EMERGENCY("緊急通報");

    final String label;
    Item(String label) { this.label = label; }
    boolean defaultEnabled() { return this != LOCKDOWN && this != BUGREPORT && this != LIGHT; }
    boolean requiresRoot() { return this == OFF || this == RESTART || this == LOCKDOWN || this == BUGREPORT; }

    static List<Item> order(String saved) {
        LinkedHashSet<Item> order = new LinkedHashSet<>();
        for (String name : saved.split(",")) {
            for (Item item : values()) if (item.name().equals(name)) order.add(item);
        }
        boolean insertLockdown = !order.contains(LOCKDOWN) && order.contains(RESTART);
        Collections.addAll(order, values());
        List<Item> result = new ArrayList<>(order);
        if (insertLockdown) {
            result.remove(LOCKDOWN);
            result.add(result.indexOf(RESTART) + 1, LOCKDOWN);
        }
        return result;
    }

    // Move only the rows shown in settings. Keep slots for the other Root mode intact.
    static String move(List<Item> order, List<Item> shown, int from, int to) {
        List<Item> moved = new ArrayList<>(shown);
        moved.add(to, moved.remove(from));
        StringBuilder saved = new StringBuilder();
        int next = 0;
        for (Item item : order) {
            if (saved.length() > 0) saved.append(',');
            saved.append((shown.contains(item) ? moved.get(next++) : item).name());
        }
        return saved.toString();
    }

    static List<Item> visible(List<Item> order, boolean root, boolean flash, boolean reverse,
                              Predicate<Item> enabled) {
        List<Item> items = new ArrayList<>();
        for (Item item : order) {
            if (item == POWER && root) continue;
            if (item.requiresRoot() && !root) continue;
            if (item == LIGHT && !flash) continue;
            if (enabled.test(item)) items.add(item);
        }
        if (reverse) Collections.reverse(items);
        return items;
    }

    static int groupCount(List<Item> items) {
        int at = items.indexOf(EMERGENCY);
        if (at < 0) return items.isEmpty() ? 0 : 1;
        return 1 + (at > 0 ? 1 : 0) + (at + 1 < items.size() ? 1 : 0);
    }
}
