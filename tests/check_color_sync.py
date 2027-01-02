"""Run production palette statements on a map-backed JSON stand-in, without Android."""
from pathlib import Path
import tempfile,subprocess
src=next(Path('app').rglob('MainActivity.java')).read_text()
write=src.split('private void writeColors(JSONObject o)throws JSONException{')[1].split('}',1)[0]
read=src.split('// Older revisions contain no palettes.')[1].split('\n',1)[1].split('rememberColors();')[0]
code="""package ru.myconcert.stage;
import java.util.*;
class ColorSyncTest {
 int colorTheme,stageColorTheme,fontColorTheme;
 static class JSONObject extends HashMap<String,Integer> { private static final long serialVersionUID=1L;
  int optInt(String key,int fallback){return getOrDefault(key,fallback);}
 }
 void write(JSONObject o){WRITE}
 void read(JSONObject o){READ}
 public static void main(String[] args){
  ColorSyncTest phone=new ColorSyncTest(),tablet=new ColorSyncTest();
  for(int i=0;i<125;i++){
   phone.colorTheme=i/25;phone.stageColorTheme=i/5%5;phone.fontColorTheme=i%5;
   JSONObject data=new JSONObject();phone.write(data);tablet.read(data);
   tablet.read(new JSONObject());
   if(tablet.colorTheme!=i/25||tablet.stageColorTheme!=i/5%5||tablet.fontColorTheme!=i%5)throw new AssertionError(i);
  }
  SyncPlan.Rev head=new SyncPlan.Rev("a","a",Collections.emptyList(),"");
  if(SyncPlan.decide("","","blank",true,head,"phone",1)!=SyncPlan.Action.PULL)throw new AssertionError();
  if(SyncPlan.decide("a","old","changed",false,head,"old",1)!=SyncPlan.Action.PUSH)throw new AssertionError();
  System.out.println("125 palettes + legacy fallback + initial pull and changed settings push passed");
 }
}""".replace('WRITE',write).replace('READ',read)
with tempfile.TemporaryDirectory() as t:
 p=Path(t)/'ColorSyncTest.java';p.write_text(code)
 subprocess.run(['java','-jar','tools/ecj-3.38.0.jar','-1.8','-proc:none','-cp','build/classes','-d',t,str(p)],check=True)
 subprocess.run(['java','-cp',t+':build/classes','ru.myconcert.stage.ColorSyncTest'],check=True)
