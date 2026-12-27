package ru.myconcert.stage;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import org.json.*;
final class CloudConfig {
    static final String DROPBOX_CLIENT="3glyqz4misaghqe", YANDEX_CLIENT="d9c4e6ae308b4e55bc5352475aa75af0", DEFAULT_FOLDER="/Тексты песен";
    static final String PREF="mc-cloud-secure", ALIAS="my-concert-cloud-v1";
    String provider="",client="",secret="",access="",refresh="",session="",baseId="",baseHash="",pendingId="",pendingLocalHash="",pendingDigest="",treeUri="",folder=DEFAULT_FOLDER,folderLabel="";
    long expires=0, refreshChecked=0;
    boolean replaceProject=false;
    boolean saf(){return "saf".equals(provider);}
    boolean yandex(){return "yandex".equals(provider);}
    String label(){return saf()?folderLabel:(yandex()?"Яндекс Диск":"Dropbox");}
    JSONObject json()throws Exception{return new JSONObject().put("replaceProject",replaceProject).put("provider",provider).put("client",client).put("secret",secret).put("access",access).put("refresh",refresh).put("session",session).put("expires",expires).put("refreshChecked",refreshChecked).put("baseId",baseId).put("baseHash",baseHash).put("pendingId",pendingId).put("pendingLocalHash",pendingLocalHash).put("pendingDigest",pendingDigest).put("treeUri",treeUri).put("folder",folder).put("folderLabel",folderLabel);}
    static CloudConfig parse(JSONObject o){CloudConfig c=new CloudConfig();c.replaceProject=o.optBoolean("replaceProject",false);c.provider=o.optString("provider");c.client=o.optString("client");c.secret=o.optString("secret");c.access=o.optString("access");c.refresh=o.optString("refresh");c.session=o.optString("session");c.expires=o.optLong("expires");c.refreshChecked=o.optLong("refreshChecked");c.baseId=o.optString("baseId");c.baseHash=o.optString("baseHash");c.pendingId=o.optString("pendingId");c.pendingLocalHash=o.optString("pendingLocalHash");c.pendingDigest=o.optString("pendingDigest");c.treeUri=o.optString("treeUri");c.folder=o.optString("folder",DEFAULT_FOLDER);c.folderLabel=o.optString("folderLabel","Папка Android");return c;}
    static Key key()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);Key k=ks.getKey(ALIAS,null);
        if(k!=null)return k;
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return g.generateKey();
    }
    // Keep only the decrypted JSON for the current encrypted preference in process memory.
    // Always return a fresh parsed config, so workers cannot share mutable state.
    private static String cachedBlob,cachedJson,cachedSession;
    static synchronized CloudConfig load(Context c)throws Exception{
        String raw=c.getSharedPreferences(PREF,0).getString("blob",null);
        if(raw==null){cachedBlob=cachedJson=cachedSession=null;return null;}
        if(raw.equals(cachedBlob)&&cachedJson!=null)return parse(new JSONObject(cachedJson));
        String[] parts=raw.split(":");Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));
        String decoded=new String(cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);
        CloudConfig config=parse(new JSONObject(decoded));cachedBlob=raw;cachedJson=decoded;cachedSession=config.session;return config;
    }
    static synchronized void save(Context c,CloudConfig config)throws Exception{
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());
        String json=config.json().toString();
        String raw=Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(cipher.doFinal(json.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
        if(!c.getSharedPreferences(PREF,0).edit().putString("blob",raw).commit())throw new java.io.IOException("Не удалось сохранить подключение");
        cachedBlob=raw;cachedJson=json;cachedSession=config.session;
    }
    static synchronized boolean current(Context c,CloudConfig cc)throws Exception{String raw=c.getSharedPreferences(PREF,0).getString("blob",null);if(raw!=null&&raw.equals(cachedBlob)&&cachedSession!=null)return cachedSession.equals(cc.session);CloudConfig now=load(c);return now!=null&&now.session.equals(cc.session);}
    static synchronized boolean saveCurrent(Context c,CloudConfig cc)throws Exception{if(!current(c,cc))return false;save(c,cc);return true;}
    static String localOwner(Context c){return c.getSharedPreferences(PREF,0).getString("localOwner","");}
    static boolean replacementPending(Context c){return c.getSharedPreferences(PREF,0).getBoolean("replacementPending",false);}
    static void rememberOwner(Context c,String owner,boolean pending){c.getSharedPreferences(PREF,0).edit().putString("localOwner",owner).putBoolean("replacementPending",pending).commit();}
    static synchronized void clear(Context c){c.getSharedPreferences(PREF,0).edit().remove("blob").commit();cachedBlob=cachedJson=cachedSession=null;}
}
