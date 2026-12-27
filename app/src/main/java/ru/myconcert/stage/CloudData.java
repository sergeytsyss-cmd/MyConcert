package ru.myconcert.stage;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import org.json.*;
final class CloudData {
    static final Object LOCK=new Object();
    static final int LIMIT=50*1024*1024;
    static final String STORE="my-concert-v1.json";
    static byte[] read(Context c)throws Exception {
        synchronized(LOCK){try{return new AtomicFile(new File(c.getFilesDir(),STORE)).readFully();}catch(FileNotFoundException ex){
            return blank();
        }}
    }
    static byte[] blank(){return "{\"format\":\"setlist\",\"version\":1,\"songs\":[],\"programs\":[],\"active\":\"\",\"font\":26,\"light\":false,\"spacing\":1.2,\"next\":true,\"showTitle\":true}".getBytes(StandardCharsets.UTF_8);
    }
    static void write(Context c, byte[] bytes)throws Exception{
        synchronized(LOCK){
            AtomicFile f=new AtomicFile(new File(c.getFilesDir(),STORE));FileOutputStream o=null;
            try{o=f.startWrite();o.write(bytes);f.finishWrite(o);}catch(Exception e){if(o!=null)f.failWrite(o);throw e;}
        }
    }
    // A verified, device-local common ancestor survives the cloud's history cleanup.
    static void rememberBase(Context c,byte[] data)throws Exception{
        SongTrash.atomic(new File(c.getFilesDir(),"mc-sync-base.json"),data);
    }
    static byte[] readBase(Context c,String hash)throws Exception{
        if(hash.isEmpty())return null;
        try{
            byte[] b=new AtomicFile(new File(c.getFilesDir(),"mc-sync-base.json")).readFully();
            return hash(b).equals(hash)?b:null;
        }catch(IOException e){return null;}
    }
    // A conflicting project is exported as an ordinary restore-compatible backup.
    // Content-addressed names prevent repeated retries filling storage with identical copies.
    static void preserve(Context c,byte[] data)throws Exception {
        validate(data);
        File dest=new File(c.getNoBackupFilesDir(),"sync-recovery-"+hash(data)+".json");
        if(!dest.isFile())SongTrash.atomic(dest,data);
    }
    static List<File> recovery(Context c){
        File[] files=c.getNoBackupFilesDir().listFiles((dir,name)->name.startsWith("sync-recovery-")&&name.endsWith(".json")||name.startsWith("previous-install-")&&name.endsWith(".json"));
        if(files==null)return Collections.emptyList();
        Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
        return Arrays.asList(files);
    }
    static void clearBase(Context c){new AtomicFile(new File(c.getFilesDir(),"mc-sync-base.json")).delete();}
    static void cacheIncoming(Context c,byte[] bytes)throws Exception{
        AtomicFile f=new AtomicFile(new File(c.getFilesDir(),"mc-incoming.json"));FileOutputStream o=null;
        try{o=f.startWrite();o.write(bytes);f.finishWrite(o);}catch(Exception e){if(o!=null)f.failWrite(o);throw e;}
    }
    static byte[] incoming(Context c)throws Exception{return new AtomicFile(new File(c.getFilesDir(),"mc-incoming.json")).readFully();}
    static void clearIncoming(Context c){new AtomicFile(new File(c.getFilesDir(),"mc-incoming.json")).delete();}
    static String hash(byte[] bytes)throws Exception{return SyncFingerprint.hex(MessageDigest.getInstance("SHA-256").digest(bytes));}
    static JSONObject validate(byte[] bytes)throws Exception{
        if(bytes.length>LIMIT)throw new IOException("Облачная копия слишком большая");
        JSONObject o=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
        if(!"setlist".equals(o.optString("format"))||o.optInt("version",0)!=1)throw new IOException("Неизвестный формат облачной копии");
        JSONArray a=o.getJSONArray("songs"),p=o.getJSONArray("programs");Set<String> ids=new HashSet<>(),pids=new HashSet<>();
        for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);String id=x.getString("id");if(id.isEmpty()||x.getString("title").trim().isEmpty()||!ids.add(id))throw new IOException("Некорректная песня");x.getString("text");}
        for(int i=0;i<p.length();i++){JSONObject x=p.getJSONObject(i);String id=x.getString("id");if(id.isEmpty()||x.getString("title").trim().isEmpty()||!pids.add(id))throw new IOException("Некорректная программа");for(String sid:ConcertCodec.read(x).flat())if(!ids.contains(sid))throw new IOException("Песня в программе отсутствует");}
        return o;
    }
    static boolean empty(byte[] b)throws Exception{JSONObject o=validate(b);return o.getJSONArray("songs").length()==0&&o.getJSONArray("programs").length()==0;}
}
