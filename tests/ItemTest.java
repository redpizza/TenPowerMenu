package app.tenpowermenu;

import java.util.*;
import static app.tenpowermenu.Item.*;

public final class ItemTest {
    public static void main(String[] args) {
        if (IconStyle.FILLED.drawable(BUGREPORT, false) != R.drawable.ic_bug_report
                || IconStyle.OUTLINED.drawable(BUGREPORT, false) != R.drawable.ic_bug_report_outlined
                || IconStyle.ROUNDED.drawable(BUGREPORT, false) != R.drawable.ic_bug_report_rounded)
            throw new AssertionError("Incorrect bug report icon");
        if (IconStyle.FILLED.drawable(LOCKDOWN, false) != R.drawable.ic_lock
                || IconStyle.OUTLINED.drawable(LOCKDOWN, false) != R.drawable.ic_lock_outlined
                || IconStyle.ROUNDED.drawable(LOCKDOWN, false) != R.drawable.ic_lock_rounded)
            throw new AssertionError("Incorrect lockdown icon");
        if (!Item.order("LIGHT,OFF,RESTART,SCREENSHOT,BUGREPORT,POWER,EMERGENCY")
                .equals(List.of(LIGHT, OFF, RESTART, LOCKDOWN, SCREENSHOT, BUGREPORT, POWER, EMERGENCY)))
            throw new AssertionError("Lockdown migration changed existing order");
        int cases = 0;
        for (boolean root : new boolean[] {false, true}) {
            for (boolean flash : new boolean[] {false, true}) {
                List<Item> expected = new ArrayList<>();
                if (root) Collections.addAll(expected, OFF, RESTART, LOCKDOWN, BUGREPORT);
                else expected.add(POWER);
                expected.add(SCREENSHOT);
                if (flash) expected.add(LIGHT);
                expected.add(EMERGENCY);
                List<Item> defaults = new ArrayList<>(expected);
                defaults.remove(BUGREPORT);
                defaults.remove(LOCKDOWN);
                defaults.remove(LIGHT);
                if (!defaults.equals(visible(Item.order(""), root, flash, false, Item::defaultEnabled)))
                    throw new AssertionError("Incorrect initial buttons");
                for (int mask = 0; mask < (1 << values().length); mask++) {
                    EnumSet<Item> enabled = EnumSet.noneOf(Item.class);
                    for (Item item : values()) {
                        if ((mask & (1 << item.ordinal())) != 0) enabled.add(item);
                    }
                    List<Item> order = new ArrayList<>(expected);
                    order.retainAll(enabled);
                    for (boolean reverse : new boolean[]{false, true}) {
                        if (reverse) Collections.reverse(order);
                        List<Item> actual = visible(Item.order(""), root, flash, reverse, enabled::contains);
                        if (!order.equals(actual)) throw new AssertionError(order + " != " + actual);
                        cases++;
                    }
                }
            }
        }
        System.out.println("Menu order and visibility: " + cases + " cases passed");
        List<Item> custom = Item.order("LIGHT,EMERGENCY,OFF,POWER,OLD,OFF,SCREENSHOT");
        if (!custom.equals(List.of(LIGHT, EMERGENCY, OFF, POWER, SCREENSHOT, RESTART, LOCKDOWN, BUGREPORT)))
            throw new AssertionError("Invalid or missing entries: " + custom);
        if (!visible(custom, true, true, false, Item::defaultEnabled)
                .equals(List.of(EMERGENCY, OFF, SCREENSHOT, RESTART))
                || !visible(custom, false, true, true, Item::defaultEnabled)
                .equals(List.of(SCREENSHOT, POWER, EMERGENCY)))
            throw new AssertionError("Saved order lost");
        for (int mask = 0; mask < (1 << values().length); mask++) {
            int enabled = mask;
            List<Item> shown = visible(custom, true, true, false,
                    i -> (enabled & (1 << i.ordinal())) != 0);
            int groups = 0;
            Item previous = null;
            for (Item item : shown) {
                if (previous == null || previous == EMERGENCY || item == EMERGENCY) groups++;
                previous = item;
            }
            if (groupCount(shown) != groups) throw new AssertionError("Groups: " + shown);
        }
        System.out.println("Custom order, rotation, missing entries and emergency groups passed");
        int moves = 0;
        for (boolean root : new boolean[]{false, true}) {
            for (boolean flash : new boolean[]{false, true}) {
                List<Item> rows = visible(custom, root, flash, false, i -> true);
                for (int from = 0; from < rows.size(); from++) {
                    for (int to = 0; to < rows.size(); to++) {
                        List<Item> saved = Item.order(move(custom, rows, from, to));
                        List<Item> actual = visible(saved, root, flash, false, i -> true);
                        List<Item> expected = new ArrayList<>(rows);
                        Collections.rotate(expected.subList(Math.min(from, to), Math.max(from, to) + 1),
                                from < to ? -1 : 1);
                        if (!actual.equals(expected) || !Item.order(move(saved, actual, to, from)).equals(custom))
                            throw new AssertionError("Move " + from + " to " + to + ": " + saved);
                        moves++;
                    }
                }
            }
        }
        System.out.println("Move and restore: " + moves + " cases passed");
    }
}
