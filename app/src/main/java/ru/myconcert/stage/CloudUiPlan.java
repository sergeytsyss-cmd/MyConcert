package ru.myconcert.stage;
/** Provider choices and successful first-sync transition, independent of Android UI. */
final class CloudUiPlan {
    static boolean supported(String provider){return "yandex".equals(provider)||"dropbox".equals(provider);}
    static String provider(int choice){
        switch(choice){case 0:return "yandex";case 1:return "dropbox";default:throw new IllegalArgumentException("Invalid cloud provider");}
    }
    static boolean initialSearch(boolean active,boolean folderReady){return active&&!folderReady;}
    static boolean initialProgress(boolean active,boolean folderReady){return active&&folderReady;}
    static boolean showCrossing(boolean stage,boolean manual,boolean folderReady){return folderReady&&(!stage||manual);}
    static boolean showSearch(boolean active,boolean searchingFolder,boolean exit){return active&&searchingFolder&&!exit;}
    static boolean showExchange(boolean stage,boolean manual,boolean searchingFolder,boolean exit){return exit||showCrossing(stage,manual,!searchingFolder);}
    static boolean changedFolder(String completedSession,String completedFolder,String session,String folder){
        return !completedSession.isEmpty()&&completedSession.equals(session)&&!completedFolder.isEmpty()&&!completedFolder.equals(folder);
    }
    static boolean initialComplete(boolean active,boolean initialNeeded,String status){
        return !active&&!initialNeeded&&status!=null&&status.startsWith("Синхронизировано ");
    }
}
