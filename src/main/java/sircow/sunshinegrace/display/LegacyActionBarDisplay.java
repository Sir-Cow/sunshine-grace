package sircow.sunshinegrace.display;

import org.bukkit.entity.Player;
import sircow.sunshinegrace.Constants;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Level;

public final class LegacyActionBarDisplay implements SunshineGraceDisplay {
    private static final byte ACTION_BAR_POSITION = 2;
    private static final LegacyTitleDisplay TITLE_FALLBACK = new LegacyTitleDisplay();

    private static boolean resolved, available, warned;
    private static Method getHandle;
    private static Field playerConnection;
    private static Method sendPacket;
    private static Constructor<?> chatPacket, textComponent;

    @Override
    public void update(Player player, String text, float progress) {
        if (!send(player, text)) TITLE_FALLBACK.update(player, text, progress);
    }

    @Override
    public void hide(Player player) {
        if (!send(player, "")) TITLE_FALLBACK.hide(player);
    }

    private static boolean send(Player player, String text) {
        if (!resolve(player)) return false;

        try {
            Object connection = playerConnection.get(getHandle.invoke(player));
            Object component = textComponent.newInstance(text);

            sendPacket.invoke(connection, chatPacket.newInstance(component, ACTION_BAR_POSITION));
            return true;
        }
        catch (ReflectiveOperationException exception) {
            available = false;
            warnOnce("Couldn't send action bar message, falling back to the title display", exception);
            return false;
        }
    }

    private static boolean resolve(Player player) {
        if (resolved) return available;
        resolved = true;

        try {
            String className = player.getClass().getName();
            int marker = className.indexOf("craftbukkit.");

            if (marker == -1) throw new IllegalStateException("Not a CraftBukkit player: " + className);

            String version = className.substring(marker + "craftbukkit.".length());
            String nms = "net.minecraft.server." + version.substring(0, version.indexOf('.')) + ".";

            Class<?> entityPlayer = Class.forName(nms + "EntityPlayer");
            Class<?> connectionType = Class.forName(nms + "PlayerConnection");
            Class<?> componentType = Class.forName(nms + "IChatBaseComponent");

            getHandle = player.getClass().getMethod("getHandle");
            playerConnection = entityPlayer.getField("playerConnection");
            sendPacket = connectionType.getMethod("sendPacket", Class.forName(nms + "Packet"));
            chatPacket = Class.forName(nms + "PacketPlayOutChat").getConstructor(componentType, byte.class);
            textComponent = Class.forName(nms + "ChatComponentText").getConstructor(String.class);
            available = true;
        }
        catch (ReflectiveOperationException | RuntimeException exception) {
            warnOnce("Action bar is not available on this server, falling back to the title display", exception);
        }

        return available;
    }

    private static void warnOnce(String message, Exception exception) {
        if (warned) return;

        warned = true;
        Constants.LOG.log(Level.WARNING, message, exception);
    }
}
