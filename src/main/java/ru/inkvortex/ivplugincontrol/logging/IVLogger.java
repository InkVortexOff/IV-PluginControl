package ru.inkvortex.ivplugincontrol.logging;

import org.bukkit.plugin.java.JavaPlugin;

public final class IVLogger {
    private final JavaPlugin plugin;
    public IVLogger(JavaPlugin plugin) { this.plugin = plugin; }
    public void info(String message) { plugin.getLogger().info(message); }
    public void warning(String message) { plugin.getLogger().warning(message); }
    public void severe(String message) { plugin.getLogger().severe(message); }
}
