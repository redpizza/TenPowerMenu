package app.tenpowermenu;

import java.util.*;
import static app.tenpowermenu.Item.*;

public final class ItemTest {
    public static void main(String[] args) {
        if (IconStyle.FILLED.drawable(BUGREPORT, false) != R.drawable.ic_bug_report
                || IconStyle.OUTLINED.drawable(BUGREPORT, false) != R.drawable.ic_bug_report_outlined
                || IconStyle.ROUNDED.drawable(BUGREPORT, false) != R.drawable.ic_bug_report_rounded)
            throw new AssertionError("Incorrect bug report icon");
        int cases = 0;
        for (boolean root : new boolean[] {false, true}) {
            for (boolean flash : new boolean[] {false, true}) {
                List<Item> expected = new ArrayList<>();
                if (root) Collections.addAll(expected, OFF, RESTART, BUGREPORT);
                else expected.add(POWER);
                expected.add(SCREENSHOT);
                if (flash) expected.add(LIGHT);
                expected.add(EMERGENCY);
                List<Item> defaults = new ArrayList<>(expected);
                defaults.remove(BUGREPORT);
                if (!defaults.equals(visible(root, flash, false, Item::defaultEnabled)))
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
                        List<Item> actual = visible(root, flash, reverse, enabled::contains);
                        if (!order.equals(actual)) throw new AssertionError(order + " != " + actual);
                        cases++;
                    }
                }
            }
        }
        System.out.println("Menu order and visibility: " + cases + " cases passed");
    }
}
