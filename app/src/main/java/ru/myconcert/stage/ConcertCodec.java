package ru.myconcert.stage;
import java.util.*;
import org.json.*;
/** Maintain the original flat song array; optional partSizes partitions it without changing format version. */
final class ConcertCodec {
    static ConcertParts read(JSONObject x)throws JSONException{
        JSONArray a=x.getJSONArray("songs");ArrayList<String> songs=new ArrayList<>();
        for(int i=0;i<a.length();i++)songs.add(a.getString(i));
        ArrayList<Integer> sizes=null;
        if(x.has("partSizes")){JSONArray b=x.getJSONArray("partSizes");sizes=new ArrayList<>();for(int i=0;i<b.length();i++){Object raw=b.get(i);if(!(raw instanceof Number)||((Number)raw).doubleValue()!=((Number)raw).intValue())throw new JSONException("Некорректный размер отделения");sizes.add(((Number)raw).intValue());}}
        try{return ConcertParts.fromFlat(songs,sizes);}catch(IllegalArgumentException ex){throw new JSONException(ex.getMessage());}
    }
    static void write(JSONObject x,ConcertParts parts)throws JSONException{
        x.put("songs",new JSONArray(parts.flat()));if(parts.count()>1)x.put("partSizes",new JSONArray(parts.sizes()));else x.remove("partSizes");
    }
}
