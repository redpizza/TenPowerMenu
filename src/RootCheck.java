package app.tenpowermenu;

import java.util.function.Consumer;

/** Main-thread handoff of one su result across settings activity recreation. */
final class RootCheck {
    final boolean lockdown;
    RootCheck() { this(false); }
    RootCheck(boolean lockdown) { this.lockdown = lockdown; }

    private Consumer<Boolean> listener;
    private Boolean pending;

    void attach(Consumer<Boolean> listener) {
        this.listener = listener;
        if (pending != null) complete(pending);
    }

    void detach() { listener = null; }

    void complete(boolean granted) {
        if (listener == null) {
            pending = granted;
            return;
        }
        Consumer<Boolean> target = listener;
        listener = null;
        pending = null;
        target.accept(granted);
    }
}
