package ru.myconcert.stage;
public final class AuthClipboardPlanTest {
    static int checks;
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        check("1234567".equals(AuthClipboardPlan.candidate(" 1234567\n")),"trim copied digits");
        check("AbC123_x-Y.z".equals(AuthClipboardPlan.candidate("AbC123_x-Y.z")),"opaque token");
        for(String v:new String[]{null,"","hi","http://example.test/12345","hello world","secret","ключ123","12 3456","test@example.com",".../"})check(AuthClipboardPlan.candidate(v)==null,"reject noncode");
        String a="1234567",b="9876543";long before=AuthClipboardPlan.signature(a);
        check(!AuthClipboardPlan.acceptAutomatic(false,true,before,b),"not returned");
        check(!AuthClipboardPlan.acceptAutomatic(true,false,before,b),"existing input never erased");
        check(!AuthClipboardPlan.acceptAutomatic(true,true,before,a),"old clipboard not inserted automatically");
        check(AuthClipboardPlan.acceptAutomatic(true,true,before,b),"new code after return");
        check(!AuthClipboardPlan.acceptAutomatic(true,true,before,null),"empty invalid");
        System.out.println("AuthClipboardPlanTest: "+checks+" checks passed");
    }
}
