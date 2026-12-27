# IVAPI

```java
IVPluginControlAPI api = IVPluginControl.getAPI();
PluginInfo info = api.getPlugin("WorldEdit");
if (info != null) {
    System.out.println(info.getState());
    System.out.println(info.getHealthScore());
}
```

`IVPluginControl.getAPI()` returns null until IV-PluginControl has enabled. `getPlugins()`, `getDiagnostics()`, `getTps()` and `getMspt()` are also available. The API is a Java API, so add IV-PluginControl as a `provided` dependency when compiling an addon.
