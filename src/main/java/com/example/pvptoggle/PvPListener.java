package com.example.pvptoggle;

import org.bukkit.Bukkit;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.Map;

public final class PvPListener implements Listener {
    private final PvPTogglePlugin plugin;
    private final PvPManager pvpManager;

    public PvPListener(PvPTogglePlugin plugin, PvPManager pvpManager) {
        this.plugin = plugin;
        this.pvpManager = pvpManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) return;
        if (!pvpManager.isPvPEnabled(attacker.getUniqueId()) || !pvpManager.isPvPEnabled(victim.getUniqueId())) {
            event.setCancelled(true);
            pvpManager.sendActionBar(attacker, "hit-disabled-action-bar");
            return;
        }
        pvpManager.tagCombat(attacker);
        pvpManager.tagCombat(victim);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        pvpManager.removeCombat(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        if (pvpManager.isInCombat(p.getUniqueId()) && plugin.getConfig().getBoolean("combat-log-kill", true)) {
            p.setHealth(0.0);
            Bukkit.broadcast(pvpManager.formatMessage("combat-log-broadcast", Map.of("%player%", p.getName())));
        }
        pvpManager.handleQuit(p.getUniqueId());
    }

    private Player resolveAttacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Player p) return p;
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player p) return p;
        return null;
    }
}
