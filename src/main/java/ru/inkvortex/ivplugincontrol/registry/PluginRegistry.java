package ru.inkvortex.ivplugincontrol.registry;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import ru.inkvortex.ivplugincontrol.IVPluginControl;
import java.util.*;

public final class PluginRegistry {
    private final IVPluginControl plugin;
    private final Map<String, PluginEntry> entries = new TreeMap<String, PluginEntry>(String.CASE_INSENSITIVE_ORDER);
    public PluginRegistry(IVPluginControl plugin) { this.plugin=plugin; }
    public synchronized void refresh() {
        entries.clear();
        Plugin[] all = Bukkit.getPluginManager().getPlugins();
        for (Plugin p : all) {
            PluginDescriptionFile d=p.getDescription();
            List<String> depend=new ArrayList<String>(d.getDepend());
            List<String> soft=new ArrayList<String>(d.getSoftDepend());
            List<String> dependents=new ArrayList<String>();
            for (Plugin other: all) {
                if (other == p) continue;
                if (other.getDescription().getDepend().contains(d.getName())) dependents.add(other.getName());
            }
            String desc=d.getDescription()==null ? "" : d.getDescription();
            entries.put(p.getName().toLowerCase(Locale.ROOT), new PluginEntry(
                d.getName(), d.getVersion(), d.getMain(), desc, d.getAuthors(), depend, soft,
                dependents, p.isEnabled()?PluginState.ENABLED:PluginState.DISABLED));
        }
    }
    public synchronized Collection<PluginEntry> getEntries(){ return Collections.unmodifiableCollection(new ArrayList<PluginEntry>(entries.values())); }
    public synchronized PluginEntry get(String name){ return entries.get(name.toLowerCase(Locale.ROOT)); }
    public Plugin findPlugin(String name) {
        for (Plugin p : Bukkit.getPluginManager().getPlugins()) if (p.getName().equalsIgnoreCase(name)) return p;
        return null;
    }
    public IVPluginControl getPlugin(){return plugin;}
}
