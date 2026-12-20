package sircow.sunshinegrace.event;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Creature;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.projectiles.ProjectileSource;
import sircow.sunshinegrace.Constants;
import sircow.sunshinegrace.config.ConfigManager;
import sircow.sunshinegrace.data.PlayerDataStore;
import sircow.sunshinegrace.display.SunshineGraceDisplay;
import sircow.sunshinegrace.display.SunshineGraceDisplays;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class SunshineGraceEvents implements Listener {
    public static final String POSITION_ACTION_BAR = "actionbar";
    public static final String POSITION_BOSS_BAR = "bossbar";

    private static final int DISPLAY_INTERVAL_TICKS = 20;

    private final PlayerDataStore store;
    private final Map<UUID, Integer> grace = new LinkedHashMap<>();
    private final Map<UUID, SunshineGraceDisplay> displays = new LinkedHashMap<>();

    public SunshineGraceEvents(JavaPlugin plugin) {
        this.store = new PlayerDataStore(plugin.getDataFolder().toPath());
    }

    public void tick() {
        Iterator<Map.Entry<UUID, Integer>> entries = grace.entrySet().iterator();

        while (entries.hasNext()) {
            Map.Entry<UUID, Integer> entry = entries.next();
            int remaining = entry.getValue() - 1;
            Player player = Bukkit.getPlayer(entry.getKey());
            PlayerDataStore.Entry data = store.get(entry.getKey());

            if (data != null) data.graceRemaining = Math.max(remaining, 0);

            if (remaining <= 0) {
                entries.remove();

                if (player != null) hideDisplay(player);
                continue;
            }

            entry.setValue(remaining);

            if (remaining % DISPLAY_INTERVAL_TICKS == 0 && player != null) {
                updateDisplay(player, remaining);
            }
        }
    }

    public void restoreGrace(Player player) {
        PlayerDataStore.Entry data = store.get(player.getUniqueId());

        if (data == null || data.graceRemaining <= 0) return;

        grace.put(player.getUniqueId(), data.graceRemaining);
        updateDisplay(player, data.graceRemaining);
    }

    public void setGrace(Player player, int ticks) {
        if (ticks <= 0) {
            removeGrace(player);
            return;
        }

        grace.put(player.getUniqueId(), ticks);
        store.getOrCreate(player.getUniqueId()).graceRemaining = ticks;
        store.save();
        updateDisplay(player, ticks);
    }

    public String getPosition(Player player) {
        PlayerDataStore.Entry data = store.get(player.getUniqueId());
        String stored = data == null ? null : data.position;

        if (POSITION_BOSS_BAR.equals(stored) && SunshineGraceDisplays.isBossBarSupported()) return POSITION_BOSS_BAR;

        return POSITION_ACTION_BAR;
    }

    public void setPosition(Player player, String newPosition) {
        store.getOrCreate(player.getUniqueId()).position = newPosition;
        store.save();

        Integer remaining = grace.get(player.getUniqueId());

        hideDisplay(player);

        if (remaining != null) updateDisplay(player, remaining);
    }

    public void hideBossBars() {
        for (Map.Entry<UUID, SunshineGraceDisplay> entry : displays.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());

            if (player != null) entry.getValue().hide(player);
        }

        displays.clear();
        store.save();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        restoreGrace(player);

        PlayerDataStore.Entry data = store.getOrCreate(player.getUniqueId());

        if (data.hasJoinedBefore) return;

        data.hasJoinedBefore = true;
        store.save();

        if (ConfigManager.getServer().enableFirstJoinEffect) setGrace(player, ConfigManager.getServer().duration);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Integer remaining = grace.remove(player.getUniqueId());

        hideDisplay(player);

        PlayerDataStore.Entry data = store.get(player.getUniqueId());

        if (data != null && remaining != null) data.graceRemaining = remaining;

        store.save();
    }

    @EventHandler
    public void onEntityTarget(EntityTargetEvent event) {
        if (!(event.getEntity() instanceof Creature)) return;

        Object target = event.getTarget();

        if (!(target instanceof Player)) return;

        Player player = (Player) target;

        if (!grace.containsKey(player.getUniqueId())) return;
        if (player.getLocation().getY() >= ConfigManager.getServer().minimumYValue) event.setCancelled(true);
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Monster)) return;
        if (!ConfigManager.getServer().enableAttackingMonsterRemovesEffect) return;
        if (!(event instanceof EntityDamageByEntityEvent)) return;

        Player player = attacker(((EntityDamageByEntityEvent) event).getDamager());

        if (player == null) return;
        if (!grace.containsKey(player.getUniqueId())) return;
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;

        removeGrace(player);
    }

    private static Player attacker(Entity damager) {
        if (damager instanceof Projectile) {
            ProjectileSource shooter = ((Projectile) damager).getShooter();

            return shooter instanceof Player ? (Player) shooter : null;
        }

        if (damager instanceof TNTPrimed) {
            Entity source = ((TNTPrimed) damager).getSource();

            return source instanceof Player ? (Player) source : null;
        }

        return damager instanceof Player ? (Player) damager : null;
    }

    private void removeGrace(Player player) {
        grace.remove(player.getUniqueId());

        PlayerDataStore.Entry data = store.get(player.getUniqueId());

        if (data != null) data.graceRemaining = 0;

        store.save();
        hideDisplay(player);
    }

    private void updateDisplay(Player player, int remainingTicks) {
        UUID id = player.getUniqueId();
        SunshineGraceDisplay display = displays.get(id);

        if (display == null) {
            display = SunshineGraceDisplays.create(getPosition(player));
            displays.put(id, display);
        }

        display.update(player, displayText(remainingTicks), progress(remainingTicks));
    }

    private void hideDisplay(Player player) {
        SunshineGraceDisplay display = displays.remove(player.getUniqueId());

        if (display != null) display.hide(player);
    }

    private float progress(int remainingTicks) {
        float value = (float) remainingTicks / ConfigManager.getServer().duration;

        if (value < 0.0F) return 0.0F;
        if (value > 1.0F) return 1.0F;

        return value;
    }

    private String displayText(int remainingTicks) {
        int totalSeconds = (remainingTicks + 19) / 20;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;

        return String.format(Locale.ROOT, "%s: %d:%02d", Constants.MOD_NAME, minutes, seconds);
    }
}
