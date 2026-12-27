package ru.inkvortex.ivplugincontrol.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import ru.inkvortex.ivplugincontrol.IVPluginControl;
import ru.inkvortex.ivplugincontrol.diagnostics.DiagnosticResult;
import ru.inkvortex.ivplugincontrol.events.PluginControlEvent;
import ru.inkvortex.ivplugincontrol.security.IntegrityService;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;

public final class WebServer {
    private final IVPluginControl core;
    private final IntegrityService integrity;
    private HttpServer server;
    private java.util.concurrent.ExecutorService executor;
    public WebServer(IVPluginControl core){this.core=core;this.integrity=new IntegrityService(core);}
    public void start(){
        try {
            String token=core.getConfig().getString("web.token","");
            if(token.trim().length()<24 || token.startsWith("CHANGE-ME")){core.getLogger().severe("IVWeb disabled: configure a web.token of at least 24 characters.");return;}
            String host=core.getConfig().getString("web.bind-address","127.0.0.1");int port=core.getConfig().getInt("web.port",8765);
            if(port<1||port>65535)throw new IllegalArgumentException("web.port must be between 1 and 65535");
            integrity.scan();
            server=HttpServer.create(new InetSocketAddress(host,port),32);server.createContext("/",this::handle);executor=Executors.newFixedThreadPool(4);server.setExecutor(executor);server.start();
            core.getLogger().info("IVWeb listening on http://"+host+":"+port+"/");
        }catch(Exception e){core.getLogger().severe("IVWeb could not start: "+e.getMessage());}
    }
    public void stop(){if(server!=null)server.stop(1);if(executor!=null)executor.shutdownNow();}
    private void handle(HttpExchange x)throws IOException{
        String path=x.getRequestURI().getPath();
        if(path.equals("/")||path.equals("/index.html")){send(x,200,"text/html; charset=utf-8",loadDashboard());return;}
        if(!authorized(x)){send(x,401,"text/plain; charset=utf-8","Unauthorized");return;}

        if(path.equals("/api/status")){send(x,200,"application/json; charset=utf-8",statusJson());return;}
        if(path.equals("/api/plugins")){send(x,200,"application/json; charset=utf-8",pluginsJson());return;}
        if(path.equals("/api/diagnostics")){send(x,200,"application/json; charset=utf-8",diagnosticsJson());return;}
        if(path.equals("/api/integrity")){send(x,200,"application/json; charset=utf-8",mapJson(integrity.scan()));return;}
        if(path.equals("/api/audit")){send(x,200,"application/json; charset=utf-8",auditJson());return;}
        if(path.equals("/api/lags")){send(x,200,"application/json; charset=utf-8",lagsJson());return;}
        if(path.startsWith("/api/plugin/")){disablePlugin(x,path.substring("/api/plugin/".length()));return;}
        send(x,200,"text/html; charset=utf-8",loadDashboard());
    }
    private boolean authorized(HttpExchange x){String token=core.getConfig().getString("web.token","");String auth=x.getRequestHeaders().getFirst("Authorization");String supplied=x.getRequestHeaders().getFirst("X-IVPC-Token");if(auth!=null&&auth.startsWith("Bearer "))supplied=auth.substring(7);return token.equals(supplied);}
    private void disablePlugin(HttpExchange x,String encoded)throws IOException{
        if(!"POST".equalsIgnoreCase(x.getRequestMethod())){send(x,405,"application/json","{\"error\":\"POST required\"}");return;}
        String name=URLDecoder.decode(encoded,"UTF-8");Plugin target=Bukkit.getPluginManager().getPlugin(name);
        if(target==null){send(x,404,"application/json","{\"error\":\"plugin not found\"}");return;}
        if(target==core||target.getName().equalsIgnoreCase(core.getName())){send(x,403,"application/json","{\"error\":\"protected plugin\"}");return;}
        for(Plugin p:Bukkit.getPluginManager().getPlugins())if(p.isEnabled()&&p.getDescription().getDepend().contains(target.getName())){send(x,409,"application/json","{\"error\":\"required by "+json(p.getName())+"\"}");return;}
        Bukkit.getScheduler().runTask(core,()->{Bukkit.getPluginManager().disablePlugin(target);Bukkit.getPluginManager().callEvent(new PluginControlEvent(target.getName(),"DISABLE","WEB"));core.getStorage().recordState(target.getName(),"DISABLED");});audit("WEB_DISABLE",name);send(x,202,"application/json","{\"accepted\":true}");
    }
    private String statusJson(){return "{\"tps\":"+core.getMonitor().getTps()+",\"mspt\":"+core.getMonitor().getMspt()+",\"ramUsed\":"+core.getMonitor().getUsedMemory()+",\"ramMax\":"+core.getMonitor().getMaxMemory()+",\"cpu\":"+core.getMonitor().getCpu()+",\"threads\":"+core.getMonitor().getThreads()+",\"worlds\":"+core.getMonitor().getWorlds()+",\"chunks\":"+core.getMonitor().getChunks()+",\"plugins\":"+Bukkit.getPluginManager().getPlugins().length+"}";}
    private String pluginsJson(){StringBuilder b=new StringBuilder("[");boolean first=true;for(Plugin p:Bukkit.getPluginManager().getPlugins()){if(!first)b.append(',');first=false;b.append("{\"name\":\"").append(json(p.getName())).append("\",\"version\":\"").append(json(p.getDescription().getVersion())).append("\",\"enabled\":").append(p.isEnabled()).append(",\"health\":").append(core.getDiagnostics().healthScore(p)).append('}');}return b.append(']').toString();}
    private String diagnosticsJson(){StringBuilder b=new StringBuilder("[");boolean first=true;for(DiagnosticResult r:core.getDiagnostics().run()){if(!first)b.append(',');first=false;b.append("{\"severity\":\"").append(json(r.getSeverity().name())).append("\",\"code\":\"").append(json(r.getCode())).append("\",\"plugin\":\"").append(json(r.getPlugin())).append("\",\"message\":\"").append(json(r.getMessage())).append("\"}");}return b.append(']').toString();}
    private String mapJson(Map<String,String> m){StringBuilder b=new StringBuilder("{");boolean first=true;for(Map.Entry<String,String> e:m.entrySet()){if(!first)b.append(',');first=false;b.append('"').append(json(e.getKey())).append("\":\"").append(json(e.getValue())).append('"');}return b.append('}').toString();}
    private String lagsJson(){StringBuilder b=new StringBuilder("[");List<Map<String,Object>> events=core.getMonitor().getLagEvents();for(int i=0;i<events.size();i++){if(i>0)b.append(',');Map<String,Object> e=events.get(i);b.append("{\"time\":").append(e.get("time")).append(",\"mspt\":").append(e.get("mspt")).append('}');}return b.append(']').toString();}
    private String auditJson(){File f=new File(core.getDataFolder(),"audit.log");if(!f.isFile())return "[]";try{List<String> lines=java.nio.file.Files.readAllLines(f.toPath(),StandardCharsets.UTF_8);StringBuilder b=new StringBuilder("[");for(int i=0;i<lines.size();i++){if(i>0)b.append(',');b.append('"').append(json(lines.get(i))).append('"');}return b.append(']').toString();}catch(Exception e){return "[]";}}
    private void audit(String action,String target){try(Writer w=new OutputStreamWriter(new FileOutputStream(new File(core.getDataFolder(),"audit.log"),true),StandardCharsets.UTF_8)){w.write(new Date()+" | WEB | "+action+" | "+target+"\n");}catch(Exception ignored){}}
    private String loadDashboard(){try(InputStream in=core.getResource("web/index.html")){if(in==null)return "IVWeb dashboard resource missing";ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)b.write(buf,0,n);return new String(b.toByteArray(),StandardCharsets.UTF_8);}catch(Exception e){return "Dashboard load error: "+e.getMessage();}}
    private String json(String s){if(s==null)return "";return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","");}
    private void send(HttpExchange x,int status,String type,String body)throws IOException{byte[] bytes=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type",type);x.getResponseHeaders().set("Cache-Control","no-store");x.getResponseHeaders().set("X-Content-Type-Options","nosniff");x.sendResponseHeaders(status,bytes.length);try(OutputStream out=x.getResponseBody()){out.write(bytes);}}
}
