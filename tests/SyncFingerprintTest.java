package ru.myconcert.stage;
import java.util.*;

public final class SyncFingerprintTest {
    static int n;
    static final String A="0123456789abcdef0123456789abcdef",B="abcdef0123456789abcdef0123456789";
    static void ok(boolean v){if(!v)throw new AssertionError("case "+n);n++;}
    static SyncFingerprint.Row row(String name,String token){return new SyncFingerprint.Row(name,token,"2026-12-27T10:00:00Z",123);}
    static String stamp(SyncFingerprint.Row... rows)throws Exception{return SyncFingerprint.of("yandex",Arrays.asList(rows));}
    public static void main(String[] args)throws Exception{
        SyncFingerprint.Row song=row("Первая.docx",A),second=row("Вторая.docx",B);
        String initial=stamp(song,second);
        ok(!initial.isEmpty()&&initial.length()==64);
        ok(initial.equals(stamp(second,song)));
        ok(!initial.equals(stamp(row("Первая.docx",B),second)));
        ok(!initial.equals(stamp(row("Переименована.docx",A),second)));
        ok(!initial.equals(stamp(song)));
        ok(!initial.equals(stamp(song,second,row("Третья.docx",A))));
        ok(!initial.equals(stamp(new SyncFingerprint.Row(song.name,A,"2026-12-27T12:00:00Z",123),second)));
        ok(!initial.equals(stamp(new SyncFingerprint.Row(song.name,A,song.modified,124),second)));
        ok(!stamp().isEmpty());
        ok(stamp(row("Нет контрольной суммы.docx","2026-12-27T12:00:00Z")).isEmpty());
        ok(stamp(new SyncFingerprint.Row(song.name,A,song.modified,-1)).isEmpty());
        ok(stamp(song,row("ПЕРВАЯ.docx",A)).isEmpty());
        ok(!SyncFingerprint.matches("",""));
        ok(!SyncFingerprint.matches(initial,""));
        ok(SyncFingerprint.matches(initial,initial));
        ok(SyncFingerprint.strong("dropbox","revision-token")&&!SyncFingerprint.strong("dropbox",""));
        ok(!SyncFingerprint.strong("yandex","modified")&&!SyncFingerprint.strong("saf",A));
        ok(SyncFingerprint.hex(new byte[]{0,15,16,-1}).equals("000f10ff"));
        // Metadata changes also invalidate the previous fully completed state.
        ok(!stamp(row("my-concert-data.txt",A),row("mc1_old.json",A)).equals(stamp(row("my-concert-data.txt",B),row("mc1_new.json",B))));
        System.out.println("SyncFingerprintTest: "+n+" cases passed");
    }
}
