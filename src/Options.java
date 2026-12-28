package app.tenpowermenu;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;

import android.widget.*;

public final class Options extends Activity {
    private Preferences prefs;
    private LinearLayout rows;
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
        Switch s = new Switch(this);
        s.setText(title);
        s.setTextSize(16);
        s.setMinHeight(dp(50));
        s.setChecked(checked);
        rows.addView(s);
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

    private void render() {
        rows.removeAllViews();
        note("呼び出し方法", true);
        note("既定のデジタル アシスタントを TenPowerMenu に変更し、端末側で電源ボタン長押しにアシスタントを割り当てます。音声入力には対応していません。", false);
        link("アシスタントの設定", Settings.ACTION_VOICE_INPUT_SETTINGS);
        note("電源メニューとスクリーンショットには、ユーザー補助で TenPowerMenu を有効にしてください。", false);
        link("ユーザー補助の設定", Settings.ACTION_ACCESSIBILITY_SETTINGS);
        note("画面表示", true);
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
        note(prefs.root() ? "再起動の長押しでセーフモードとブートローダーを選べます。電源操作の前に確認画面を表示します。"
                : "通常は端末標準の電源メニューを開きます。Root をオンにすると su に許可を求めます。", false);
        note("表示するボタン", true);
        for (Item item : Item.visible(prefs.root(), prefs.flash, false, i -> true)) {
            Switch s = toggle(item.label, prefs.enabled(item));
            s.setOnCheckedChangeListener((button, on) -> prefs.enable(item, on));
        }
        note("メニューの背景を長押しすると、この設定を開けます。緊急通報は緊急ダイヤルを開きます。非対応の端末では通常のダイヤルを開きます。自動発信はしません。", false);
    }
}
