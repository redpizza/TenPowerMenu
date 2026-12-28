package app.tenpowermenu;

import android.os.IBinder;
import android.os.Process;

// Invoked only by the root process. Unsupported platform versions fail closed.
public final class SafeRestart {
    public static void main(String[] args) throws Exception {
        if (Process.myUid() != 0) throw new SecurityException();
        Object binder = Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "power");
        Object power = Class.forName("android.os.IPowerManager$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, binder);
        Class.forName("android.os.IPowerManager")
                .getMethod("rebootSafeMode", boolean.class, boolean.class)
                .invoke(power, false, true);
    }
}
