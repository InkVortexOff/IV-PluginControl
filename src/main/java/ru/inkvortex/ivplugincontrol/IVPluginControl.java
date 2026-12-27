package ru.inkvortex.ivplugincontrol;

import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;
import ru.inkvortex.ivplugincontrol.commands.IVCommand;
import ru.inkvortex.ivplugincontrol.core.ModuleManager;
import ru.inkvortex.ivplugincontrol.diagnostics.DiagnosticsEngine;
import ru.inkvortex.ivplugincontrol.logging.IVLogger;
import ru.inkvortex.ivplugincontrol.monitor.MonitorService;
import ru.inkvortex.ivplugincontrol.registry.PluginRegistry;
import ru.inkvortex.ivplugincontrol.storage.StorageManager;
import ru.inkvortex.ivplugincontrol.web.WebServer;
import ru.inkvortex.ivplugincontrol.api.IVPluginControlAPI;

public final class IVPluginControl extends JavaPlugin {
    private static IVPluginControl instance;
    private IVLogger ivLogger; private PluginRegistry registry; private DiagnosticsEngine diagnostics;
    private StorageManager storage; private ModuleManager modules; private MonitorService monitor; private WebServer web;
    private IVPluginControlAPI api;
    @Override public void onEnable() {
        instance=this; saveDefaultConfig(); saveResourceIfMissing("modules.yml"); saveResourceIfMissing("messages.yml");
        ivLogger=new IVLogger(this); registry=new PluginRegistry(this); diagnostics=new DiagnosticsEngine(this,registry);
        storage=new StorageManager(this); modules=new ModuleManager(this); storage.open(); registry.refresh(); for(ru.inkvortex.ivplugincontrol.registry.PluginEntry entry:registry.getEntries())storage.recordState(entry.getName(),entry.getState().name()); modules.load();
        monitor=new MonitorService(this); monitor.start(); api=new IVPluginControlAPI(this);
        IVCommand command=new IVCommand(this); getCommand("ivpc").setExecutor(command); getCommand("ivpc").setTabCompleter(command);
        if(getConfig().getBoolean("web.enabled",true)){web=new WebServer(this);web.start();}
        ivLogger.info("IV-PluginControl v"+getDescription().getVersion()+" initialized.");
    }
    @Override public void onDisable(){if(web!=null)web.stop();if(monitor!=null)monitor.stop();if(storage!=null)storage.close();if(ivLogger!=null)ivLogger.info("IV-PluginControl stopped.");instance=null;}
    private void saveResourceIfMissing(String n){if(!getDataFolder().exists())getDataFolder().mkdirs();if(!new java.io.File(getDataFolder(),n).exists())saveResource(n,false);}
    public static IVPluginControl getInstance(){return instance;} public static IVPluginControlAPI getAPI(){return instance==null?null:instance.api;}
    public PluginRegistry getRegistry(){return registry;} public DiagnosticsEngine getDiagnostics(){return diagnostics;} public StorageManager getStorage(){return storage;} public ModuleManager getModules(){return modules;} public MonitorService getMonitor(){return monitor;} public WebServer getWeb(){return web;}
    public String prefix(){return ChatColor.translateAlternateColorCodes('&',getConfig().getString("settings.prefix","&8[&bIV&8] &7"));}
}
