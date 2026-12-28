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
        String command;
        if (mode == Mode.SAFE) {
            // Ask Android to perform its safe-mode checks. Never write persistent boot flags.
            String apk = context.getApplicationContext().getPackageCodePath().replace("'", "'\\''");
            command = "/system/bin/env CLASSPATH='" + apk + "' /system/bin/app_process /system/bin "
                    + SafeRestart.class.getName();
        } else {
            command = "/system/bin/svc power " + mode.args;
        }
        run(context, command, false);
    }

    static void requestBugReport(Context context, boolean full) {
        run(context, full ? "/system/bin/am bug-report" : "/system/bin/am bug-report --progress", true);
    }

    private static void run(Context context, String command, boolean report) {
        Context app = context.getApplicationContext();
        Preferences prefs = new Preferences(app);
        if (!prefs.root() || (report && !prefs.enabled(Item.BUGREPORT))) return;
        new Thread(() -> {
            // Check the UID in this same su request. Never prompt for a second grant on failure.
            boolean granted = false;
            try {
                Process p = new ProcessBuilder("su", "-c",
                        "[ \"$(/system/bin/id -u)\" = 0 ] || exit 1; echo authorized; exec " + command)
                        .redirectErrorStream(true).start();
                try (BufferedReader out = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String line;
                    while ((line = out.readLine()) != null) {
                        if ("authorized".equals(line)) granted = true;
                    }
                }
                // am returns after accepting a report. svc normally waits for shutdown.
                if (p.waitFor() == 0 && granted && report) return;
            } catch (Exception ignored) {}
            boolean authorized = granted;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!authorized) prefs.root(false);
                Toast.makeText(app, authorized ? "この端末では操作を完了できませんでした"
                        : "Root 権限を利用できないため通常モードに戻しました", Toast.LENGTH_LONG).show();
            });
        }, report ? "bug-report-request" : "power-request").start();
    }
}
