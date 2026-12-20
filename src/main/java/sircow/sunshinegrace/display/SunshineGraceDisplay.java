package sircow.sunshinegrace.display;

import org.bukkit.entity.Player;

public interface SunshineGraceDisplay {
    void update(Player player, String text, float progress);

    void hide(Player player);
}
