package ru.inkvortex.ivplugincontrol.commands;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.scheduler.BukkitTask;
import ru.inkvortex.ivplugincontrol.IVPluginControl;
import ru.inkvortex.ivplugincontrol.events.PluginControlEvent;
import ru.inkvortex.ivplugincontrol.diagnostics.*;
import ru.inkvortex.ivplugincontrol.monitor.TaskMonitor;
import ru.inkvortex.ivplugincontrol.registry.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class IVCommand implements CommandExecutor, TabCompleter {
    private final IVPluginControl plugin;
    private final TaskMonitor tasks=new TaskMonitor();
    public IVCommand(IVPluginControl plugin){this.plugin=plugin;}
    private void send(CommandSender s,String m){s.sendMessage(plugin.prefix()+ChatColor.translateAlternateColorCodes('&',m));}
    private boolean allowed(CommandSender s,String permission){if(s.hasPermission("ivpc.admin")||s.hasPermission(permission))return true;send(s,"&cAccess denied.");return false;}
    public boolean onCommand(CommandSender s,Command c,String label,String[] a) {
        if(a.length==0){send(s,"&bIV-PluginControl &7v"+plugin.getDescription().getVersion()+" &8| &fInkVortexOff");send(s,"&7Use &b/ivpc help &7for commands.");return true;}
        String sub=a[0].toLowerCase(Locale.ROOT);
        if(sub.equals("help")){help(s);return true;}
        if(sub.equals("list")){if(!allowed(s,"ivpc.inspect"))return true;plugin.getRegistry().refresh();send(s,"&bInstalled plugins: &f"+plugin.getRegistry().getEntries().size());for(PluginEntry e:plugin.getRegistry().getEntries())send(s,(e.getState()==PluginState.ENABLED?"&a● ":"&c● ")+"&f"+e.getName()+" &7"+e.getVersion());return true;}
        if(sub.equals("info")||sub.equals("inspect")||sub.equals("status")) {
            if(!allowed(s,"ivpc.inspect"))return true;if(!need(s,a,2))return true;
            plugin.getRegistry().refresh();PluginEntry e=plugin.getRegistry().get(a[1]);if(e==null){send(s,"&cPlugin not found: "+a[1]);return true;}
            send(s,"&b"+e.getName()+" &7v"+e.getVersion()+" &8| &f"+e.getState());
            send(s,"&7Main: &f"+e.getMain());send(s,"&7Authors: &f"+join(e.getAuthors()));
            send(s,"&7Description: &f"+(e.getDescription().isEmpty()?"-":e.getDescription()));
            if(sub.equals("inspect")){send(s,"&7Hard dependencies: &f"+join(e.getDepend()));send(s,"&7Soft dependencies: &f"+join(e.getSoftDepend()));send(s,"&7Dependents: &f"+join(e.getDependents()));}
            return true;
        }
        if(sub.equals("dependencies")||sub.equals("dependents")) {
            if(!allowed(s,"ivpc.inspect"))return true;if(!need(s,a,2))return true;
            plugin.getRegistry().refresh();PluginEntry e=plugin.getRegistry().get(a[1]);if(e==null){send(s,"&cPlugin not found.");return true;}
            send(s,"&b"+e.getName()+" "+(sub.equals("dependencies")?"dependencies":"dependents")+": &f"+join(sub.equals("dependencies")?e.getDepend():e.getDependents()));return true;
        }
        if(sub.equals("tasks")) {
            if(!allowed(s,"ivpc.monitor"))return true;Plugin target=null;if(a.length>1){target=plugin.getRegistry().findPlugin(a[1]);if(target==null){send(s,"&cPlugin not found.");return true;}}
            List<BukkitTask> list=tasks.getTasks(target);send(s,"&bPending tasks: &f"+list.size());
            for(BukkitTask t:list)send(s,"&7#"+t.getTaskId()+" &f"+t.getOwner().getName()+" &8| &7async="+(!t.isSync()));
            return true;
        }
        if(sub.equals("diagnostics")||sub.equals("errors")) {
            if(!allowed(s,"ivpc.diagnostics"))return true;
            List<DiagnosticResult> results=plugin.getDiagnostics().run();if(a.length>1 && sub.equals("errors")){List<DiagnosticResult> filtered=new ArrayList<DiagnosticResult>();for(DiagnosticResult r:results)if(a[1].equalsIgnoreCase(r.getPlugin()))filtered.add(r);results=filtered;}
            send(s,"&bDiagnostics: &f"+results.size()+" findings");
            for(DiagnosticResult r:results){send(s,"&7["+r.getSeverity()+"] &f"+r.getCode()+" &8- &7"+r.getMessage());plugin.getStorage().record(r.getSeverity().name(),r.getCode(),r.getPlugin(),r.getMessage());}
            return true;
        }
        if(sub.equals("report")){if(!allowed(s,"ivpc.diagnostics"))return true;writeReport(s);return true;}
        if(sub.equals("export")){if(!allowed(s,"ivpc.diagnostics"))return true;File dir=new File(plugin.getDataFolder(),"exports");dir.mkdirs();File file=new File(dir,"events-"+new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date())+".json");plugin.getStorage().exportEventsJson(file);send(s,"&aJSON export saved: &f"+file.getPath());return true;}
        if(sub.equals("modules")){if(!allowed(s,"ivpc.admin"))return true;send(s,"&bLoaded modules: &f"+join(new ArrayList<String>(plugin.getModules().getLoaded())));return true;}
        if(sub.equals("reload")){if(!allowed(s,"ivpc.admin"))return true;plugin.reloadConfig();send(s,"&aConfiguration reloaded. Restart required for module changes.");audit(s,"RELOAD","config");return true;}
        if(sub.equals("disable")){if(!allowed(s,"ivpc.control"))return true;if(!need(s,a,2))return true;disable(s,a[1]);return true;}
        if(sub.equals("enable")){if(!allowed(s,"ivpc.control"))return true;if(!need(s,a,2))return true;enable(s,a[1]);return true;}
        if(sub.equals("reloadconfig")){if(!allowed(s,"ivpc.control"))return true;if(!need(s,a,2))return true;Plugin target=plugin.getRegistry().findPlugin(a[1]);if(!(target instanceof org.bukkit.plugin.java.JavaPlugin)){send(s,"&cPlugin not found or does not expose JavaPlugin configuration.");return true;}try{((org.bukkit.plugin.java.JavaPlugin)target).reloadConfig();audit(s,"RELOAD_CONFIG",target.getName());send(s,"&aConfiguration reloaded for "+target.getName()+". Plugin-specific caches may require a restart.");}catch(Throwable ex){send(s,"&cReload failed: "+ex.getClass().getSimpleName());}return true;}
        send(s,"&cUnknown command. Use /ivpc help.");return true;
    }
    private void enable(CommandSender s,String name){Plugin target=plugin.getRegistry().findPlugin(name);if(target==null){send(s,"&cPlugin not found.");return;}if(target.isEnabled()){send(s,"&ePlugin is already enabled.");return;}for(String dep:target.getDescription().getDepend()){Plugin d=Bukkit.getPluginManager().getPlugin(dep);if(d==null||!d.isEnabled()){send(s,"&cCannot enable: missing or disabled dependency "+dep);return;}}try{Bukkit.getPluginManager().enablePlugin(target);Bukkit.getPluginManager().callEvent(new PluginControlEvent(target.getName(),"ENABLE",s.getName()));plugin.getStorage().recordState(target.getName(),"ENABLED");audit(s,"ENABLE",target.getName());send(s,"&aEnable request completed for "+target.getName()+". Verify plugin state and logs.");}catch(Throwable ex){send(s,"&cEnable failed: "+ex.getClass().getSimpleName());plugin.getLogger().severe("Enable failure for "+name+": "+ex);}}
    private void disable(CommandSender s,String name) {
        if(plugin.getConfig().getBoolean("settings.disable-protect-core",true)&&name.equalsIgnoreCase(plugin.getName())){send(s,"&cCannot disable IV-PluginControl.");return;}
        Plugin target=plugin.getRegistry().findPlugin(name);if(target==null){send(s,"&cPlugin not found.");return;}
        if(!target.isEnabled()){send(s,"&ePlugin is already disabled.");return;}
        List<String> dependents=new ArrayList<String>();
        for(Plugin p:Bukkit.getPluginManager().getPlugins())if(p.isEnabled()&&p.getDescription().getDepend().contains(target.getName()))dependents.add(p.getName());
        if(!dependents.isEmpty()){send(s,"&cRefusing to disable: enabled plugins depend on it: &f"+join(dependents));return;}
        try{Bukkit.getPluginManager().disablePlugin(target);Bukkit.getPluginManager().callEvent(new PluginControlEvent(target.getName(),"DISABLE",s.getName()));plugin.getStorage().recordState(target.getName(),"DISABLED");audit(s,"DISABLE",target.getName());send(s,"&eDisable request completed for "+target.getName()+". Restart recommended before re-enabling.");}
        catch(Throwable ex){send(s,"&cDisable failed: "+ex.getClass().getSimpleName());plugin.getLogger().severe("Disable failure for "+name+": "+ex);}
    }
    private void writeReport(CommandSender s) {
        File dir=new File(plugin.getDataFolder(),plugin.getConfig().getString("settings.report-directory","reports"));if(!dir.exists())dir.mkdirs();
        File file=new File(dir,"report-"+new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date())+".txt");
        try(PrintWriter out=new PrintWriter(new OutputStreamWriter(new FileOutputStream(file),"UTF-8"))){
            out.println("IV-PluginControl diagnostic report");out.println("Author: InkVortexOff");out.println("Server: "+Bukkit.getVersion());out.println();
            plugin.getRegistry().refresh();for(PluginEntry e:plugin.getRegistry().getEntries())out.println(e.getName()+" "+e.getVersion()+" "+e.getState()+" depend="+join(e.getDepend()));
            out.println();for(DiagnosticResult r:plugin.getDiagnostics().run())out.println(r.getSeverity()+" "+r.getCode()+" "+r.getMessage());
            send(s,"&aReport saved: &f"+plugin.getDataFolder().toPath().relativize(file.toPath()));
        }catch(Exception ex){send(s,"&cCould not write report: "+ex.getMessage());}
    }
    private void audit(CommandSender sender,String action,String target){try{if(!plugin.getConfig().getBoolean("security.audit-log",true))return;File f=new File(plugin.getDataFolder(),"audit.log");try(FileWriter w=new FileWriter(f,true)){w.write(new Date()+" | "+sender.getName()+" | "+action+" | "+target+"\n");}}catch(Exception ex){plugin.getLogger().warning("Audit write failed: "+ex.getMessage());}}
    private boolean need(CommandSender s,String[] a,int n){if(a.length<n){send(s,"&cMissing argument. Use /ivpc help.");return false;}return true;}
    private String join(Collection<String> values){return values.isEmpty()?"-":String.join(", ",values);}
    private void help(CommandSender s){send(s,"&bIV-PluginControl commands:");for(String x:Arrays.asList("list","info <plugin>","inspect <plugin>","status <plugin>","dependencies <plugin>","dependents <plugin>","tasks [plugin]","errors [plugin]","diagnostics","report","export","disable <plugin>","enable <plugin>","reloadconfig <plugin>","modules","reload"))send(s,"&7/ivpc "+x);}
    public List<String> onTabComplete(CommandSender s,Command c,String alias,String[] a){
        if(a.length==1)return starts(Arrays.asList("help","list","info","inspect","status","dependencies","dependents","tasks","errors","diagnostics","report","export","disable","enable","reloadconfig","modules","reload"),a[0]);
        if(a.length==2&&Arrays.asList("info","inspect","status","dependencies","dependents","tasks","errors","disable","enable","reloadconfig").contains(a[0].toLowerCase(Locale.ROOT))){List<String> names=new ArrayList<String>();for(Plugin p:Bukkit.getPluginManager().getPlugins())names.add(p.getName());return starts(names,a[1]);}
        return Collections.emptyList();
    }
    private List<String> starts(List<String> values,String prefix){List<String> out=new ArrayList<String>();for(String v:values)if(v.toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT)))out.add(v);return out;}
}
