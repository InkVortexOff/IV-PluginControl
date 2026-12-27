package ru.inkvortex.ivplugincontrol.storage;

import ru.inkvortex.ivplugincontrol.IVPluginControl;
import java.io.*;
import java.nio.file.Files;
import java.sql.*;

public final class StorageManager {
    private final IVPluginControl plugin;
    private Connection connection;
    private File sqliteFile;
    public StorageManager(IVPluginControl plugin){this.plugin=plugin;}
    public void open() {
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            String type=plugin.getConfig().getString("storage.type","sqlite").toLowerCase(java.util.Locale.ROOT);
            if("mysql".equals(type)||"mariadb".equals(type)) {
                String host=plugin.getConfig().getString("storage.remote.host","127.0.0.1");
                int port=plugin.getConfig().getInt("storage.remote.port","mysql".equals(type)?3306:3306);
                String database=plugin.getConfig().getString("storage.remote.database","ivplugincontrol");
                String user=plugin.getConfig().getString("storage.remote.username","root");
                String pass=plugin.getConfig().getString("storage.remote.password","");
                String driver="mysql".equals(type)?"com.mysql.cj.jdbc.Driver":"org.mariadb.jdbc.Driver";
                Class.forName(driver);
                String url=("mysql".equals(type)?"jdbc:mysql://":"jdbc:mariadb://")+host+":"+port+"/"+database+"?useSSL=false&allowPublicKeyRetrieval=true";
                connection=DriverManager.getConnection(url,user,pass);
            } else {
                sqliteFile=new File(plugin.getDataFolder(),"diagnostics.db");
                connection=DriverManager.getConnection("jdbc:sqlite:"+sqliteFile.getAbsolutePath());
            }
            boolean sqlite=connection.getMetaData().getDatabaseProductName().toLowerCase(java.util.Locale.ROOT).contains("sqlite");
            try(Statement st=connection.createStatement()) {
                st.executeUpdate(sqlite ? "CREATE TABLE IF NOT EXISTS events (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at VARCHAR(32) NOT NULL, severity VARCHAR(16) NOT NULL, code VARCHAR(64) NOT NULL, plugin VARCHAR(128), message TEXT NOT NULL)" : "CREATE TABLE IF NOT EXISTS events (id BIGINT PRIMARY KEY AUTO_INCREMENT, created_at VARCHAR(32) NOT NULL, severity VARCHAR(16) NOT NULL, code VARCHAR(64) NOT NULL, plugin VARCHAR(128), message TEXT NOT NULL)");
                st.executeUpdate(sqlite ? "CREATE TABLE IF NOT EXISTS plugin_history (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at VARCHAR(32) NOT NULL, plugin VARCHAR(128) NOT NULL, state VARCHAR(16) NOT NULL)" : "CREATE TABLE IF NOT EXISTS plugin_history (id BIGINT PRIMARY KEY AUTO_INCREMENT, created_at VARCHAR(32) NOT NULL, plugin VARCHAR(128) NOT NULL, state VARCHAR(16) NOT NULL)");
            }
            cleanup();
        } catch(Exception ex) { plugin.getLogger().warning("Storage unavailable: "+ex.getMessage()); }
    }
    public synchronized void record(String severity,String code,String name,String message) {
        if(connection==null)return;
        try(PreparedStatement ps=connection.prepareStatement("INSERT INTO events(created_at,severity,code,plugin,message) VALUES(?,?,?,?,?)")) {
            ps.setString(1,new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())); ps.setString(2,severity); ps.setString(3,code); ps.setString(4,name); ps.setString(5,message); ps.executeUpdate();
        } catch(SQLException ex){plugin.getLogger().warning("Could not store diagnostic event: "+ex.getMessage());}
    }
    public synchronized void recordState(String name,String state){if(connection==null)return;try(PreparedStatement ps=connection.prepareStatement("INSERT INTO plugin_history(created_at,plugin,state) VALUES(?,?,?)")){ps.setString(1,new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));ps.setString(2,name);ps.setString(3,state);ps.executeUpdate();}catch(SQLException e){plugin.getLogger().warning("History write failed: "+e.getMessage());}}
    public synchronized void exportEventsJson(File file){if(connection==null)return;try(Statement st=connection.createStatement();ResultSet rs=st.executeQuery("SELECT created_at,severity,code,plugin,message FROM events ORDER BY id DESC")){try(Writer w=new OutputStreamWriter(new FileOutputStream(file),"UTF-8")){w.write("[\n");boolean first=true;while(rs.next()){if(!first)w.write(",\n");first=false;w.write("{\"time\":\""+esc(rs.getString(1))+"\",\"severity\":\""+esc(rs.getString(2))+"\",\"code\":\""+esc(rs.getString(3))+"\",\"plugin\":\""+esc(rs.getString(4))+"\",\"message\":\""+esc(rs.getString(5))+"\"}");}w.write("\n]\n");}}catch(Exception e){plugin.getLogger().warning("JSON export failed: "+e.getMessage());}}
    private void cleanup(){int days=plugin.getConfig().getInt("storage.log-retention-days",30);if(days<=0||connection==null)return;try(PreparedStatement ps=connection.prepareStatement("DELETE FROM events WHERE created_at < ?")){String cutoff=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(System.currentTimeMillis()-days*86400000L));ps.setString(1,cutoff);ps.executeUpdate();}catch(SQLException ignored){}}
    private String esc(String s){if(s==null)return "";return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","");}
    public synchronized void close() {
        if(connection!=null)try{connection.close();}catch(SQLException ignored){}
        connection=null;
        if(sqliteFile!=null&&plugin.getConfig().getBoolean("storage.backup-on-shutdown",true)&&sqliteFile.isFile())try{File dir=new File(plugin.getDataFolder(),"backups");dir.mkdirs();File target=new File(dir,"diagnostics-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date())+".db");Files.copy(sqliteFile.toPath(),target.toPath());}catch(Exception e){plugin.getLogger().warning("SQLite backup failed: "+e.getMessage());}
    }
}
