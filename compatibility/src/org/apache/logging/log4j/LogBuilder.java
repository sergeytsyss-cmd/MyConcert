package org.apache.logging.log4j;
import org.apache.logging.log4j.util.Supplier;
public interface LogBuilder {
    LogBuilder withThrowable(Throwable error);
    void log(CharSequence message);
    void log(String message);
    void log(String message,Object p0);
    void log(String message,Object p0,Object p1);
    void log(String message,Object p0,Object p1,Object p2);
    void log(String message,Object p0,Object p1,Object p2,Object p3);
    void log(Supplier<?> message);
}
