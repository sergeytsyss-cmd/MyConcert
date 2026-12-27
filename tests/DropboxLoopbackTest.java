package ru.myconcert.stage;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
final class DropboxLoopbackTest {
    private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    private static String request(String path)throws Exception{
        try(Socket s=new Socket("127.0.0.1",DropboxLoopback.PORT)){
            s.setSoTimeout(5000);s.getOutputStream().write(("GET "+path+" HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] b=new byte[2048];int n;while((n=s.getInputStream().read(b))!=-1)data.write(b,0,n);return new String(data.toByteArray(),StandardCharsets.UTF_8);
        }
    }
    public static void main(String[] args)throws Exception{
        check(DropboxLoopback.parse("/other?state=x&code=y")==null,"incorrect path rejected");
        check(DropboxLoopback.parse("/oauth-dropbox?state=x&state=y") == null,"duplicate state rejected");
        check("a+b".equals(DropboxLoopback.parse("/oauth-dropbox?code=a%2Bb").get("code")),"URL decode");
        CountDownLatch result=new CountDownLatch(1);AtomicReference<String> code=new AtomicReference<>(),error=new AtomicReference<>();
        try(DropboxLoopback auth=new DropboxLoopback("test_state",(c,e)->{code.set(c);error.set(e);result.countDown();})){
            auth.start();
            check(request("/oauth-dropbox?state=bad&code=pretend").startsWith("HTTP/1.1 400"),"invalid state fails");
            check(result.getCount()==1,"invalid state not delivered");
            String page=request("/oauth-dropbox?state=test_state&code=sample%2Bauth");
            check(page.startsWith("HTTP/1.1 200"),"valid state succeeds");
            check(page.contains("myconcert-auth://return"),"return link");
            check(!page.contains("sample+auth"),"code not reflected");
            check(result.await(5,TimeUnit.SECONDS),"callback delivered");
            check("sample+auth".equals(code.get())&&error.get()==null,"decoded callback code");
        }
        System.out.println("Dropbox loopback tests passed");
    }
}
