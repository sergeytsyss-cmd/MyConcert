package ru.myconcert.stage;
/** Internet capability and validation matter; airplane mode itself does not. */
final class OfflinePolicy {
    static boolean allowsCloud(boolean internet,boolean validated){return internet&&validated;}
}
