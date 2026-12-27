package ru.myconcert.stage;
import java.util.Arrays;
final class RenamePlanTest {
    private static int checks;
    private static void test(boolean b,String description){checks++;if(!b)throw new AssertionError(description);}
    public static void main(String[] args){
        test("Новое название.docx".equals(RenamePlan.target("Новое название","Старое.docx")),"DOCX extension");
        test("Новое название.DOC".equals(RenamePlan.target("Новое название","Старое.DOC")),"original DOC extension and case");
        test(RenamePlan.requested("Старое","Новое"),"local title changed");
        test(!RenamePlan.requested("Старое","Старое"),"do not rename linked file without title edit");
        test(!RenamePlan.requested(null,"Новое"),"no assumed baseline");
        test(RenamePlan.occupied("Старое.docx","Новое.docx",Arrays.asList("Старое.docx","НОВОЕ.DOCX")),"case-insensitive collision");
        test(!RenamePlan.occupied("Старое.docx","СТАРОЕ.docx",Arrays.asList("Старое.docx")),"case-only change not a different file");
        test(!RenamePlan.occupied("Старое.docx","Новое.docx",Arrays.asList("Старое.docx","Другое.docx")),"free destination");
        test(RenamePlan.confirmed("old.docx","new.docx",false,true,"sha","sha","",""),"recover move by exact bytes");
        test(RenamePlan.confirmed("old.docx","new.docx",false,true,"old","new","id:1","id:1"),"recover move by stable resource ID");
        test(!RenamePlan.confirmed("old.docx","new.docx",true,true,"sha","sha","id:1","id:1"),"both paths exist, no acknowledgement");
        test(!RenamePlan.confirmed("old.docx","new.docx",false,true,"one","other","id:1","id:2"),"unrelated destination");
        test(!RenamePlan.confirmed("old.docx","new.docx",false,false,"one","one","id:1","id:1"),"missing destination");
        test(!RenamePlan.confirmed("old.docx","new.docx",false,true,"","","",""),"no verification evidence");
        System.out.println("RenamePlanTest: "+checks+" checks passed");
    }
}
