package ru.inkvortex.ivplugincontrol.monitor;

import org.bukkit.Bukkit;import org.bukkit.scheduler.BukkitTask;import ru.inkvortex.ivplugincontrol.IVPluginControl;
import java.lang.management.ManagementFactory;import java.util.*;import java.util.concurrent.ConcurrentLinkedDeque;

public final class MonitorService {
 private final IVPluginControl plugin; private BukkitTask task; private long last=System.nanoTime(); private double mspt=0; private final Deque<Double> samples=new ConcurrentLinkedDeque<Double>(); private final Deque<Map<String,Object>> lagEvents=new ConcurrentLinkedDeque<Map<String,Object>>();
 public MonitorService(IVPluginControl p){plugin=p;}
 public void start(){task=Bukkit.getScheduler().runTaskTimer(plugin,()->{long now=System.nanoTime();mspt=(now-last)/1000000.0;last=now;samples.addLast(mspt);while(samples.size()>120)samples.pollFirst();if(mspt>=plugin.getConfig().getDouble("monitor.lag-threshold-mspt",50.0)){Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("time",System.currentTimeMillis());e.put("mspt",round(mspt));lagEvents.addLast(e);while(lagEvents.size()>100)lagEvents.pollFirst();}},1L,1L);}
 public void stop(){if(task!=null)task.cancel();}
 public double getMspt(){return round(mspt);} public double getTps(){double t=mspt<=0?20.0:Math.min(20.0,1000.0/mspt);return round(t);}
 public long getUsedMemory(){Runtime r=Runtime.getRuntime();return r.totalMemory()-r.freeMemory();} public long getMaxMemory(){return Runtime.getRuntime().maxMemory();}
 public int getThreads(){return ManagementFactory.getThreadMXBean().getThreadCount();} public int getWorlds(){return Bukkit.getWorlds().size();} public int getChunks(){int n=0;for(org.bukkit.World w:Bukkit.getWorlds())n+=w.getLoadedChunks().length;return n;}
 public double getCpu(){try{java.lang.management.OperatingSystemMXBean b=ManagementFactory.getOperatingSystemMXBean();java.lang.reflect.Method m=b.getClass().getMethod("getProcessCpuLoad");m.setAccessible(true);Object v=m.invoke(b);return v instanceof Number?round(((Number)v).doubleValue()*100.0):-1;}catch(Throwable e){return -1;}}
 public List<Map<String,Object>> getLagEvents(){return new ArrayList<Map<String,Object>>(lagEvents);} public List<Double> getSamples(){return new ArrayList<Double>(samples);} private double round(double d){return Math.round(d*100.0)/100.0;}
}
