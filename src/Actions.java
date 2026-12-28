package app.tenpowermenu;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public final class Actions extends AccessibilityService {
    static Actions active;
    protected void onServiceConnected() { active = this; }
    public void onDestroy() {
        if (active == this) active = null;
        super.onDestroy();
    }
    public void onAccessibilityEvent(AccessibilityEvent event) {}
    public void onInterrupt() {}

    void runAction(boolean capture) {
        if (active != this || !performGlobalAction(capture ?
                GLOBAL_ACTION_TAKE_SCREENSHOT : GLOBAL_ACTION_POWER_DIALOG)) {
            Toast.makeText(this, "端末で操作を実行できませんでした", Toast.LENGTH_SHORT).show();
        }
    }
}
