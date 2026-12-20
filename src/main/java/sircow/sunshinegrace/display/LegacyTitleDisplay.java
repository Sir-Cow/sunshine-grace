package sircow.sunshinegrace.display;

import org.bukkit.entity.Player;

public final class LegacyTitleDisplay implements SunshineGraceDisplay {
    @Override
    public void update(Player player, String text, float progress) {
        player.sendTitle(text, "");
    }

    @Override
    public void hide(Player player) {
        player.sendTitle("", "");
    }
}
