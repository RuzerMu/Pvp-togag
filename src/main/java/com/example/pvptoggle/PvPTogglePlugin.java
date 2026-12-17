package com.example.pvptoggle;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class PvPTogglePlugin extends JavaPlugin {
    private PvPManager pvpManager;
    private BukkitTask combatTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.pvpManager = new PvPManager(this);
        PvPCommand pvpCommand = new PvPCommand(this, pvpManager);
        PluginCommand command = getCommand("pvp");
        if (command != null) {
            command.setExecutor(pvpCommand);
            command.setTabCompleter(pvpCommand);
        } else {
            getLogger().severe("Command 'pvp' is missing from plugin.yml!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(new PvPListener(this, pvpManager), this);
        this.combatTask = getServer().getScheduler().runTaskTimer(this, pvpManager::tickCombatTimers, 20L, 20L);
        getLogger().info("PvPToggle enabled for Paper 26.2!");
    }

    @Override
    public void onDisable() {
        if (combatTask != null) {
            combatTask.cancel();
            combatTask = null;
        }
        if (pvpManager != null) {
            pvpManager.clearAll();
        }
    }
}
