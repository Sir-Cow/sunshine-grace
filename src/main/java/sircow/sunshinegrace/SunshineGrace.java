package sircow.sunshinegrace;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import sircow.sunshinegrace.command.SunshineGraceCommand;
import sircow.sunshinegrace.config.ConfigManager;
import sircow.sunshinegrace.event.SunshineGraceEvents;
import sircow.sunshinegrace.help.SunshineGraceHelpTopic;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;

public final class SunshineGrace extends JavaPlugin {
    private SunshineGraceEvents events;

    @Override
    public void onEnable() {
        ConfigManager.loadServer(getDataFolder().toPath());

        events = new SunshineGraceEvents(this);
        Bukkit.getPluginManager().registerEvents(events, this);

        SunshineGraceCommand command = new SunshineGraceCommand(events, getDataFolder().toPath());
        PluginCommand pluginCommand = Objects.requireNonNull(getCommand("sunshinegrace"));
        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(command);

        Bukkit.getHelpMap().addTopic(new SunshineGraceHelpTopic(pluginCommand));

        removeNamespacedAlias();

        for (Player player : Bukkit.getOnlinePlayers()) {
            events.restoreGrace(player);
        }

        Bukkit.getScheduler().runTaskTimer(this, events::tick, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (events != null) events.hideBossBars();
    }

    private static void removeNamespacedAlias() {
        try {
            Object commandMap = Bukkit.class.getMethod("getCommandMap").invoke(null);

            if (!(commandMap instanceof CommandMap)) return;

            Method getKnownCommands = commandMap.getClass().getMethod("getKnownCommands");
            Object knownCommands = getKnownCommands.invoke(commandMap);

            if (knownCommands instanceof Map<?, ?>) {
                ((Map<?, ?>) knownCommands).remove(Constants.MOD_ID + ":sunshinegrace");
            }
        }
        catch (ReflectiveOperationException exception) {
            Constants.LOG.fine("Command map not available, keeping the namespaced command alias: " + exception.getMessage());
        }
    }
}
