package com.example.pvptoggle;

import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.*;

public final class PvPCommand implements CommandExecutor, TabCompleter {
    private final PvPTogglePlugin plugin;
    private final PvPManager pvpManager;

    public PvPCommand(PvPTogglePlugin plugin, PvPManager pvpManager) {
        this.plugin = plugin;
        this.pvpManager = pvpManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("pvptoggle.admin")) {
                sender.sendMessage(pvpManager.formatMessage("no-permission", Map.of()));
                return true;
            }
            plugin.reloadConfig();
            sender.sendMessage(pvpManager.formatMessage("reloaded", Map.of()));
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage(pvpManager.formatMessage("only-players", Map.of()));
            return true;
        }
        if (!p.hasPermission("pvptoggle.use")) {
            pvpManager.sendMessage(p, "no-permission", Map.of());
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            pvpManager.sendMessage(p, pvpManager.isPvPEnabled(p.getUniqueId()) ? "status-enabled" : "status-disabled", Map.of());
            int left = pvpManager.getRemainingCombatSeconds(p.getUniqueId());
            if (left > 0) pvpManager.sendMessage(p, "status-combat", Map.of("%seconds%", String.valueOf(left)));
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "enable", "on" -> {
                if (pvpManager.isPvPEnabled(p.getUniqueId())) pvpManager.sendMessage(p, "pvp-already-enabled", Map.of());
                else { pvpManager.setPvPEnabled(p.getUniqueId(), true); pvpManager.sendMessage(p, "pvp-enabled", Map.of()); }
            }
            case "disable", "off" -> {
                if (!pvpManager.isPvPEnabled(p.getUniqueId())) { pvpManager.sendMessage(p, "pvp-already-disabled", Map.of()); return true; }
                int left = pvpManager.getRemainingCombatSeconds(p.getUniqueId());
                if (left > 0) { pvpManager.sendMessage(p, "cannot-disable-in-combat", Map.of("%seconds%", String.valueOf(left))); return true; }
                pvpManager.setPvPEnabled(p.getUniqueId(), false);
                pvpManager.sendMessage(p, "pvp-disabled", Map.of());
            }
            default -> pvpManager.sendMessage(p, "usage", Map.of());
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length != 1) return List.of();
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> opts = new ArrayList<>(List.of("enable", "disable", "status"));
        if (sender.hasPermission("pvptoggle.admin")) opts.add("reload");
        opts.removeIf(o -> !o.startsWith(prefix));
        return opts;
    }
}
