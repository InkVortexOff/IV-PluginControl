package ru.inkvortex.ivplugincontrol.diagnostics;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import ru.inkvortex.ivplugincontrol.IVPluginControl;
import ru.inkvortex.ivplugincontrol.registry.PluginEntry;
import ru.inkvortex.ivplugincontrol.registry.PluginRegistry;
import java.util.*;

public final class DiagnosticsEngine {
    private final IVPluginControl owner;
    private final PluginRegistry registry;
    public DiagnosticsEngine(IVPluginControl owner, PluginRegistry registry){this.owner=owner;this.registry=registry;}
    public int healthScore(org.bukkit.plugin.Plugin plugin) {
        int score = plugin.isEnabled() ? 100 : 35;
        for (String dep : plugin.getDescription().getDepend()) { org.bukkit.plugin.Plugin d = org.bukkit.Bukkit.getPluginManager().getPlugin(dep); if (d == null || !d.isEnabled()) score -= 25; }
        if (plugin.getDescription().getVersion() == null || plugin.getDescription().getVersion().trim().isEmpty()) score -= 5;
        return Math.max(0, Math.min(100, score));
    }

    public List<DiagnosticResult> run() {
        registry.refresh();
        List<DiagnosticResult> out=new ArrayList<DiagnosticResult>();
        for (PluginEntry e: registry.getEntries()) {
            for (String dep:e.getDepend()) {
                if (registry.get(dep)==null) out.add(new DiagnosticResult(DiagnosticSeverity.CRITICAL,"MISSING_DEPENDENCY",
                    e.getName()+" declares missing hard dependency: "+dep,e.getName()));
            }
            if (e.getState().name().equals("DISABLED") && !e.getName().equalsIgnoreCase(owner.getName()))
                out.add(new DiagnosticResult(DiagnosticSeverity.WARNING,"PLUGIN_DISABLED",e.getName()+" is installed but disabled.",e.getName()));
        }
        detectDependencyCycles(out);
        detectCommandConflicts(out);
        scanCompatibility(out);
        analyzeLatestLog(out);
        analyzeCrashReports(out);
        int pending=Bukkit.getScheduler().getPendingTasks().size();
        out.add(new DiagnosticResult(DiagnosticSeverity.INFO,"SCHEDULER_TASKS","Server currently has "+pending+" pending scheduler tasks.",null));
        out.add(new DiagnosticResult(DiagnosticSeverity.INFO,"STARTUP_TIMING_LIMITATION","Bukkit does not expose reliable per-plugin startup duration after startup; exact timings require a startup profiler or Java agent.",null));
        if (out.isEmpty()) out.add(new DiagnosticResult(DiagnosticSeverity.INFO,"OK","No issues detected by available checks.",null));
        return out;
    }
    private void detectDependencyCycles(List<DiagnosticResult> out){
        Map<String,Integer> state=new HashMap<String,Integer>();Set<String> reported=new HashSet<String>();
        for(PluginEntry e:registry.getEntries())visit(e.getName(),state,new ArrayList<String>(),reported,out);
    }
    private void visit(String name,Map<String,Integer> state,List<String> stack,Set<String> reported,List<DiagnosticResult> out){
        Integer st=state.get(name);if(st!=null){if(st==1&&!reported.contains(name)){reported.add(name);out.add(new DiagnosticResult(DiagnosticSeverity.CRITICAL,"DEPENDENCY_CYCLE","Dependency cycle detected: "+stack+" -> "+name,name));}return;}
        state.put(name,1);stack.add(name);PluginEntry e=registry.get(name);if(e!=null)for(String dep:e.getDepend())if(registry.get(dep)!=null)visit(dep,state,stack,reported,out);stack.remove(stack.size()-1);state.put(name,2);
    }
    private void detectCommandConflicts(List<DiagnosticResult> out){
        Map<String,String> owners=new HashMap<String,String>();for(Plugin p:Bukkit.getPluginManager().getPlugins())for(String command:p.getDescription().getCommands().keySet()){String key=command.toLowerCase(Locale.ROOT);String old=owners.put(key,p.getName());if(old!=null&&!old.equals(p.getName()))out.add(new DiagnosticResult(DiagnosticSeverity.WARNING,"COMMAND_COLLISION","Command /"+key+" is declared by both "+old+" and "+p.getName(),p.getName()));}
    }
    private void scanCompatibility(List<DiagnosticResult> out){
        for(Plugin p:Bukkit.getPluginManager().getPlugins())try{java.lang.reflect.Method m=p.getDescription().getClass().getMethod("getAPIVersion");Object value=m.invoke(p.getDescription());if(value!=null){String v=String.valueOf(value);String[] parts=v.split("\\.");if(parts.length>1){int major=Integer.parseInt(parts[0]);int minor=Integer.parseInt(parts[1]);if(major>1||(major==1&&minor>16))out.add(new DiagnosticResult(DiagnosticSeverity.WARNING,"API_VERSION_MISMATCH","Plugin declares api-version "+v+" newer than Paper 1.16.5.",p.getName()));}}}catch(NoSuchMethodException ignored){}catch(Throwable ex){out.add(new DiagnosticResult(DiagnosticSeverity.INFO,"COMPATIBILITY_UNVERIFIED","Could not inspect declared API version for "+p.getName()+".",p.getName()));}
    }
    private void analyzeCrashReports(List<DiagnosticResult> out){java.io.File dir=new java.io.File("crash-reports");java.io.File[] files=dir.listFiles((d,n)->n.endsWith(".txt"));if(files!=null&&files.length>0){java.util.Arrays.sort(files,java.util.Comparator.comparingLong(java.io.File::lastModified).reversed());out.add(new DiagnosticResult(DiagnosticSeverity.WARNING,"CRASH_REPORTS_FOUND","Found "+files.length+" crash report(s); newest: "+files[0].getName(),null));}}
    private void analyzeLatestLog(List<DiagnosticResult> out){
        java.io.File f=new java.io.File("logs/latest.log");if(!f.isFile())f=new java.io.File("latest.log");if(!f.isFile())return;
        try{List<String> lines=java.nio.file.Files.readAllLines(f.toPath(),java.nio.charset.StandardCharsets.UTF_8);int errors=0;Map<String,Integer> types=new HashMap<String,Integer>();for(String line:lines){if(line.contains("ERROR")||line.contains("Exception")||line.contains("Caused by:")){errors++;String key=line.contains("Exception")?line.substring(Math.max(0,line.indexOf("Exception")-1)).split(":")[0]:line.contains("Caused by:")?line.substring(line.indexOf("Caused by:")+10).split(":")[0]:"ERROR";types.put(key,types.containsKey(key)?types.get(key)+1:1);}}if(errors>0)out.add(new DiagnosticResult(errors>20?DiagnosticSeverity.WARNING:DiagnosticSeverity.INFO,"LOG_ERROR_SUMMARY","Found "+errors+" error/exception log lines in latest.log; grouped types: "+types,null));}
        catch(Exception ex){out.add(new DiagnosticResult(DiagnosticSeverity.WARNING,"LOG_SCAN_FAILED","Could not scan latest.log: "+ex.getMessage(),null));}
    }
}
