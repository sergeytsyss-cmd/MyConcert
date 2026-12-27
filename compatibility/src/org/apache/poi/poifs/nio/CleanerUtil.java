package org.apache.poi.poifs.nio;
import java.io.IOException;
import java.nio.ByteBuffer;
/** On Android, do not attempt JDK-private explicit unmapping. The app always
 * reads DOC files in memory; ordinary buffer collection is sufficient. */
public final class CleanerUtil {
    private CleanerUtil(){}
    public static final boolean UNMAP_SUPPORTED=false;
    public static final String UNMAP_NOT_SUPPORTED_REASON="Explicit JDK buffer unmapping is unavailable on Android";
    @FunctionalInterface public interface BufferCleaner {void freeBuffer(ByteBuffer b)throws IOException;}
    public static BufferCleaner getCleaner(){throw new UnsupportedOperationException(UNMAP_NOT_SUPPORTED_REASON);}
}
