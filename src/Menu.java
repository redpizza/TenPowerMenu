package app.tenpowermenu;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;

public final class Menu extends Activity {
    private Panel panel;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0);
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
        }
        overridePendingTransition(0, 0);
        SystemBars.apply(getWindow());
        panel = new Panel(this, () -> {
            finish();
            overridePendingTransition(0, 0);
        });
        setContentView(panel);
    }

    @Override public void onBackPressed() { panel.back(); }

    @Override protected void onStop() {
        super.onStop();
        panel.dispose();
        if (!isChangingConfigurations()) finish();
    }
}
