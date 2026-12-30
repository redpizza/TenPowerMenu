package app.tenpowermenu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.List;

public final class Options extends Activity {
    // This action is available on some devices but has no public SDK constant.
    private static final String POWER_MENU_SETTINGS = "android.settings.ACTION_POWER_MENU_SETTINGS";
    private Preferences prefs;
    private LinearLayout rows;
    private LinearLayout buttonRows;
    private ScrollView scroll;
    private RootCheck rootCheck;
    private Panel positionPreview;
    private Panel testMenu;
    private Runnable unregisterBack;

    private void showTestMenu(android.view.View owner) {
        if (testMenu != null || positionPreview != null) return;
        Panel panel = new Panel(this, this::hideTestMenu);
        if (!MenuHost.attachPanel(getWindowManager(), panel, owner, false)) {
            toast("メニューを表示できませんでした");
            return;
        }
        testMenu = panel;
        // The attached panel leaves focus and system bar control with this activity.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            android.window.OnBackInvokedCallback back = panel::back;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, back);
            unregisterBack = () -> getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(back);
        }
    }

    private void hideTestMenu() {
        if (testMenu == null) return;
        if (unregisterBack != null) unregisterBack.run();
        unregisterBack = null;
        getWindowManager().removeViewImmediate(testMenu);
        testMenu = null;
    }

    @Override public void onBackPressed() {
        if (testMenu != null) testMenu.back();
        else super.onBackPressed();
    }

    private void hidePositionPreview() {
        if (positionPreview == null) return;
        getWindowManager().removeViewImmediate(positionPreview);
        positionPreview = null;
    }

    @Override protected void onPause() {
        hidePositionPreview();
        hideTestMenu();
        super.onPause();
    }

    @Override public Object onRetainNonConfigurationInstance() {
        if (rootCheck != null) rootCheck.detach();
        return rootCheck;
    }

    @Override protected void onDestroy() {
        if (rootCheck != null) rootCheck.detach();
        super.onDestroy();
    }

    private void finishRootCheck(boolean ok) {
        boolean lockdown = rootCheck.lockdown;
        rootCheck = null;
        if (isDestroyed() || isFinishing()) return;
        if (lockdown) {
            boolean available = ok && prefs.root() && prefs.secure();
            prefs.enable(Item.LOCKDOWN, available);
            if (!available) toast("ロックダウンに必要な機能を確認できませんでした");
            render();
            return;
        }
        prefs.root(ok);
        if (!ok) toast("Root 権限を確認できませんでした");
        render();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Preferences(this);
        scroll = new ScrollView(this);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setPadding(dp(20), dp(8), dp(20), dp(24));
        scroll.addView(rows);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        Button preview = new Button(this);
        preview.setText("メニューを試す");
        preview.setOnClickListener(this::showTestMenu);
        LinearLayout.LayoutParams footer = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footer.setMargins(dp(20), dp(6), dp(20), dp(8));
        page.addView(preview, footer);
        setContentView(page);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        rootCheck = (RootCheck) getLastNonConfigurationInstance();
        render();
        if (rootCheck != null) rootCheck.attach(this::finishRootCheck);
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
            catch (ActivityNotFoundException | SecurityException e) {
                if (POWER_MENU_SETTINGS.equals(action)) showPowerSettingsHelp();
                else toast("端末の設定から開いてください");
            }
        });
        rows.addView(b);
    }

    private void showPowerSettingsHelp() {
        new AlertDialog.Builder(this)
                .setTitle("電源ボタン長押しの設定")
                .setMessage("この端末では設定画面を直接開けません。端末の設定で「電源ボタン」や「サイドキー」を検索し、長押しの動作に「デジタル アシスタント」を選んでください。機種によっては変更できません。")
                .setPositiveButton("端末の設定を開く", (dialog, which) -> {
                    try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                    catch (ActivityNotFoundException | SecurityException e) { toast("端末の設定を開けませんでした"); }
                })
                .setNegativeButton("閉じる", null)
                .show();
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }

    private void positionControls() {
        MenuGeometry.Position detected = DeviceStyle.position(this);
        android.graphics.Point size = new android.graphics.Point();
        getWindowManager().getDefaultDisplay().getRealSize(size);
        int span = Math.max(size.x, size.y);
        Configuration cfg = getResources().getConfiguration();
        List<Item> items = prefs.items(false);
        MenuGeometry geometry = new MenuGeometry(cfg.smallestScreenWidthDp,
                getResources().getDisplayMetrics().density, Math.max(cfg.screenWidthDp, cfg.screenHeightDp),
                items.size(), Item.groupCount(items));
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
                if (positionPreview != null) positionPreview.requestLayout();
                update.run();
            }
            public void onStartTrackingTouch(SeekBar bar) {
                if (testMenu != null || positionPreview != null || prefs.items(false).isEmpty()) return;
                Panel panel = Panel.positionPreview(Options.this);
                if (MenuHost.attachPanel(getWindowManager(), panel, bar, true)) positionPreview = panel;
            }
            public void onStopTrackingTouch(SeekBar bar) { hidePositionPreview(); }
        });
        automatic.setOnCheckedChangeListener((button, on) -> {
            if (on) slider.setProgress(initial);
            prefs.position(on ? -1 : slider.getProgress());
            update.run();
        });
        update.run();
        toggle("縦画面で左側に表示", prefs.left())
                .setOnCheckedChangeListener((button, on) -> prefs.left(on));
        toggle("端末標準の角丸を使う", prefs.systemRadius())
                .setOnCheckedChangeListener((button, on) -> prefs.systemRadius(on));
        iconControls();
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
        ButtonDrag drag = new ButtonDrag(buttonRows, scroll, (from, to) -> {
            prefs.move(items, from, to);
            renderButtons();
            buttonRows.getChildAt(to).announceForAccessibility(items.get(from).label + "、" + (to + 1) + "番目");
        });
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
            if (item == Item.LOCKDOWN && rootCheck != null) {
                s.setText("ロックダウンを確認中…");
                s.setEnabled(false);
            }
            s.setOnCheckedChangeListener((button, on) -> {
                if (item == Item.LOCKDOWN && on) {
                    rootCheck = new RootCheck(true);
                    rootCheck.attach(this::finishRootCheck);
                    render();
                    RootPower.checkLockdown(this, rootCheck::complete);
                } else prefs.enable(item, on);
            });
            row.addView(s, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            ImageButton handle = new ImageButton(this, null, android.R.attr.borderlessButtonStyle);
            handle.setImageResource(R.drawable.ic_drag_handle);
            handle.setImageTintList(s.getTextColors());
            handle.setPadding(0, 0, 0, 0);
            handle.setContentDescription(item.label + "の並べ替え");
            handle.setOnTouchListener(drag);
            handle.setOnClickListener(drag);
            row.addView(handle, dp(48), dp(48));
            buttonRows.addView(row);
        }
    }

    private void render() {
        hidePositionPreview();
        rows.removeAllViews();
        note("呼び出し方法", true);
        note("1. 既定のデジタル アシスタントに TenPowerMenu を選びます。", false);
        link("アシスタントの設定", Settings.ACTION_VOICE_INPUT_SETTINGS);
        note("2. 電源ボタンを長押ししたときの動作に「デジタル アシスタント」を選びます。", false);
        link("電源ボタン長押しの設定", POWER_MENU_SETTINGS);
        note("「電源メニュー」や「画面の保存」を使う場合は、端末の「ユーザー補助」で TenPowerMenu を有効にしてください。", false);
        link("ユーザー補助の設定", Settings.ACTION_ACCESSIBILITY_SETTINGS);
        toggle("背景を長押しして設定を開く", prefs.longPressSettings())
                .setOnCheckedChangeListener((button, on) -> prefs.longPressSettings(on));
        note("オフにする前に、端末の「設定」→「アプリ」→「TenPowerMenu」→「アプリ内のその他の設定」から設定を開けることを確認してください。", false);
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
        boolean checking = rootCheck != null;
        Switch root = toggle(checking && !rootCheck.lockdown ? "Root 権限を確認中…" : "Root 権限を使う", prefs.root());
        root.setEnabled(!checking);
        root.setOnCheckedChangeListener((button, on) -> {
            if (!on) {
                prefs.root(false);
                render();
                return;
            }
            rootCheck = new RootCheck();
            rootCheck.attach(this::finishRootCheck);
            render();
            RootPower.check(rootCheck::complete);
        });
        if (prefs.root()) {
            toggle("電源操作の前に確認する", prefs.confirmPower())
                    .setOnCheckedChangeListener((button, on) -> prefs.confirmPower(on));
            note("「再起動」を長押しすると、セーフモードとブートローダーを選べます。確認をオフにすると、電源オフも各種再起動も選んだ時点で実行します。", false);
        } else {
            note("通常は端末標準の電源メニューを開きます。Root をオンにすると su に許可を求めます。", false);
        }
        note("表示するボタン", true);
        note("右のつまみを上下にドラッグして並べ替えます。タップすると1つずつ移動できます。", false);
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
            if (prefs.secure()) {
                note("「ロックダウン」を押すと確認なしで端末をロックします。次の解除には PIN、パターン、パスワードのいずれかが必要です。", false);
            }
            note("「バグレポート」はタップで通常のレポート、長押しで完全なレポートを作成します。端末のログなどが含まれるため、共有先にご注意ください。", false);
        }
        note("緊急通報は緊急ダイヤルを開きます。非対応の端末では通常のダイヤルを開きます。自動発信はしません。", false);
    }
}
