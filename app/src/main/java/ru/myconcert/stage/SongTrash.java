package ru.myconcert.stage;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import org.json.*;
final class SongTrash {
    static final long TTL=30L*24*60*60*1000;
    static File dir(Context c){File f=new File(c.getFilesDir(),"mc-song-trash");f.mkdirs();return f;}
    static void clear(Context c){File[] all=dir(c).listFiles();if(all!=null)for(File f:all)new AtomicFile(f).delete();}
    static void purge(Context c){File[] all=dir(c).listFiles();if(all!=null)for(File f:all)if(f.lastModified()<System.currentTimeMillis()-TTL)f.delete();}
    static void put(Context c,JSONObject song,byte[] original)throws Exception{
        purge(c);String id=UUID.randomUUID().toString();
        if(original!=null)atomic(new File(dir(c),id+".word"),original);
        atomic(new File(dir(c),id+".json"),FolderSync.canonical(song));
    }
    static void atomic(File file,byte[] bytes)throws Exception{
        AtomicFile a=new AtomicFile(file);FileOutputStream o=a.startWrite();
        try{o.write(bytes);a.finishWrite(o);}catch(Exception e){a.failWrite(o);throw e;}
    }
    static List<JSONObject> songs(Context c){
        purge(c);ArrayList<JSONObject> r=new ArrayList<>();File[] files=dir(c).listFiles();
        if(files!=null){Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());for(File f:files)if(f.getName().endsWith(".json"))try{r.add(new JSONObject(new String(new AtomicFile(f).readFully(),java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception ignored){}}
        return r;
    }
}
