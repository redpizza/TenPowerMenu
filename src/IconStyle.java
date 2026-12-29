package app.tenpowermenu;

import static app.tenpowermenu.R.drawable.*;

enum IconStyle {
    FILLED("Filled", ic_settings_power, ic_power_settings_new, ic_restart_alt, ic_lock,
            ic_bug_report, ic_screenshot, ic_flashlight_on, ic_flashlight_off, ic_emergency),
    OUTLINED("Outlined", ic_settings_power_outlined, ic_power_settings_new_outlined,
            ic_restart_alt_outlined, ic_lock_outlined, ic_bug_report_outlined, ic_screenshot_outlined, ic_flashlight_on_outlined,
            ic_flashlight_off_outlined, ic_emergency_outlined),
    ROUNDED("Rounded", ic_settings_power_rounded, ic_power_settings_new_rounded,
            ic_restart_alt_rounded, ic_lock_rounded, ic_bug_report_rounded, ic_screenshot_rounded, ic_flashlight_on_rounded,
            ic_flashlight_off_rounded, ic_emergency_rounded);

    final String label;
    private final int power, off, restart, lockdown, bugReport, screenshot, light, lightOff, emergency;

    IconStyle(String label, int power, int off, int restart, int lockdown, int bugReport, int screenshot,
              int light, int lightOff, int emergency) {
        this.label = label;
        this.power = power;
        this.off = off;
        this.restart = restart;
        this.lockdown = lockdown;
        this.bugReport = bugReport;
        this.screenshot = screenshot;
        this.light = light;
        this.lightOff = lightOff;
        this.emergency = emergency;
    }

    int drawable(Item item, boolean torchOn) {
        switch (item) {
            case POWER: return power;
            case OFF: return off;
            case RESTART: return restart;
            case LOCKDOWN: return lockdown;
            case BUGREPORT: return bugReport;
            case SCREENSHOT: return screenshot;
            case LIGHT: return torchOn ? lightOff : light;
            case EMERGENCY: return emergency;
            default: throw new AssertionError(item);
        }
    }
}
