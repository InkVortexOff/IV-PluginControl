package ru.inkvortex.ivplugincontrol.monitor;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.plugin.Plugin;
import java.util.*;

public final class TaskMonitor {
    public List<BukkitTask> getTasks(Plugin plugin) {
        List<BukkitTask> result=new ArrayList<BukkitTask>();
        for (BukkitTask task:Bukkit.getScheduler().getPendingTasks()) {
            if (plugin==null || task.getOwner().equals(plugin)) result.add(task);
        }
        return result;
    }
}
