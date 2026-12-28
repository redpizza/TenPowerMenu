package app.tenpowermenu;

import android.content.res.Configuration;
import android.os.Bundle;
import android.service.voice.VoiceInteractionSession;
import android.service.voice.VoiceInteractionSessionService;
import android.view.Window;
import android.view.WindowManager;

public final class Sessions extends VoiceInteractionSessionService {
    @Override public VoiceInteractionSession onNewSession(Bundle args) {
        return new VoiceInteractionSession(this) {
            private Panel panel;

            @Override public void onShow(Bundle args, int flags) {
                super.onShow(args, flags);
                Window window = getWindow().getWindow();
                // onShow runs before the session window becomes visible.
                if (panel == null) SystemBars.apply(window);
                window.setWindowAnimations(0);
                window.setBackgroundDrawableResource(android.R.color.transparent);
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                panel = new Panel(window.getContext(), this::hide);
                setContentView(panel);
            }

            @Override public void onBackPressed() {
                if (panel != null) panel.back();
                else hide();
            }

            @Override public void onHide() {
                if (panel != null) panel.dispose();
                panel = null;
                super.onHide();
            }

            @Override public void onConfigurationChanged(Configuration cfg) {
                super.onConfigurationChanged(cfg);
                if (panel != null) panel.refresh();
            }
        };
    }
}
