package app.tenpowermenu;

import android.content.Context;
import android.hardware.camera2.*;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.util.function.Consumer;

final class Torch extends CameraManager.TorchCallback {
    private final CameraManager camera;
    private final Context context;
    private final Consumer<Boolean> changed;
    private String id;
    private Boolean on;
    private boolean registered;

    Torch(Context context, Consumer<Boolean> changed) {
        this.context = context;
        this.changed = changed;
        camera = context.getSystemService(CameraManager.class);
        try {
            for (String candidate : camera.getCameraIdList()) {
                CameraCharacteristics c = camera.getCameraCharacteristics(candidate);
                if (Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))
                        && Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK)
                            .equals(c.get(CameraCharacteristics.LENS_FACING))) {
                    id = candidate;
                    camera.registerTorchCallback(this, new Handler(Looper.getMainLooper()));
                    registered = true;
                    break;
                }
            }
        } catch (CameraAccessException | RuntimeException ignored) {}
    }

    @Override public void onTorchModeChanged(String cameraId, boolean enabled) {
        if (registered && cameraId.equals(id)) {
            on = enabled;
            changed.accept(enabled);
        }
    }
    @Override public void onTorchModeUnavailable(String cameraId) {
        if (registered && cameraId.equals(id)) {
            on = null;
            changed.accept(false);
        }
    }
    boolean toggle() {
        if (on != null) {
            try {
                camera.setTorchMode(id, !on);
                return true;
            } catch (CameraAccessException | RuntimeException ignored) {}
        }
        Toast.makeText(context, "現在ライトを使用できません", Toast.LENGTH_SHORT).show();
        return false;
    }
    void release() {
        if (registered) camera.unregisterTorchCallback(this);
        registered = false;
    }
}
