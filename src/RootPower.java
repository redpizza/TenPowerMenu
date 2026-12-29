package app.tenpowermenu;

import android.app.KeyguardManager;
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
            command = helper(context, SafeRestart.class);
        } else {
            command = "/system/bin/svc power " + mode.args;
        }
        run(context, command, null, null);
    }

    static void requestBugReport(Context context, boolean full) {
        run(context, full ? "/system/bin/am bug-report" : "/system/bin/am bug-report --progress", Item.BUGREPORT, null);
    }

    private static String helper(Context context, Class<?> type) {
        String apk = context.getApplicationContext().getPackageCodePath().replace("'", "'\\''");
        return "/system/bin/env CLASSPATH='" + apk + "' /system/bin/app_process /system/bin " + type.getName();
    }

    static void checkLockdown(Context context, Consumer<Boolean> result) {
        run(context, helper(context, Lockdown.class) + " --check", Item.LOCKDOWN, result);
    }

    static void lockdown(Context context) {
        run(context, helper(context, Lockdown.class) + " --lock", Item.LOCKDOWN, null);
    }

    private static void run(Context context, String command, Item item, Consumer<Boolean> probe) {
        Context app = context.getApplicationContext();
        Preferences prefs = new Preferences(app);
        KeyguardManager keyguard = app.getSystemService(KeyguardManager.class);
        new Thread(() -> {
            RootCommand.Result result = RootCommand.run(command,
                    () -> prefs.root() && (item == null || probe != null || prefs.enabled(item))
                            && (item != Item.LOCKDOWN || prefs.secure())
                            && keyguard != null && !keyguard.isDeviceLocked(),
                    script -> new ProcessBuilder("su", "-c", script).redirectErrorStream(true).start());
            if (probe != null) {
                new Handler(Looper.getMainLooper()).post(() -> probe.accept(result == RootCommand.Result.COMPLETED));
                return;
            }
            // Only svc normally waits for shutdown.
            if (result == RootCommand.Result.COMPLETED && item != null) return;
            new Handler(Looper.getMainLooper()).post(() -> {
                String message = item == Item.LOCKDOWN
                        ? "ロックダウンを完了できませんでした。端末のロック状態を確認してください"
                        : "この端末では操作を完了できませんでした";
                if (result == RootCommand.Result.DENIED) {
                    prefs.root(false);
                    message = "Root 権限を利用できないため通常モードに戻しました";
                } else if (result == RootCommand.Result.CANCELLED) {
                    message = "操作をキャンセルしました";
                }
                Toast.makeText(app, message, Toast.LENGTH_LONG).show();
            });
        }, item == Item.LOCKDOWN ? "lockdown-request" : "power-request").start();
    }
}
