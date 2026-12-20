package sircow.sunshinegrace.compat;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.ComponentBuilder;
import org.bukkit.Bukkit;
import org.bukkit.boss.BossBar;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import sircow.sunshinegrace.display.SunshineGraceDisplay;
import sircow.sunshinegrace.event.SunshineGraceEvents;

public final class SunshineGraceDisplayModern implements SunshineGraceDisplay {
    private final boolean bossBarPosition;
    private BossBar bossBar;

    private SunshineGraceDisplayModern(String position) {
        this.bossBarPosition = SunshineGraceEvents.POSITION_BOSS_BAR.equals(position);
    }

    public static SunshineGraceDisplay create(String position) {
        return new SunshineGraceDisplayModern(position);
    }

    @Override
    public void update(Player player, String text, float progress) {
        if (bossBarPosition) {
            if (bossBar == null) {
                bossBar = Bukkit.createBossBar(text, BarColor.YELLOW, BarStyle.SOLID);
            }

            bossBar.setTitle(text);
            bossBar.setProgress(progress);

            if (!bossBar.getPlayers().contains(player)) bossBar.addPlayer(player);
            return;
        }

        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new ComponentBuilder(text).create());
    }

    @Override
    public void hide(Player player) {
        if (bossBar == null) return;

        bossBar.removePlayer(player);
    }
}
