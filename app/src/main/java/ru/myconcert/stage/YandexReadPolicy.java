package ru.myconcert.stage;

import java.net.URLEncoder;
import org.json.JSONObject;

/** Bounded retries are for reads only. Server errors are never interpreted as an empty folder. */
final class YandexReadPolicy {
    static boolean transientStatus(int status){return status==429||status==500||status==502||status==503||status==504;}
    static boolean fallbackStatus(int status){return status==400||status==404||transientStatus(status);}
    static boolean confirmedMissing(int first,int second){return first==404&&second==404;}
    static String listingUrl(String endpoint,String path,int offset,int size,boolean prefixed)throws Exception{
        return endpoint+"?path="+URLEncoder.encode(prefixed?"disk:"+path:path,"UTF-8")+"&limit="+size+"&offset="+offset;
    }
    static String safeCode(String response){
        try{
            String code=new JSONObject(response).optString("error","");
            if(code.matches("[A-Za-z][A-Za-z0-9_.-]{0,79}"))return code;
        }catch(Exception ignored){}
        return "";
    }
    static boolean complete(int offset,int count,int maximum,int total)throws java.io.IOException{
        if(total>=0){
            if(offset+count>=total)return true;
            if(count==0)throw new java.io.IOException("Папка: сервер вернул неполный список");
            return false;
        }
        // Some documented responses omit total. A short *validated* page is the end;
        // never infer absence from an HTTP error or a malformed response.
        if(maximum<=0||count>maximum)throw new java.io.IOException("Папка: сервер вернул некорректную страницу");
        return count<maximum;
    }
}
