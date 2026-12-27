package ru.myconcert.stage;
import java.net.URI;
import java.net.URLDecoder;
import java.util.*;

final class OAuthRedirectTest {
    private static int checks;
    private static void check(boolean ok,String msg){checks++;if(!ok)throw new AssertionError(msg);}
    private static Map<String,String> params(String raw)throws Exception{
        Map<String,String> out=new HashMap<>();
        for(String pair:URI.create(raw).getRawQuery().split("&")){
            String[] kv=pair.split("=",2);
            check(out.put(URLDecoder.decode(kv[0],"UTF-8"),URLDecoder.decode(kv[1],"UTF-8"))==null,"duplicate query parameter");
        }
        return out;
    }
    public static void main(String[] args)throws Exception{
        CloudConfig cfg=new CloudConfig();cfg.client="test-client";cfg.provider="yandex";
        String verifier="dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
        String expected="https://oauth.yandex.ru/verification_code";
        for(String url:new String[]{CloudApi.authUrl(cfg,verifier),CloudApi.authUrl(cfg,verifier,"http://localhost:53682/oauth-yandex","test-state")}){
            URI u=URI.create(url);
            Map<String,String> q=params(url);
            check("https".equals(u.getScheme())&&"oauth.yandex.ru".equals(u.getHost())&&"/authorize".equals(u.getPath()),"Yandex authorize endpoint");
            check(expected.equals(q.get("redirect_uri")),"Yandex immutable registered callback");
            check("code".equals(q.get("response_type"))&&"test-client".equals(q.get("client_id")),"unchanged grant and client");
            check("cloud_api:disk.read cloud_api:disk.write".equals(q.get("scope")),"unchanged scopes");
            check(!q.containsKey("force_confirm"),"no forced confirmation");
            check("S256".equals(q.get("code_challenge_method"))&&"E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM".equals(q.get("code_challenge")),"PKCE RFC vector");
            check(!url.contains("localhost"),"no local Yandex callback");
        }
        cfg.provider="dropbox";
        Map<String,String> dropbox=params(CloudApi.authUrl(cfg,verifier,DropboxLoopback.REDIRECT,"test-state"));
        check(DropboxLoopback.REDIRECT.equals(dropbox.get("redirect_uri"))&&"test-state".equals(dropbox.get("state")),"Dropbox loopback unchanged");
        check("offline".equals(dropbox.get("token_access_type")),"Dropbox offline access unchanged");
        check(!params(CloudApi.authUrl(cfg,verifier)).containsKey("redirect_uri"),"Dropbox manual flow unchanged");
        System.out.println("OAuthRedirectTest: "+checks+" checks passed");
    }
}
