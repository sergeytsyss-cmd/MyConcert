package ru.myconcert.stage;
import java.net.URLDecoder;
public class YandexReadPolicyTest {
    static int checks=0;
    static void check(boolean b){if(!b)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args)throws Exception{
        check(YandexReadPolicy.transientStatus(500));check(YandexReadPolicy.transientStatus(503));check(YandexReadPolicy.transientStatus(429));
        check(!YandexReadPolicy.transientStatus(401));check(!YandexReadPolicy.transientStatus(404));
        check(YandexReadPolicy.fallbackStatus(400));check(YandexReadPolicy.confirmedMissing(404,404));
        check(!YandexReadPolicy.confirmedMissing(500,404));check(!YandexReadPolicy.confirmedMissing(404,500));
        String endpoint="https://cloud-api.yandex.net/v1/disk/resources";
        String primary=YandexReadPolicy.listingUrl(endpoint,"/Тексты песен",0,100,false);
        String secondary=YandexReadPolicy.listingUrl(endpoint,"/Тексты песен",50,50,true);
        check(URLDecoder.decode(primary,"UTF-8").equals(endpoint+"?path=/Тексты песен&limit=100&offset=0"));
        check(URLDecoder.decode(secondary,"UTF-8").equals(endpoint+"?path=disk:/Тексты песен&limit=50&offset=50"));
        check(!primary.contains("fields="));check(YandexReadPolicy.complete(0,0,100,0));
        check(!YandexReadPolicy.complete(0,50,100,130));check(YandexReadPolicy.complete(100,30,50,130));
        try{YandexReadPolicy.complete(0,0,100,50);throw new AssertionError("incomplete page");}catch(java.io.IOException expected){checks++;}
        check(YandexReadPolicy.complete(0,20,100,-1));check(!YandexReadPolicy.complete(0,100,100,-1));
        System.out.println("YandexReadPolicyTest: "+checks+" checks passed");
    }
}
