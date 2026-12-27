package ru.myconcert.stage;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Receives a single PKCE authorization response on the device only. */
final class DropboxLoopback implements Closeable {
    static final int PORT=53682;
    static final String PATH="/oauth-dropbox", REDIRECT="http://localhost:"+PORT+PATH;
    interface Result { void accept(String code,String error); }
    private final String state;
    private final Result result;
    private final AtomicBoolean closed=new AtomicBoolean(), completed=new AtomicBoolean();
    private final List<ServerSocket> servers=new ArrayList<>();
    private final long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.MINUTES.toNanos(10);
    DropboxLoopback(String state,Result result)throws IOException{
        this.state=state;this.result=result;
        IOException failure=null;
        for(String addr:new String[]{"127.0.0.1","::1"}){
            ServerSocket s=null;
            try{s=new ServerSocket();s.setReuseAddress(true);s.bind(new InetSocketAddress(InetAddress.getByName(addr),PORT));s.setSoTimeout(1000);servers.add(s);}
            catch(IOException e){failure=e;if(s!=null)try{s.close();}catch(IOException ignored){}}
        }
        if(servers.isEmpty())throw failure!=null?failure:new IOException("Локальный порт недоступен");
    }
    void start(){for(ServerSocket s:servers){Thread t=new Thread(()->serve(s),"DropboxAuth");t.setDaemon(true);t.start();}}
    private void serve(ServerSocket s){
        while(!closed.get()){
            if(System.nanoTime()>deadline){finish(null,"Время входа истекло. Начните заново.");return;}
            try(Socket socket=s.accept()){
                socket.setSoTimeout(5000);
                BufferedInputStream in=new BufferedInputStream(socket.getInputStream());
                String first=line(in,8192);
                if(first==null)continue;
                int total=0;String h;while((h=line(in,8192))!=null&&!h.isEmpty()){total+=h.length();if(total>16384)throw new IOException("HTTP header limit");}
                String[] parts=first.split(" ",3);
                Map<String,String> q=null;
                if(parts.length==3&&"GET".equals(parts[0])&&parts[1].startsWith(PATH+"?"))q=parse(parts[1]);
                if(q==null||!state.equals(q.get("state"))){reply(socket,400,"Не удалось подтвердить запрос. Вернитесь в приложение и повторите вход.",false);continue;}
                String code=q.get("code"),error=q.get("error");
                if((code==null||code.isEmpty())&&(error==null||error.isEmpty())){reply(socket,400,"Ответ авторизации неполный.",false);continue;}
                if(!completed.compareAndSet(false,true)){reply(socket,400,"Этот запрос уже обработан.",true);continue;}
                try{reply(socket,200,error==null?"Ответ Dropbox получен. Вернитесь в приложение — подключение проверяется.":"Доступ не предоставлен. Вернитесь в приложение.",true);}catch(IOException ignored){}
                close();result.accept(error==null?code:null,error==null?null:"Доступ Dropbox не предоставлен.");return;
            }catch(SocketTimeoutException ignored){}catch(IOException|RuntimeException ignored){if(closed.get())return;}
        }
    }
    static Map<String,String> parse(String target){
        try{URI u=URI.create(target);if(!PATH.equals(u.getPath())||u.getRawQuery()==null||u.isAbsolute())return null;
            Map<String,String> q=new HashMap<>();for(String p:u.getRawQuery().split("&")){int i=p.indexOf('=');if(i<1)return null;String k=URLDecoder.decode(p.substring(0,i),"UTF-8"), v=URLDecoder.decode(p.substring(i+1),"UTF-8");if(q.put(k,v)!=null)return null;}return q;
        }catch(Exception e){return null;}
    }
    private static String line(InputStream in,int max)throws IOException{
        ByteArrayOutputStream b=new ByteArrayOutputStream();int v;while((v=in.read())!=-1){if(v=='\n')break;if(v!='\r'){if(b.size()>=max)throw new IOException("HTTP line limit");b.write(v);}}return v==-1&&b.size()==0?null:new String(b.toByteArray(),StandardCharsets.US_ASCII);
    }
    private static void reply(Socket s,int status,String message,boolean link)throws IOException{
        String html="<!doctype html><html lang='ru'><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>Мой концерт</title><style>body{font-family:system-ui;background:#111417;color:#f0f3f4;margin:32px;max-width:500px;line-height:1.55}a{display:inline-block;color:#0d1b20;background:#91b9c9;padding:12px 20px;border-radius:10px;font-weight:bold;text-decoration:none}</style><h1>Мой концерт</h1><p>"+message+"</p>"+(link?"<a href='myconcert-auth://return'>Вернуться в Мой концерт</a>":"")+"</html>";
        byte[] body=html.getBytes(StandardCharsets.UTF_8);OutputStream out=s.getOutputStream();out.write(("HTTP/1.1 "+status+(status==200?" OK":" Bad Request")+"\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: "+body.length+"\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nX-Content-Type-Options: nosniff\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));out.write(body);out.flush();
    }
    private void finish(String code,String error){if(completed.compareAndSet(false,true)){close();result.accept(code,error);}}
    public void close(){if(closed.compareAndSet(false,true)){for(ServerSocket s:servers)try{s.close();}catch(IOException ignored){}}}
}
