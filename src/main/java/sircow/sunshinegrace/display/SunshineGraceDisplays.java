package sircow.sunshinegrace.display;

import sircow.sunshinegrace.Constants;

import java.util.logging.Level;

public final class SunshineGraceDisplays {
    private static final String MODERN_DISPLAY = "sircow.sunshinegrace.compat.SunshineGraceDisplayModern";
    private static final String CHAT_MESSAGE_TYPE = "net.md_5.bungee.api.ChatMessageType";
    private static final boolean BOSS_BAR_PRESENT = isClassPresent("org.bukkit.boss.BossBar");
    private static final boolean MODERN_PRESENT = BOSS_BAR_PRESENT && isClassPresent(CHAT_MESSAGE_TYPE);

    private SunshineGraceDisplays() {}

    public static boolean isBossBarSupported() {
        return BOSS_BAR_PRESENT;
    }

    public static SunshineGraceDisplay create(String position) {
        if (isModernAvailable()) {
            try {
                Class<?> type = Class.forName(MODERN_DISPLAY);

                return (SunshineGraceDisplay) type.getMethod("create", String.class).invoke(null, position);
            }
            catch (ReflectiveOperationException exception) {
                Constants.LOG.log(Level.WARNING, "Couldn't create modern display, falling back to legacy display", exception);
            }
        }

        return new LegacyActionBarDisplay();
    }

    private static boolean isModernAvailable() {
        return MODERN_PRESENT;
    }

    private static boolean isClassPresent(String name) {
        try {
            Class.forName(name);
            return true;
        }
        catch (ClassNotFoundException exception) {
            return false;
        }
    }
}
