package ru.myconcert.stage;
public class SongPreviewPlanTest {
    private static int checks;
    private static void equal(String expected,String actual){checks++;if(!expected.equals(actual))throw new AssertionError("Expected '"+expected+"' got '"+actual+"'");}
    private static String preview(String source,int available){return SongPreviewPlan.fit(SongPreviewPlan.firstLine(source),available,String::length);}
    public static void main(String[] args){
        equal("Стояли и ждали, и в крошево льда",preview("Стояли и ждали, и в крошево льда\nНе целясь, кидали",80));
        equal("Шла Маша",preview("Шла Маша и упала", "Шла Маша и".length()));
        equal("Шла Маша и упала",preview("Шла Маша и упала потом", "Шла Маша и упала".length()));
        equal("Шла Маша и упала",preview("Шла Маша и упала потом", "Шла Маша и упала пот".length()));
        equal("Шла Маша и",preview("Шла Маша и\nупала", 100)); // a complete authored line is intact
        equal("Смотрю",preview("Смотрю в и на небо", "Смотрю в и на".length()));
        equal("Смотрю",preview("Смотрю ИЗ-ЗА облака", "Смотрю ИЗ-ЗА".length()));
        equal("Маша",preview("Маша, и, если будет", "Маша, и, если".length()));
        equal("Однажды",preview("Однажды — снова", "Однажды —".length()));
        equal("Ветер",preview("\r\n \t\r\n  Ветер\rк ночи", 50));
        equal("Первая строка",preview("\ufeff\tПервая\u00a0 строка\u2028Вторая", 50));
        equal("Первая",preview("Первая\rВторая", 50));
        equal("",preview(" \n\t", 100));
        equal("",preview("Сверхдлинноеслово и ещё", 6));
        equal("",preview("И снова", 1));
        equal("",preview("Слова", 0));
        equal("Здесь",preview("Здесь на улице", "Здесь на".length()));
        equal("Мне нравится",preview("Мне нравится песня", "Мне нравится пе".length()));
        equal("Снежно-белый",preview("Снежно-белый ветер", "Снежно-белый ве".length()));
        equal("Который",preview("Который идёт", "Который и".length()));
        equal("Это глупо, наивно и, верно",preview("Это глупо, наивно и, верно,\nВторая строка",100));
        equal("Квазимодо, Носферату",preview("Квазимодо, Носферату,",100));
        equal("Город",preview("Город!?",5));
        equal("Свет",preview("Свет…",4));
        equal("Снег",preview("Снег —",4));
        equal("Слово",preview("Слово, — следующее",5));
        equal("Ветер",preview("Ветер, и, потом", "Ветер, и,".length()));
        equal("Шла Маша",preview("Шла Маша, потом", "Шла Маша".length()));
        equal("Здесь",preview("Здесь: в саду", "Здесь: в".length()));
        equal("Первый, второй",preview("Первый, второй. Третий", "Первый, второй".length()));
        equal("Снежно-белый",preview("Снежно-белый!",100));
        equal("«Слово",preview("«Слово».",100));
        equal("",preview("… — !?\nВторая строка",100));
        equal("Слово",SongPreviewPlan.fit("Слово,  ",5,String::length));
        equal("Слово",SongPreviewPlan.firstLine("Слово,  \nДругая строка"));
        // Actual text measurement may be non-monospaced; the plan gets its size from the view's paint.
        equal("WWW",SongPreviewPlan.fit("WWW iii",19,text->{float total=0;for(char c:text.toCharArray())total+=c=='W'?6:2;return total;}));
        String raw=" \n  Шла Маша и упала\n  Вторая строка";
        preview(raw,11);equal(" \n  Шла Маша и упала\n  Вторая строка",raw);
        System.out.println("SongPreviewPlanTest: "+checks+" checks passed");
    }
}
