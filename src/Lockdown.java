package app.tenpowermenu;

import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.os.UserHandle;
import java.lang.reflect.Method;

/** Run via app_process. Resolve all required interfaces before changing any lock state. */
public final class Lockdown {
    private static Object service(String name, Class<?> type) throws Exception {
        Object binder = Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, name);
        if (binder == null) throw new IllegalStateException(name);
        return Class.forName(type.getName() + "$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, binder);
    }

    public static void main(String[] args) throws Exception {
        boolean check = args.length == 1 && "--check".equals(args[0]);
        if (!check && (Process.myUid() != 0 || args.length != 1 || !"--lock".equals(args[0])))
            throw new SecurityException();

        Class<?> locks = Class.forName("com.android.internal.widget.ILockSettings");
        Class<?> windows = Class.forName("android.view.IWindowManager");
        Object settings = service("lock_settings", locks);
        Object window = service("window", windows);
        Method require = locks.getMethod("requireStrongAuth", int.class, int.class);
        Method lockNow = windows.getMethod("lockNow", Bundle.class);
        int reason = Class.forName("com.android.internal.widget.LockPatternUtils$StrongAuthTracker")
                .getField("STRONG_AUTH_REQUIRED_AFTER_USER_LOCKDOWN").getInt(null);
        int all = UserHandle.class.getField("USER_ALL").getInt(null);
        int user = (int) Class.forName("android.app.ActivityManager").getMethod("getCurrentUser").invoke(null);
        Class<?> users = Class.forName("android.os.IUserManager");
        int[] profiles = (int[]) users.getMethod("getProfileIds", int.class, boolean.class)
                .invoke(service("user", users), user, true);
        Class<?> trust = Class.forName("android.app.trust.ITrustManager");
        Method lockProfile = trust.getMethod("setDeviceLockedForUser", int.class, boolean.class);
        Object manager = service("trust", trust);
        if (check) {
            System.out.println("Lockdown interfaces available");
            return;
        }
        require.invoke(settings, reason, all);
        lockNow.invoke(window, (Object) null);
        for (int id : profiles) {
            if (id != user) lockProfile.invoke(manager, id, true);
        }
    }
}
