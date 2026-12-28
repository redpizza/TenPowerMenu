package app.tenpowermenu;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

final class RootPower {
    enum Mode {
        OFF("電源を切る", "shutdown"), REBOOT("再起動", "reboot"),
        SAFE("セーフモードで再起動", null), BOOT("ブートローダーで再起動", "reboot bootloader");

        final String title, args;
        Mode(String title, String args) { this.title = title; this.args = args; }
    }

    // No intent extras or preference strings are accepted as command arguments.
    static void check(Consumer<Boolean> result) {
        new Thread(() -> {
            boolean granted = false;
            try {
                Process p = new ProcessBuilder("su", "-c", "/system/bin/id -u").start();
                if (p.waitFor(30, TimeUnit.SECONDS)) {
                    try (BufferedReader out = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                        granted = p.exitValue() == 0 && "0".equals(out.readLine());
                    }
                } else p.destroyForcibly();
            } catch (Exception ignored) {}
            boolean ok = granted;
            new Handler(Looper.getMainLooper()).post(() -> result.accept(ok));
        }, "root-check").start();
    }

    static void execute(Context context, Mode mode) {
        Context app = context.getApplicationContext();
        Preferences prefs = new Preferences(app);
        if (!prefs.root()) return;
        new Thread(() -> {
            String command;
            if (mode == Mode.SAFE) {
                // Ask Android to perform its safe-mode checks. Never write persistent boot flags.
                String apk = app.getPackageCodePath().replace("'", "'\\''");
                command = "CLASSPATH='" + apk + "' /system/bin/app_process /system/bin "
                        + SafeRestart.class.getName();
            } else {
                command = "/system/bin/svc power " + mode.args;
            }
            // Check the UID in this same su request. Never prompt for a second grant on failure.
            boolean granted = false;
            try {
                Process p = new ProcessBuilder("su", "-c",
                        "[ \"$(/system/bin/id -u)\" = 0 ] || exit 1; echo authorized; exec "
                        + (mode == Mode.SAFE ? "/system/bin/env " : "") + command).start();
                try (BufferedReader out = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    granted = "authorized".equals(out.readLine());
                    while (out.readLine() != null) { /* drain svc output */ }
                }
                // svc waits for shutdown. Returning while Android is still running indicates failure.
                p.waitFor();
            } catch (Exception ignored) {}
            boolean authorized = granted;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!authorized) prefs.root(false);
                Toast.makeText(app, authorized ? "この端末では操作を完了できませんでした"
                        : "Root 権限を利用できないため通常モードに戻しました", Toast.LENGTH_LONG).show();
            });
        }, "power-request").start();
    }
}
