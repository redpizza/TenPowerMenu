package app.tenpowermenu;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class Menu extends Activity {
    private static final String[] NAMES = {"電源を切る", "再起動", "スクリーンショット", "緊急通報"};
    private static final int[] ICONS = {
        R.drawable.ic_power_settings_new, R.drawable.ic_restart_alt,
        R.drawable.ic_screenshot, R.drawable.ic_emergency
    };
    private FrameLayout shade;
    private LinearLayout strip;
    private boolean wide, bottom, night, closing;

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    public void onCreate(Bundle state) {
        super.onCreate(state);
        Configuration cfg = getResources().getConfiguration();
        wide = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        bottom = getWindowManager().getDefaultDisplay().getRotation() == Surface.ROTATION_270;
        night = (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        shade = new FrameLayout(this);
        shade.setBackgroundColor(0x73000000);
        shade.setOnClickListener(v -> close(null));
        strip = row();
        group(0, 3);
        group(3, 4);
        FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(-2,-2);
        pos.gravity = wide ? Gravity.CENTER_HORIZONTAL | (bottom ? Gravity.BOTTOM : Gravity.TOP)
                           : Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        pos.setMargins(dp(4),dp(4),dp(4),dp(4));
        shade.addView(strip,pos);
        setContentView(shade);
        shade.setAlpha(0);
        strip.setTranslationX(wide ? 0 : dp(46));
        strip.setTranslationY(wide ? dp(bottom ? 46 : -46) : 0);
        shade.animate().alpha(1).setDuration(300);
        strip.animate().translationX(0).translationY(0).setDuration(300);
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        layout.setClipChildren(false);
        return layout;
    }

    private void group(int first, int end) {
        boolean emergency = first == 3;
        LinearLayout box = row();
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(night ? 0xff303134 : emergency ? 0xfff5f5f5 : 0xfff1f3f4);
        bg.setCornerRadius(dp(12));
        box.setBackground(bg);
        box.setClipToOutline(true);
        box.setElevation(dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2,-2);
        if (emergency) {
            if (wide) lp.leftMargin = dp(4);
            else lp.topMargin = dp(4);
        }
        strip.addView(box,lp);
        Configuration cfg = getResources().getConfiguration();
        int size = Math.min(92, ((wide ? cfg.screenWidthDp : cfg.screenHeightDp) - 60)/4);
        for (int i=first; i<end; i++) {
            final int index = i;
            int color = emergency ? (night ? 0xfff28b82 : 0xffc5221f)
                                  : (night ? 0xffe8eaed : 0xff5f6368);
            LinearLayout key = new LinearLayout(this);
            key.setOrientation(LinearLayout.VERTICAL);
            key.setGravity(Gravity.CENTER);
            key.setBackground(new RippleDrawable(ColorStateList.valueOf(
                    night ? 0x33ffffff : 0x22000000),null,new ColorDrawable(Color.WHITE)));
            key.setFocusable(true);
            key.setOnClickListener(v -> choose(index));
            ImageView icon = new ImageView(this);
            icon.setImageResource(ICONS[i]);
            icon.setImageTintList(ColorStateList.valueOf(color));
            key.addView(icon,dp(24),dp(24));
            TextView label = new TextView(this);
            label.setText(NAMES[i]);
            label.setGravity(Gravity.CENTER);
            label.setTextColor(color);
            label.setTextSize(12);
            label.setPadding(dp(4),dp(10),dp(4),0);
            label.setIncludeFontPadding(false);
            key.addView(label);
            box.addView(key,dp(wide ? size : 100),dp(wide ? 92 : size));
        }
    }

    private void choose(int index) {
        if (closing) return;
        if (index == 3) {
            open(new Intent(Intent.ACTION_DIAL));
            return;
        }
        Actions service = Actions.active;
        if (service == null) {
            new AlertDialog.Builder(this).setTitle(NAMES[index])
                .setMessage(getString(app.tenpowermenu.R.string.details)
                    + "\n\nユーザー補助で TenPowerMenu をオンにしてから、もう一度アプリを開いてください。電源オフと再起動は標準メニューで選び直します。")
                .setNegativeButton("キャンセル",null)
                .setPositiveButton("設定を開く",(d,w) ->
                    open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).show();
        } else {
            close(() -> service.runAction(index == 2));
        }
    }

    private void open(Intent intent) {
        try { startActivity(intent); finish(); }
        catch (ActivityNotFoundException e) {
            Toast.makeText(this,"対応するアプリがありません",Toast.LENGTH_SHORT).show();
        }
    }

    public void onBackPressed() { close(null); }

    private void close(Runnable action) {
        if (closing) return;
        closing = true;
        strip.animate().translationX(wide ? 0 : dp(46))
            .translationY(wide ? dp(bottom ? 46 : -46) : 0).setDuration(300);
        shade.animate().alpha(0).setDuration(300).withEndAction(() -> {
            if (isFinishing() || isDestroyed()) return;
            finish();
            overridePendingTransition(0,0);
            if (action != null) new Handler(Looper.getMainLooper()).postDelayed(action,180);
        });
    }

    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) finish();
    }
}
