package app.tenpowermenu;

public final class GeometryTest {
    private static void expect(String name, int want, int actual) {
        if (want != actual) throw new AssertionError(name + ": " + want + " != " + actual);
    }

    private static void checkKeys(MenuGeometry g, boolean wide, int count) {
        int stride = g.step;
        int offset = 0;
        for (int i = 0; i < count; i++) {
            MenuGeometry.Key k = g.key(wide, i == 0, i == count - 1);
            expect("full width across group", g.thickness, wide ? k.height : k.width);
            expect("cell start", g.inset + i * stride,
                    offset + (wide ? k.left : k.height - k.bottom - stride));
            if (wide) {
                expect("label space", stride, k.width - k.left - k.right);
                expect("horizontal center", g.firstCenter(true) + i * stride, offset + k.left + stride / 2);
            } else {
                expect("icon center", g.firstCenter(false) + i * stride, offset + k.top + g.icon / 2);
            }
            offset += wide ? k.width : k.height;
        }
        expect("full length", count * stride + 2 * g.inset, offset);
    }

    public static void main(String[] args) {
        // Emulator reference images (720 x 1280 and 1280 x 720).
        MenuGeometry.Position none = MenuGeometry.Position.NONE;
        MenuGeometry.Position hardware = new MenuGeometry.Position(1030, 330, 126);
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
        int portrait = ref.start(1280,length,56,104,false,none,-1);
        int landscape = ref.start(1280,length,8,104,true,none,-1);
        expect("portrait top", 346, portrait);
        expect("portrait emergency", 798, portrait + main + ref.groupGap);
        expect("landscape left", 330, landscape);
        expect("landscape emergency", 782, landscape + main + ref.groupGap);
        expect("manual near limit", 56, ref.start(1280,length,56,104,false,none,0));
        expect("manual far limit", 568, ref.start(1280,length,56,104,false,none,100));
        expect("small display fallback", 96, ref.start(800,length,8,8,false,none,-1));
        expect("middle width icon", 22, new MenuGeometry(392,1f).icon);

        MenuGeometry pixel = new MenuGeometry(392, 2.75f);
        MenuGeometry.Position legacy = new MenuGeometry.Position(0, 330, 136);
        int pixelLength = 4 * pixel.step + 4 * pixel.inset + pixel.groupGap;
        expect("Pixel 4a height",1007,pixelLength);
        expect("Pixel 4a top",488,pixel.start(2340,pixelLength,147,143,false,legacy,-1));
        expect("Pixel 4a manual",585,pixel.start(2340,pixelLength,147,143,false,legacy,25)
                + pixel.firstCenter(false));
        expect("custom legacy padding",412,ref.start(1280,length,56,104,false,
                new MenuGeometry.Position(0,396,0),-1));

        MenuGeometry phone = new MenuGeometry(411, 2.625f);
        MenuGeometry compact = new MenuGeometry(411, 1f, 600, 6, 3);
        expect("compressed step", 77, compact.step);
        for (boolean wide : new boolean[]{false, true}) {
            int length6 = 6 * compact.step + 6 * compact.inset + 2 * compact.groupGap;
            MenuGeometry.Key first = compact.key(wide, true, false);
            int center = wide ? first.left + compact.step / 2 : first.top + compact.icon / 2;
            expect("six-button manual position", 90,
                    compact.start(600,length6,28,28,wide,none,15) + center);
            expect("six-button automatic position", 90, compact.start(600,length6,28,28,wide,
                    new MenuGeometry.Position(90,0,0),-1) + center);
        }
        MenuGeometry tiny = new MenuGeometry(320, 1f, 360, 6, 3);
        expect("minimum target", 48, tiny.step);
        expect("compact padding", 0, tiny.inset);
        for (MenuGeometry g : new MenuGeometry[]{ref, pixel, phone, compact, tiny,
                new MenuGeometry(392,2.75f,520,7,3), new MenuGeometry(411,2.625f,435,6,3)}) {
            for (boolean wide : new boolean[]{false, true}) {
                for (int count = 1; count <= 7; count++) {
                    checkKeys(g, wide, count);
                }
            }
        }
        // Last key in the A059 screenshot, including the bottom rounded corners.
        MenuGeometry.Key light = phone.key(false, false, true);
        expect("light ripple width", 275, light.width);
        expect("light ripple bottom", 1876, 1624 + light.height);
        int total = 5 * phone.step + 4 * phone.inset + phone.groupGap;
        expect("A059 top", 910, phone.start(2392,total,137,137,false,hardware,-1));
        for (boolean wide : new boolean[]{true,false}) {
            int center = phone.firstCenter(wide);
            expect("hardware alignment",1030,phone.start(2392,total,137,137,wide,hardware,-1)+center);
            expect("manual override", 718,phone.start(2392,total,137,137,wide,hardware,30)+center);
        }
        if (MenuGeometry.exit(0) != 0 || MenuGeometry.exit(1) != 1
                || Math.abs(MenuGeometry.exit(0.5f) - 9f/99) > 0.00001f)
            throw new AssertionError("exit curve");
        System.out.println("Reference rectangles, position bounds and exit curve passed");
    }
}
