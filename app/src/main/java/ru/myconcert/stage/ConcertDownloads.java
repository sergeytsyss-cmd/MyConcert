package ru.myconcert.stage;
import android.content.*;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.util.*;

/** Only shared device Downloads, no network and no repertoire or cloud writes. */
final class ConcertDownloads {
    static synchronized String save(Context context,ConcertExport export)throws Exception{
        byte[] bytes=export.docx();String base=ConcertExport.baseName(export.title);
        SharedPreferences prefs=context.getSharedPreferences("mc-export-counters",0);
        String key=base.toLowerCase(Locale.ROOT);int saved=prefs.getInt(key,1);
        String name;
        if(Build.VERSION.SDK_INT>=29){
            ContentResolver resolver=context.getContentResolver();
            Uri collection=MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            ArrayList<String> files=new ArrayList<>();
            String path=Environment.DIRECTORY_DOWNLOADS+"/";
            try(Cursor c=resolver.query(collection,new String[]{MediaStore.MediaColumns.DISPLAY_NAME},MediaStore.MediaColumns.RELATIVE_PATH+"=?",new String[]{path},null)){
                if(c!=null)while(c.moveToNext())files.add(c.getString(0));
            }catch(RuntimeException ignored){/* MediaStore still avoids collisions on insertion. */}
            int index=ConcertExport.nextIndex(base,saved,files);
            name=ConcertExport.filename(base,index);
            ContentValues values=new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
            values.put(MediaStore.MediaColumns.MIME_TYPE,ConcertExport.MIME);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,path);
            values.put(MediaStore.MediaColumns.IS_PENDING,1);
            Uri uri=resolver.insert(collection,values);
            if(uri==null)throw new IOException("Не удалось создать файл в загрузках");
            boolean success=false;
            try{
                try(OutputStream out=resolver.openOutputStream(uri,"w")){if(out==null)throw new IOException("Не удалось открыть файл");out.write(bytes);}
                ContentValues ready=new ContentValues();ready.put(MediaStore.MediaColumns.IS_PENDING,0);
                if(resolver.update(uri,ready,null,null)<1)throw new IOException("Не удалось завершить экспорт");
                success=true;
                try(Cursor c=resolver.query(uri,new String[]{MediaStore.MediaColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)name=c.getString(0);}catch(RuntimeException ignored){}
                prefs.edit().putInt(key,Math.max(index,ConcertExport.indexOf(base,name))+1).apply();
            }finally{if(!success)try{resolver.delete(uri,null,null);}catch(RuntimeException ignored){}}
        }else{
            File dir=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Папка загрузок недоступна");
            String[] list=dir.list();int index=ConcertExport.nextIndex(base,saved,list==null?Collections.emptyList():Arrays.asList(list));
            File file;do{if(index>=Integer.MAX_VALUE)throw new IOException("Слишком много экспортов");file=new File(dir,ConcertExport.filename(base,index));if(file.createNewFile())break;index++;}while(true);
            boolean success=false;
            try{try(OutputStream out=new FileOutputStream(file)){out.write(bytes);}success=true;}finally{if(!success)file.delete();}
            name=file.getName();prefs.edit().putInt(key,index+1).apply();
            MediaScannerConnection.scanFile(context,new String[]{file.getAbsolutePath()},new String[]{ConcertExport.MIME},null);
        }
        return name;
    }
}
