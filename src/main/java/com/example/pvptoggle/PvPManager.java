package com.example.pvptoggle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;

public final class PvPManager {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private final PvPTogglePlugin plugin;
    private final Set<UUID> pvpEnabled = new HashSet<>();
    private final Map<UUID, Long> combatExpiryMillis = new HashMap<>();

    public PvPManager(PvPTogglePlugin plugin) { this.plugin = plugin; }
    public boolean isPvPEnabled(UUID id) { return pvpEnabled.contains(id); }
    public void setPvPEnabled(UUID id, boolean enabled) { if (enabled) pvpEnabled.add(id); else pvpEnabled.remove(id); }
    public boolean isInCombat(UUID id) { return getRemainingCombatSeconds(id) > 0; }

    public int getRemainingCombatSeconds(UUID id) {
        Long expiry = combatExpiryMillis.get(id);
        if (expiry == null) return 0;
        long left = expiry - System.currentTimeMillis();
        return left <= 0 ? 0 : (int) Math.ceil(left / 1000.0);
    }

    public void tagCombat(Player player) {
        int duration = Math.max(1, plugin.getConfig().getInt("combat-duration-seconds", 20));
        combatExpiryMillis.put(player.getUniqueId(), System.currentTimeMillis() + (duration * 1000L));
        sendCombatActionBar(player, duration);
    }

    public void removeCombat(UUID id) { combatExpiryMillis.remove(id); }
    public void handleQuit(UUID id) {
        combatExpiryMillis.remove(id);
        if (!plugin.getConfig().getBoolean("persist-pvp-state-on-reconnect", false)) pvpEnabled.remove(id);
    }

    public void tickCombatTimers() {
        long now = System.currentTimeMillis();
        Iterator> it = combatExpiryMillis.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> e = it.next();
            long left = e.getValue() - now;
            Player p = Bukkit.getPlayer(e.getKey());
            if (left <= 0) {
                it.remove();
                if (p != null && p.isOnline()) {
                    p.sendActionBar(Component.empty());
                }
            } else if (p != null && p.isOnline()) {
                sendCombatActionBar(p, (int) Math.ceil(left / 1000.0));
            }
        }
    }

    public void sendActionBar(Player p, String key) {
        if (!plugin.getConfig().getBoolean("show-action-bar", true)) return;
        String raw = plugin.getConfig().getString("messages." + key, "&cPvP Disabled");
        p.sendActionBar(LEGACY.deserialize(raw));
    }

    private void sendCombatActionBar(Player p, int seconds) {
        if (!plugin.getConfig().getBoolean("show-action-bar", true)) return;
        String raw = plugin.getConfig().getString("messages.combat-action-bar", "&cCombat: &e%seconds%s");
        p.sendActionBar(LEGACY.deserialize(raw.replace("%seconds%", String.valueOf(seconds))));
    }

    public void sendMessage(Player p, String key, Map<String, String> placeholders) {
        p.sendMessage(formatMessage(key, placeholders));
    }

    public Component formatMessage(String key, Map<String, String> placeholders) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String raw = plugin.getConfig().getString("messages." + key, key);
        for (Map.Entry<String, String> e : placeholders.entrySet()) raw = raw.replace(e.getKey(), e.getValue());
        return LEGACY.deserialize(prefix + raw);
    }

    public void clearAll() { pvpEnabled.clear(); combatExpiryMillis.clear(); }
}
