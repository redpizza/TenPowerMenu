package app.tenpowermenu;

import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.List;

public final class Options extends Activity {
    private Preferences prefs;
    private LinearLayout rows;
    private LinearLayout buttonRows;
    private boolean checking;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Preferences(this);
        ScrollView scroll = new ScrollView(this);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setPadding(dp(20), dp(8), dp(20), dp(24));
        scroll.addView(rows);
        setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        render();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private void note(String text, boolean heading) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(heading ? 18 : 14);
        v.setPadding(0,dp(heading ? 18 : 4),0,dp(8));
        rows.addView(v);
    }

    private Switch toggle(String title, boolean checked) {
        Switch s = makeSwitch(title, checked);
        rows.addView(s);
        return s;
    }

    private Switch makeSwitch(String title, boolean checked) {
        Switch s = new Switch(this);
        s.setText(title);
        s.setTextSize(16);
        s.setMinHeight(dp(50));
        s.setChecked(checked);
        return s;
    }

    private void link(String title, String action) {
        Button b = new Button(this);
        b.setText(title);
        b.setOnClickListener(v -> {
            try { startActivity(new Intent(action)); }
            catch (ActivityNotFoundException e) { toast("端末の設定から開いてください"); }
        });
        rows.addView(b);
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }

    private void positionControls() {
        MenuGeometry.Position detected = DeviceStyle.position(this);
        android.graphics.Point size = new android.graphics.Point();
        getWindowManager().getDefaultDisplay().getRealSize(size);
        int span = Math.max(size.x, size.y);
        MenuGeometry geometry = new MenuGeometry(getResources().getConfiguration().smallestScreenWidthDp,
                getResources().getDisplayMetrics().density);
        boolean found = detected.hasCenter(span);
        int y = found ? detected.center : detected.top(span) + geometry.outer + geometry.firstCenter(false);
        int initial = Math.min(100, Math.round(100f * y / span));
        Switch automatic = toggle("表示位置を自動で決める", prefs.position() < 0);
        TextView value = new TextView(this);
        rows.addView(value);
        SeekBar slider = new SeekBar(this);
        slider.setMax(100);
        slider.setMinHeight(dp(48));
        slider.setContentDescription("縦画面の上端から先頭アイコンまでの位置");
        rows.addView(slider);
        slider.setProgress(automatic.isChecked() ? initial : prefs.position());
        Runnable update = () -> value.setText(automatic.isChecked()
                ? (found ? "電源ボタンの中心   " + detected.center + " px（上から約 " + initial + "%）"
                         : detected.hasPadding(span) ? "純正メニューの上余白   " + detected.padding + " px"
                                 + (detected.cutout > 0 ? " ＋ 切り欠き " + detected.cutout + " px" : "")
                         : "Android 10 の標準位置を使用（330 px）")
                : "先頭アイコンの位置   上から " + slider.getProgress() + "%");
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                automatic.setChecked(false);
                prefs.position(progress);
                update.run();
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
        });
        automatic.setOnCheckedChangeListener((button, on) -> {
            if (on) slider.setProgress(initial);
            prefs.position(on ? -1 : slider.getProgress());
            update.run();
        });
        update.run();
        note("スライダーを動かすと手動に切り替わります。画面からはみ出す場合は内側に寄せます。", false);
        toggle("縦画面で左側に表示", prefs.left())
                .setOnCheckedChangeListener((button, on) -> prefs.left(on));
        toggle("端末標準の角丸を使う", prefs.systemRadius())
                .setOnCheckedChangeListener((button, on) -> prefs.systemRadius(on));
        iconControls();
        Button preview = new Button(this);
        preview.setText("メニューを試す");
        preview.setOnClickListener(v -> startActivity(new Intent(this, Menu.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
        rows.addView(preview);
    }

    private void iconControls() {
        note("アイコンのスタイル", true);
        RadioGroup group = new RadioGroup(this);
        IconStyle selected = prefs.iconStyle();
        for (IconStyle style : IconStyle.values()) {
            RadioButton option = new RadioButton(this);
            option.setId(android.view.View.generateViewId());
            option.setText(style.label);
            option.setTextSize(16);
            option.setMinHeight(dp(48));
            option.setPaddingRelative(dp(8), 0, dp(12), 0);
            option.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    0, 0, style.drawable(Item.LIGHT, false), 0);
            option.setCompoundDrawableTintList(option.getTextColors());
            group.addView(option, RadioGroup.LayoutParams.MATCH_PARENT, RadioGroup.LayoutParams.WRAP_CONTENT);
            if (style == selected) group.check(option.getId());
            option.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    prefs.iconStyle(style);
                    renderButtons();
                }
            });
        }
        rows.addView(group);
    }

    private void renderButtons() {
        buttonRows.removeAllViews();
        List<Item> items = prefs.configurableItems();
        IconStyle style = prefs.iconStyle();
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            Switch s = makeSwitch(item.label, prefs.enabled(item));
            s.setCompoundDrawablesRelativeWithIntrinsicBounds(style.drawable(item, false), 0, 0, 0);
            s.setCompoundDrawablePadding(dp(10));
            s.setCompoundDrawableTintList(item == Item.EMERGENCY
                    ? ColorStateList.valueOf(night ? 0xfff28b82 : 0xffc5221f) : s.getTextColors());
            s.setOnCheckedChangeListener((button, on) -> prefs.enable(item, on));
            row.addView(s, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            addArrow(row, items, i, -1, s.getTextColors());
            addArrow(row, items, i, 1, s.getTextColors());
            buttonRows.addView(row);
        }
    }

    private void addArrow(LinearLayout row, List<Item> items, int index, int direction, ColorStateList tint) {
        Item item = items.get(index);
        int target = index + direction;
        ImageButton arrow = new ImageButton(this, null, android.R.attr.borderlessButtonStyle);
        arrow.setImageResource(R.drawable.ic_keyboard_arrow_up);
        arrow.setImageTintList(tint);
        arrow.setPadding(0, 0, 0, 0);
        if (direction > 0) arrow.setRotation(180);
        arrow.setContentDescription(item.label + (direction < 0 ? "を上へ移動" : "を下へ移動"));
        arrow.setEnabled(target >= 0 && target < items.size());
        if (!arrow.isEnabled()) arrow.setAlpha(0.3f);
        arrow.setOnClickListener(v -> {
            prefs.swap(item, items.get(target));
            renderButtons();
            buttonRows.getChildAt(target).announceForAccessibility(item.label + "、" + (target + 1) + "番目");
        });
        row.addView(arrow, dp(48), dp(48));
    }

    private void render() {
        rows.removeAllViews();
        note("呼び出し方法", true);
        note("既定のデジタル アシスタントを TenPowerMenu に変更し、端末側で電源ボタン長押しにアシスタントを割り当てます。音声入力には対応していません。", false);
        link("アシスタントの設定", Settings.ACTION_VOICE_INPUT_SETTINGS);
        note("電源メニューとスクリーンショットには、ユーザー補助で TenPowerMenu を有効にしてください。", false);
        link("ユーザー補助の設定", Settings.ACTION_ACCESSIBILITY_SETTINGS);
        note("画面表示", true);
        positionControls();
        toggle("メニュー表示中は両方のバーを隠す", prefs.hideBars())
                .setOnCheckedChangeListener((button, on) -> prefs.hideBars(on));
        note("通常は呼び出し前の表示状態に合わせます。ゲーム中にステータスバーやナビゲーションバーが出る場合はオンにしてください。", false);
        if (prefs.flash) {
            note("フラッシュライト", true);
            toggle("ライト操作後もメニューを開いたままにする", prefs.keepOpenAfterTorch())
                    .setOnCheckedChangeListener((button, on) -> prefs.keepOpenAfterTorch(on));
        }
        note("電源操作", true);
        Switch root = toggle(checking ? "Root 権限を確認中…" : "Root 権限を使う", prefs.root());
        root.setEnabled(!checking);
        root.setOnCheckedChangeListener((button, on) -> {
            if (!on) {
                prefs.root(false);
                render();
                return;
            }
            checking = true;
            render();
            RootPower.check(ok -> {
                if (isDestroyed() || isFinishing()) return;
                checking = false;
                prefs.root(ok);
                if (!ok) toast("Root 権限を確認できませんでした");
                render();
            });
        });
        if (prefs.root()) {
            toggle("電源操作の前に確認する", prefs.confirmPower())
                    .setOnCheckedChangeListener((button, on) -> prefs.confirmPower(on));
            note("「再起動」を長押しすると、セーフモードとブートローダーを選べます。確認をオフにすると、電源オフも各種再起動も選んだ時点で実行します。", false);
        } else {
            note("通常は端末標準の電源メニューを開きます。Root をオンにすると su に許可を求めます。", false);
        }
        note("表示するボタン", true);
        note("上下の矢印でボタンの順番を変更できます。", false);
        buttonRows = new LinearLayout(this);
        buttonRows.setOrientation(LinearLayout.VERTICAL);
        rows.addView(buttonRows);
        renderButtons();
        Button reset = new Button(this);
        reset.setText("並び順を初期状態に戻す");
        reset.setOnClickListener(v -> {
            prefs.resetOrder();
            renderButtons();
        });
        rows.addView(reset);
        if (prefs.root()) {
            note("「バグレポート」はタップで通常のレポート、長押しで完全なレポートを作成します。端末のログなどが含まれるため、共有先にご注意ください。", false);
        }
        note("メニューの背景を長押しすると、この設定を開けます。緊急通報は緊急ダイヤルを開きます。非対応の端末では通常のダイヤルを開きます。自動発信はしません。", false);
    }
}
