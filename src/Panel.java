package app.tenpowermenu;

import android.app.KeyguardManager;
import android.content.*;
import android.content.res.*;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.*;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;
import java.util.List;
import static android.view.ViewGroup.LayoutParams.*;

final class Panel extends FrameLayout implements DisplayManager.DisplayListener {
    private static final int ACTION_DELAY_MS = 180;
    // Allow for window dismissal and the system bars' return animation (up to 500 ms in AOSP).
    private static final int CAPTURE_AFTER_BARS_MS = 600;
    private final Runnable dismiss;
    private final boolean preview;
    private final Preferences prefs;
    private final IconStyle icons;
    private final DisplayManager displays;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final View shade;
    private LinearLayout strip;
    private ScrollView prompt;
    private Torch torch;
    private int rotation = Surface.ROTATION_0;
    private boolean wide, bottom, reversed, night, closing, disposed;
    private final MenuGeometry.Position detected;
    private final float radius;
    private MenuGeometry geometry;
    private final PathInterpolator enter = new PathInterpolator(0.4f, 0, 0.2f, 1);

    Panel(Context context, Runnable dismiss) {
        this(context, dismiss, false);
    }

    static Panel positionPreview(Context context) {
        return new Panel(context, () -> {}, true);
    }

    private Panel(Context context, Runnable dismiss, boolean preview) {
        super(context);
        this.preview = preview;
        if (preview) setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        // Let the elevated groups cast shadows beyond the tightly wrapped strip.
        setClipChildren(false);
        this.dismiss = dismiss;
        prefs = new Preferences(context);
        icons = prefs.iconStyle();
        detected = prefs.position() < 0 ? DeviceStyle.position(context) : MenuGeometry.Position.NONE;
        radius = DeviceStyle.radius(context, prefs.systemRadius());
        displays = context.getSystemService(DisplayManager.class);
        shade = new View(context);
        shade.setBackgroundColor(0x33000000);
        shade.setAlpha(0);
        if (!preview) {
            shade.setOnClickListener(v -> back());
            // Consume disabled long presses silently so release won't dismiss the menu.
            if (!prefs.longPressSettings()) shade.setHapticFeedbackEnabled(false);
            shade.setOnLongClickListener(v -> {
                if (!closing && !disposed && prompt == null && prefs.longPressSettings()) settings();
                return true;
            });
        }
        addView(shade, MATCH_PARENT, MATCH_PARENT);
        setOnApplyWindowInsetsListener((v, insets) -> {
            if (strip != null) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) strip.getLayoutParams();
                int edge = geometry.edge;
                // Keep the full-screen shade untouched. Bar and cutout insets can overlap.
                DisplayCutout cutout = insets.getDisplayCutout();
                Insets safe = cutout == null ? Insets.NONE : Insets.of(cutout.getSafeInsetLeft(),
                        cutout.getSafeInsetTop(), cutout.getSafeInsetRight(), cutout.getSafeInsetBottom());
                Insets margins = Insets.max(insets.getSystemWindowInsets(), safe);
                lp.setMargins(edge + margins.left, edge + (wide ? safe.top : margins.top),
                        edge + margins.right, edge + margins.bottom);
                strip.setLayoutParams(lp);
            }
            return insets;
        });
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (closing || disposed) return;
        displays.registerDisplayListener(this, main);
        refresh();
        if (preview) shade.setAlpha(1);
        else shade.animate().alpha(1).setDuration(300).setInterpolator(enter);
    }
    @Override protected void onDetachedFromWindow() {
        dispose();
        super.onDetachedFromWindow();
    }
    void dispose() {
        if (disposed) return;
        disposed = true;
        displays.unregisterDisplayListener(this);
        if (torch != null) torch.release();
        shade.animate().cancel();
        if (strip != null) cancelStripAnimation();
    }
    public void onDisplayAdded(int id) {}
    public void onDisplayRemoved(int id) {}
    public void onDisplayChanged(int id) {
        Display display = getDisplay();
        if (display != null && display.getDisplayId() == id && display.getRotation() != rotation)
            refresh();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed,l,t,r,b);
        if (strip == null || strip.getVisibility() == GONE) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) strip.getLayoutParams();
        int span = wide ? getWidth() : getHeight();
        int length = wide ? strip.getWidth() : strip.getHeight();
        int near = wide ? lp.leftMargin : lp.topMargin;
        int far = wide ? lp.rightMargin : lp.bottomMargin;
        int start = geometry.start(span, length, reversed ? far : near, reversed ? near : far,
                wide, detected, prefs.position());
        if (reversed) start = span - length - start;
        if (wide) strip.offsetLeftAndRight(start - strip.getLeft());
        else strip.offsetTopAndBottom(start - strip.getTop());
    }

    void refresh() {
        if (disposed || closing || getDisplay() == null) return;
        if (torch != null) torch.release();
        if (strip != null) {
            cancelStripAnimation();
            removeView(strip);
        }
        clearPrompt();
        Configuration cfg = getResources().getConfiguration();
        rotation = getDisplay().getRotation();
        wide = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        reversed = wide && rotation == Surface.ROTATION_270;
        bottom = wide && (reversed != prefs.left());
        night = (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        strip = row(wide);
        strip.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        List<Item> items = prefs.items(reversed);
        int available = wide ? cfg.screenWidthDp : cfg.screenHeightDp;
        geometry = new MenuGeometry(cfg.smallestScreenWidthDp, getResources().getDisplayMetrics().density,
                available, items.size(), Item.groupCount(items));
        MenuGeometry g = geometry;
        LinearLayout box = null;
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            boolean emergency = item == Item.EMERGENCY;
            if (box == null || emergency) {
                box = row(wide);
                styleBox(box, emergency);
                if (!preview) box.setAlpha(0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
                if (strip.getChildCount() > 0) {
                    if (wide) lp.leftMargin = g.groupGap;
                    else lp.topMargin = g.groupGap;
                }
                strip.addView(box, lp);
            }
            boolean last = emergency || i + 1 == items.size() || items.get(i + 1) == Item.EMERGENCY;
            MenuGeometry.Key bounds = g.key(wide, box.getChildCount() == 0, last);
            box.addView(key(item, bounds), bounds.width, bounds.height);
            if (emergency) box = null;
        }
        FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        pos.gravity = wide ? Gravity.LEFT | (bottom ? Gravity.BOTTOM : Gravity.TOP)
                           : (prefs.left() ? Gravity.LEFT : Gravity.RIGHT) | Gravity.TOP;
        pos.setMargins(dp(4),dp(4),dp(4),dp(4));
        if (!preview) strip.setVisibility(INVISIBLE);
        addView(strip, pos);
        requestApplyInsets();
        if (preview) return;
        strip.addOnLayoutChangeListener(new OnLayoutChangeListener() {
            public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob) {
                v.removeOnLayoutChangeListener(this);
                if (closing || disposed) return;
                v.setTranslationX(offsetX());
                v.setTranslationY(offsetY());
                v.setVisibility(VISIBLE);
                animateStrip(true, enter);
            }
        });
        if (items.isEmpty()) {
            ask("表示するボタンがありません", "設定でボタンを選んでください。");
            choice("設定を開く", this::settings);
        }
    }

    private void cancelStripAnimation() {
        strip.animate().cancel();
        for (int i = 0; i < strip.getChildCount(); i++) strip.getChildAt(i).animate().cancel();
    }

    private void animateStrip(boolean opening, android.animation.TimeInterpolator curve) {
        // Fading the whole strip creates a bounded layer that crops the groups' shadows.
        strip.animate().translationX(opening ? 0 : offsetX()).translationY(opening ? 0 : offsetY())
                .setDuration(300).setInterpolator(curve);
        for (int i = 0; i < strip.getChildCount(); i++) {
            strip.getChildAt(i).animate().alpha(opening ? 1 : 0).setDuration(300).setInterpolator(curve);
        }
    }

    private float offsetX() { return wide ? 0 : geometry.cell * (prefs.left() ? -0.5f : 0.5f); }
    private float offsetY() {
        return wide ? geometry.cell * (bottom ? 0.5f : -0.5f) : 0;
    }
    private LinearLayout row(boolean horizontal) {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        layout.setClipChildren(false);
        return layout;
    }
    private void styleBox(View box, boolean emergency) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(night ? (emergency ? 0xff202124 : 0xff3c4043)
                          : (emergency ? 0xfff5f5f5 : 0xfff1f3f4));
        bg.setCornerRadius(radius);
        box.setBackground(bg);
        box.setClipToOutline(true);
        box.setElevation(dp(9));
    }
    private int foreground() { return night ? 0xffe8eaed : 0xff5f6368; }
    private LinearLayout key(Item item, MenuGeometry.Key bounds) {
        int color = item == Item.EMERGENCY ? (night ? 0xfff28b82 : 0xffc5221f) : foreground();
        LinearLayout key = row(false);
        MenuGeometry g = geometry;
        key.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        key.setBackground(new RippleDrawable(ColorStateList.valueOf(
                night ? 0x33ffffff : 0x22000000), null, new ColorDrawable(Color.WHITE)));
        key.setPadding(bounds.left, bounds.top, bounds.right, bounds.bottom);
        if (!preview) bindActions(key, item);
        ImageView image = new ImageView(getContext());
        image.setImageResource(icons.drawable(item, false));
        image.setImageTintList(ColorStateList.valueOf(color));
        key.addView(image,g.icon,g.icon);
        TextView label = new TextView(getContext());
        label.setText(item.label);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(color);
        label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,12);
        label.setPadding(0,g.gap,0,0);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
        label.setMarqueeRepeatLimit(-1);
        label.setSelected(true);
        key.addView(label, wide ? Math.min(g.cell, g.step) : g.cell, WRAP_CONTENT);
        if (!preview && item == Item.LIGHT) torch = new Torch(getContext(), on -> {
            image.setImageResource(icons.drawable(item, on));
            label.setText(on ? "ライトを消す" : item.label);
        });
        return key;
    }

    private void bindActions(View key, Item item) {
        key.setFocusable(true);
        if (item.requiresRoot()) key.setFilterTouchesWhenObscured(true);
        key.setOnClickListener(v -> choose(item));
        if (item == Item.BUGREPORT) key.setOnLongClickListener(v -> {
            if (!closing && !disposed) requestBugReport(true);
            return true;
        });
        if (item == Item.RESTART) key.setOnLongClickListener(v -> {
            if (!closing) {
                ask("再起動の方法", "端末によっては利用できない場合があります。");
                for (RootPower.Mode mode : new RootPower.Mode[]{RootPower.Mode.SAFE, RootPower.Mode.BOOT})
                    choice(mode.title, () -> requestPower(mode));
            }
            return true;
        });
    }

    private void choose(Item item) {
        if (closing || disposed) return;
        switch (item) {
            case OFF: requestPower(RootPower.Mode.OFF); return;
            case RESTART: requestPower(RootPower.Mode.REBOOT); return;
            case LOCKDOWN: closeIfUnlocked(() -> RootPower.lockdown(getContext())); return;
            case BUGREPORT: requestBugReport(false); return;
            case EMERGENCY: openEmergencyDialer(); return;
            case LIGHT:
                if (torch.toggle() && !prefs.keepOpenAfterTorch()) close(null);
                return;
            default:
                Actions service = Actions.active;
                if (service == null) {
                    ask(item.label, getResources().getString(R.string.details)
                            + "\n\nユーザー補助で TenPowerMenu をオンにしてください。");
                    choice("設定を開く", () -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
                } else {
                    boolean capture = item == Item.SCREENSHOT;
                    int delay = capture && SystemBars.hasHiddenBar(this, prefs.hideBars())
                            ? CAPTURE_AFTER_BARS_MS : ACTION_DELAY_MS;
                    close(() -> service.runAction(capture), delay);
                }
        }
    }

    private void requestPower(RootPower.Mode mode) {
        if (!prefs.confirmPower()) {
            executePower(mode);
            return;
        }
        String text = mode == RootPower.Mode.OFF ? "端末の電源を切りますか？" : "端末を再起動しますか？";
        if (mode == RootPower.Mode.SAFE) text = "次の起動時は追加したアプリが無効になります。";
        if (mode == RootPower.Mode.BOOT) text = "Android を終了してブートローダーを開きます。通常の起動には端末側での操作が必要です。";
        ask(mode.title, text);
        choice("実行", () -> executePower(mode));
    }

    private void executePower(RootPower.Mode mode) {
        closeIfUnlocked(() -> RootPower.execute(getContext(), mode));
    }

    private void requestBugReport(boolean full) {
        closeIfUnlocked(() -> RootPower.requestBugReport(getContext(), full));
    }

    private void closeIfUnlocked(Runnable action) {
        KeyguardManager keyguard = getContext().getSystemService(KeyguardManager.class);
        if (keyguard == null || keyguard.isDeviceLocked()) {
            Toast.makeText(getContext(), "ロックを解除してください", Toast.LENGTH_SHORT).show();
            return;
        }
        close(action);
    }

    private void clearPrompt() {
        if (prompt != null) removeView(prompt);
        prompt = null;
        if (strip != null) strip.setVisibility(VISIBLE);
    }
    private void ask(String title, String message) {
        clearPrompt();
        strip.setVisibility(GONE);
        prompt = new ScrollView(getContext());
        styleBox(prompt, false);
        LinearLayout list = row(false);
        list.setPadding(dp(16),dp(16),dp(16),dp(8));
        prompt.addView(list);
        for (String text : new String[]{title, message}) {
            TextView line = new TextView(getContext());
            line.setText(text);
            line.setTextColor(foreground());
            line.setTextSize(text.equals(title) ? 19 : 15);
            line.setPadding(dp(4),0,dp(4),dp(12));
            list.addView(line);
        }
        int width = Math.min(340,getResources().getConfiguration().screenWidthDp - 32);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(width), WRAP_CONTENT, Gravity.CENTER);
        lp.setMargins(0,dp(32),0,dp(32));
        addView(prompt,lp);
        choice("キャンセル", this::back);
    }
    private void choice(String title, Runnable run) {
        LinearLayout list = (LinearLayout) prompt.getChildAt(0);
        Button b = new Button(getContext(), null, android.R.attr.borderlessButtonStyle);
        b.setText(title);
        b.setTextColor(night ? 0xff8ab4f8 : 0xff185abc);
        b.setFilterTouchesWhenObscured(true);
        b.setOnClickListener(v -> { if (!closing && !disposed) run.run(); });
        list.addView(b, list.getChildCount() == 2 ? 2 : list.getChildCount() - 1);
    }
    private void settings() {
        if (getContext() instanceof Options) close(null);
        else open(new Intent(getContext(), Options.class));
    }
    private void openEmergencyDialer() {
        // Match SystemUI's power-menu entry type. No number, URI or call action.
        for (String target : new String[]{"com.google.android.apps.safetyhub", "com.android.phone"}) {
            Intent dialer = new Intent("android.intent.action.DIAL_EMERGENCY")
                    .setPackage(target)
                    .addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("com.android.phone.EmergencyDialer.extra.ENTRY_TYPE", 2);
            if (tryOpen(dialer)) return;
        }
        open(new Intent(Intent.ACTION_DIAL));
    }

    private boolean tryOpen(Intent intent) {
        try {
            getContext().startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
        dismiss.run();
        return true;
    }
    private void open(Intent intent) {
        if (!tryOpen(intent)) {
            Toast.makeText(getContext(),"対応するアプリがありません", Toast.LENGTH_SHORT).show();
        }
    }
    void back() {
        if (closing || disposed) return;
        // Back can arrive before the attached panel gets its first traversal.
        if (strip == null) {
            closing = true;
            dismiss.run();
        } else if (prompt != null && strip.getChildCount() > 0) clearPrompt();
        else close(null);
    }
    private void close(Runnable action) {
        close(action, ACTION_DELAY_MS);
    }
    private void close(Runnable action, int delayMs) {
        if (closing || disposed) return;
        closing = true;
        // Freeze the outgoing button. The next panel subscribes to the current torch state.
        if (torch != null) torch.release();
        if (prompt != null) prompt.animate().alpha(0).setDuration(200);
        animateStrip(false, MenuGeometry::exit);
        shade.animate().alpha(0).setDuration(300).setInterpolator(MenuGeometry::exit).withEndAction(() -> {
            if (disposed) return;
            dismiss.run();
            if (action != null) main.postDelayed(action, delayMs);
        });
    }
}
