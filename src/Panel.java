package app.tenpowermenu;

import android.app.KeyguardManager;
import android.content.*;
import android.content.res.*;
import android.graphics.Color;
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
    private final Runnable dismiss;
    private final Preferences prefs;
    private final DisplayManager displays;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final View shade;
    private LinearLayout strip;
    private ScrollView prompt;
    private Torch torch;
    private int rotation = -1;
    private boolean wide, bottom, night, closing, disposed;

    Panel(Context context, Runnable dismiss) {
        super(context);
        this.dismiss = dismiss;
        prefs = new Preferences(context);
        displays = context.getSystemService(DisplayManager.class);
        shade = new View(context);
        shade.setBackgroundColor(0x73000000);
        shade.setAlpha(0);
        shade.setOnClickListener(v -> back());
        shade.setOnLongClickListener(v -> {
            if (prompt == null) settings();
            return true;
        });
        addView(shade, MATCH_PARENT, MATCH_PARENT);
        setOnApplyWindowInsetsListener((v, insets) -> {
            if (strip != null) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) strip.getLayoutParams();
                lp.setMargins(dp(4) + insets.getSystemWindowInsetLeft(),
                        dp(4) + insets.getSystemWindowInsetTop(),
                        dp(4) + insets.getSystemWindowInsetRight(),
                        dp(4) + insets.getSystemWindowInsetBottom());
                strip.setLayoutParams(lp);
            }
            return insets;
        });
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        displays.registerDisplayListener(this, main);
        refresh();
        shade.animate().alpha(1).setDuration(300);
    }
    @Override protected void onDetachedFromWindow() {
        dispose();
        super.onDetachedFromWindow();
    }
    void dispose() {
        disposed = true;
        displays.unregisterDisplayListener(this);
        if (torch != null) torch.release();
        shade.animate().cancel();
        if (strip != null) strip.animate().cancel();
    }
    public void onDisplayAdded(int id) {}
    public void onDisplayRemoved(int id) {}
    public void onDisplayChanged(int id) {
        Display display = getDisplay();
        if (display != null && display.getDisplayId() == id && display.getRotation() != rotation)
            refresh();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    void refresh() {
        if (disposed || closing || getDisplay() == null) return;
        if (torch != null) torch.release();
        if (strip != null) removeView(strip);
        clearPrompt();
        Configuration cfg = getResources().getConfiguration();
        rotation = getDisplay().getRotation();
        wide = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        bottom = wide && rotation == Surface.ROTATION_270;
        night = (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        strip = row(wide);
        strip.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        List<Item> items = prefs.items(bottom);
        int available = wide ? cfg.screenWidthDp : cfg.screenHeightDp;
        int size = Math.min(92, Math.max(48, (available - 80) / Math.max(1, items.size())));
        LinearLayout box = null;
        for (Item item : items) {
            boolean emergency = item == Item.EMERGENCY;
            if (box == null || emergency) {
                box = row(wide);
                styleBox(box, emergency);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
                if (strip.getChildCount() > 0) {
                    if (wide) lp.leftMargin = dp(4);
                    else lp.topMargin = dp(4);
                }
                strip.addView(box, lp);
            }
            box.addView(key(item), dp(wide ? size : 100), dp(wide ? 92 : size));
            if (emergency) box = null;
        }
        FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        pos.gravity = wide ? Gravity.CENTER_HORIZONTAL | (bottom ? Gravity.BOTTOM : Gravity.TOP)
                           : Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        pos.setMargins(dp(4),dp(4),dp(4),dp(4));
        strip.setVisibility(INVISIBLE);
        addView(strip, pos);
        requestApplyInsets();
        strip.addOnLayoutChangeListener(new OnLayoutChangeListener() {
            public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob) {
                v.removeOnLayoutChangeListener(this);
                if (closing || disposed) return;
                v.setTranslationX(offsetX());
                v.setTranslationY(offsetY());
                v.setVisibility(VISIBLE);
                v.animate().translationX(0).translationY(0).setDuration(300)
                        .setInterpolator(new PathInterpolator(0.2f,0,0,1));
            }
        });
        if (items.isEmpty()) {
            ask("表示するボタンがありません", "設定でボタンを選んでください。");
            choice("設定を開く", this::settings);
        }
    }

    private float offsetX() { return wide ? 0 : getWidth() - strip.getLeft() + dp(14); }
    private float offsetY() {
        return !wide ? 0 : bottom ? getHeight() - strip.getTop() + dp(14) : -strip.getBottom() - dp(14);
    }
    private LinearLayout row(boolean horizontal) {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        layout.setClipChildren(false);
        return layout;
    }
    private void styleBox(View box, boolean emergency) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(night ? 0xff303134 : emergency ? 0xfff5f5f5 : 0xfff1f3f4);
        bg.setCornerRadius(dp(12));
        box.setBackground(bg);
        box.setClipToOutline(true);
        box.setElevation(dp(9));
    }
    private int icon(Item item) {
        switch (item) {
            case POWER: return R.drawable.ic_settings_power;
            case RESTART: return R.drawable.ic_restart_alt;
            case SCREENSHOT: return R.drawable.ic_screenshot;
            case LIGHT: return R.drawable.ic_flashlight_on;
            case EMERGENCY: return R.drawable.ic_emergency;
            default: return R.drawable.ic_power_settings_new;
        }
    }
    private int foreground() { return night ? 0xffe8eaed : 0xff5f6368; }
    private LinearLayout key(Item item) {
        int color = item == Item.EMERGENCY ? (night ? 0xfff28b82 : 0xffc5221f) : foreground();
        LinearLayout key = row(false);
        key.setGravity(Gravity.CENTER);
        key.setBackground(new RippleDrawable(ColorStateList.valueOf(
                night ? 0x33ffffff : 0x22000000), null, new ColorDrawable(Color.WHITE)));
        key.setFocusable(true);
        key.setOnClickListener(v -> choose(item));
        if (item == Item.RESTART) key.setOnLongClickListener(v -> {
            if (!closing) {
                ask("再起動の方法", "端末によっては利用できない場合があります。");
                for (RootPower.Mode mode : new RootPower.Mode[]{RootPower.Mode.SAFE, RootPower.Mode.BOOT})
                    choice(mode.title, () -> confirm(mode));
            }
            return true;
        });
        ImageView image = new ImageView(getContext());
        image.setImageResource(icon(item));
        image.setImageTintList(ColorStateList.valueOf(color));
        key.addView(image,dp(24),dp(24));
        TextView label = new TextView(getContext());
        label.setText(item.label);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(color);
        label.setTextSize(12);
        label.setPadding(dp(4),dp(10),dp(4),0);
        label.setIncludeFontPadding(false);
        key.addView(label);
        if (item == Item.LIGHT) torch = new Torch(getContext(), on -> {
            image.setImageTintList(ColorStateList.valueOf(on ? (night ? 0xffffd54f : 0xffb06000) : color));
            label.setText(on ? "ライトを消す" : item.label);
        });
        return key;
    }

    private void choose(Item item) {
        if (closing || disposed) return;
        switch (item) {
            case OFF: confirm(RootPower.Mode.OFF); return;
            case RESTART: confirm(RootPower.Mode.REBOOT); return;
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
                } else close(() -> service.runAction(item == Item.SCREENSHOT));
        }
    }

    private void confirm(RootPower.Mode mode) {
        String text = mode == RootPower.Mode.OFF ? "端末の電源を切りますか？" : "端末を再起動しますか？";
        if (mode == RootPower.Mode.SAFE) text = "次の起動時は追加したアプリが無効になります。";
        if (mode == RootPower.Mode.BOOT) text = "Android を終了してブートローダーを開きます。通常の起動には端末側での操作が必要です。";
        ask(mode.title, text);
        choice("実行", () -> {
            if (getContext().getSystemService(KeyguardManager.class).isDeviceLocked()) {
                Toast.makeText(getContext(), "ロックを解除してください", Toast.LENGTH_SHORT).show();
                return;
            }
            close(() -> RootPower.execute(getContext(), mode));
        });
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
    private void settings() { open(new Intent(getContext(), Options.class)); }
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
        if (prompt != null && strip.getChildCount() > 0) clearPrompt();
        else close(null);
    }
    private void close(Runnable action) {
        if (closing || disposed) return;
        closing = true;
        // Freeze the outgoing button. The next panel subscribes to the current torch state.
        if (torch != null) torch.release();
        if (prompt != null) prompt.animate().alpha(0).setDuration(200);
        strip.animate().translationX(offsetX()).translationY(offsetY()).setDuration(300)
                .setInterpolator(new PathInterpolator(0.4f,0,1,1));
        shade.animate().alpha(0).setDuration(300).withEndAction(() -> {
            if (disposed) return;
            dismiss.run();
            if (action != null) main.postDelayed(action,180);
        });
    }
}
