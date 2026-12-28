package app.tenpowermenu;

public final class GeometryTest {
    private static void expect(String name, int want, int actual) {
        if (want != actual) throw new AssertionError(name + ": " + want + " != " + actual);
    }

    public static void main(String[] args) {
        // Pixel reference images (720 x 1280 and 1280 x 720), density inferred from margins.
        MenuGeometry ref = new MenuGeometry(360, 2f);
        int main = 3 * ref.step + 2 * ref.inset;
        int emergency = ref.step + 2 * ref.inset;
        int length = main + ref.groupGap + emergency;
        expect("thickness", 160, ref.thickness);
        expect("portrait left", 552, 720 - ref.edge - ref.thickness);
        expect("landscape top", 8, ref.edge);
        expect("three items", 444, main);
        expect("emergency", 156, emergency);
        expect("gap", 8, ref.groupGap);
        int portrait = ref.start(1280,length,56,104,false,0,-1);
        int landscape = ref.start(1280,length,8,104,true,0,-1);
        expect("portrait top", 346, portrait);
        expect("portrait emergency", 798, portrait + main + ref.groupGap);
        expect("landscape left", 330, landscape);
        expect("landscape emergency", 782, landscape + main + ref.groupGap);
        expect("manual near limit", 56, ref.start(1280,length,56,104,false,0,0));
        expect("manual far limit", 568, ref.start(1280,length,56,104,false,0,100));
        expect("small display fallback", 96, ref.start(800,length,8,8,false,0,-1));
        expect("middle width icon", 22, new MenuGeometry(392,1f).icon);

        MenuGeometry phone = new MenuGeometry(411, 2.625f);
        int total = 5 * phone.step + 4 * phone.inset + phone.groupGap;
        expect("A059 top", 910, phone.start(2392,total,137,137,false,1030,-1));
        for (boolean wide : new boolean[]{true,false}) {
            int center = phone.firstCenter(wide);
            expect("hardware alignment",1030,phone.start(2392,total,137,137,wide,1030,-1)+center);
            expect("manual override", 718,phone.start(2392,total,137,137,wide,1030,30)+center);
        }
        if (MenuGeometry.exit(0) != 0 || MenuGeometry.exit(1) != 1
                || Math.abs(MenuGeometry.exit(0.5f) - 9f/99) > 0.00001f)
            throw new AssertionError("exit curve");
        System.out.println("Reference rectangles, position bounds and exit curve passed");
    }
}
