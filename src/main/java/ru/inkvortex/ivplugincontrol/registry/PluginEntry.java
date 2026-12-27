package ru.inkvortex.ivplugincontrol.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PluginEntry {
    private final String name, version, main, description;
    private final List<String> authors, depend, softDepend, dependents;
    private final PluginState state;
    public PluginEntry(String name, String version, String main, String description, List<String> authors,
                       List<String> depend, List<String> softDepend, List<String> dependents, PluginState state) {
        this.name=name; this.version=version; this.main=main; this.description=description;
        this.authors=immutable(authors); this.depend=immutable(depend); this.softDepend=immutable(softDepend);
        this.dependents=immutable(dependents); this.state=state;
    }
    private static List<String> immutable(List<String> in) { return Collections.unmodifiableList(new ArrayList<String>(in)); }
    public String getName(){return name;} public String getVersion(){return version;}
    public String getMain(){return main;} public String getDescription(){return description;}
    public List<String> getAuthors(){return authors;} public List<String> getDepend(){return depend;}
    public List<String> getSoftDepend(){return softDepend;} public List<String> getDependents(){return dependents;}
    public PluginState getState(){return state;}
}
