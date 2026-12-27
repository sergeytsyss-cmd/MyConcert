package org.apache.logging.log4j;
public interface Logger {
    LogBuilder atDebug(); LogBuilder atError(); LogBuilder atInfo(); LogBuilder atLevel(Level level);
    LogBuilder atTrace(); LogBuilder atWarn();
    void log(Level level,String message,Throwable cause);
    void warn(String message);
}
