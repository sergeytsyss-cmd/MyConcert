package ru.myconcert.stage;
import org.json.JSONObject;
import org.json.JSONException;
/** Optional song metadata; never part of the lyric document or of the title. */
final class StageNote {
    static final String KEY="stageNote";
    static String read(JSONObject row){return row.isNull(KEY)?"":row.optString(KEY,"");}
    static void write(JSONObject row,String note)throws JSONException{
        if(note!=null&&!note.isEmpty())row.put(KEY,note);else row.remove(KEY);
    }
}
