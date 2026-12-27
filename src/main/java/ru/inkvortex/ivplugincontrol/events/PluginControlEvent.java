package ru.inkvortex.ivplugincontrol.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class PluginControlEvent extends Event {
    private static final HandlerList HANDLERS=new HandlerList();
    private final String pluginName;
    private final String action;
    private final String actor;
    public PluginControlEvent(String pluginName,String action,String actor){this.pluginName=pluginName;this.action=action;this.actor=actor;}
    public String getPluginName(){return pluginName;}
    public String getAction(){return action;}
    public String getActor(){return actor;}
    @Override public HandlerList getHandlers(){return HANDLERS;}
    public static HandlerList getHandlerList(){return HANDLERS;}
}
