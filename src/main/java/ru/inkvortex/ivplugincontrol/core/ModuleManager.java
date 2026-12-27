package ru.inkvortex.ivplugincontrol.core;

import ru.inkvortex.ivplugincontrol.IVPluginControl;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.util.*;

public final class ModuleManager {
    private final IVPluginControl plugin;
    private final Set<String> loaded=new LinkedHashSet<String>();
    private static final List<String> MODULES=Arrays.asList("registry","inspector","task-monitor","diagnostics","monitor","security","lifecycle-control","storage","api","web","profiler","backup","dependency-graph","event-trace","alert");
    public ModuleManager(IVPluginControl plugin){this.plugin=plugin;}
    public void load(){loaded.clear();File file=new File(plugin.getDataFolder(),"modules.yml");YamlConfiguration cfg=YamlConfiguration.loadConfiguration(file);for(String name:MODULES)if(cfg.getBoolean("modules."+name,true))loaded.add(name);}
    public Set<String> getLoaded(){return Collections.unmodifiableSet(loaded);}
    public boolean isLoaded(String name){return loaded.contains(name);}
}
