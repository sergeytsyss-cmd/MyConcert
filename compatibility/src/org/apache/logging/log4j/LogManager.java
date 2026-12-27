package org.apache.logging.log4j;
import org.apache.logging.log4j.util.Supplier;
import org.apache.logging.log4j.message.Message;
/** The exact subset of logging API invoked by the bundled POI 5.2.5.
 *  Standard JUL logging, no reflection or Java 9+ APIs. Not a general Log4j implementation. */
public final class LogManager {
    private LogManager(){}
    public static Logger getLogger(Class<?> type){return getLogger(type.getName());}
    public static Logger getLogger(String name){return new Adapter(java.util.logging.Logger.getLogger(name));}
    static java.util.logging.Level jul(Level level){
        switch(level){case TRACE:return java.util.logging.Level.FINER;case DEBUG:return java.util.logging.Level.FINE;
        case INFO:return java.util.logging.Level.INFO;case WARN:return java.util.logging.Level.WARNING;
        default:return java.util.logging.Level.SEVERE;}
    }
    private static final class Adapter implements Logger {
        final java.util.logging.Logger logger;
        Adapter(java.util.logging.Logger logger){this.logger=logger;}
        public LogBuilder atLevel(Level level){return new Builder(logger,jul(level));}
        public LogBuilder atTrace(){return atLevel(Level.TRACE);}
        public LogBuilder atDebug(){return atLevel(Level.DEBUG);}
        public LogBuilder atInfo(){return atLevel(Level.INFO);}
        public LogBuilder atWarn(){return atLevel(Level.WARN);}
        public LogBuilder atError(){return atLevel(Level.ERROR);}
        public void log(Level level,String msg,Throwable t){logger.log(jul(level),msg,t);}
        public void warn(String msg){logger.warning(msg);}
    }
    private static final class Builder implements LogBuilder {
        final java.util.logging.Logger logger;final java.util.logging.Level level;Throwable error;
        Builder(java.util.logging.Logger logger,java.util.logging.Level level){this.logger=logger;this.level=level;}
        public LogBuilder withThrowable(Throwable t){error=t;return this;}
        private void write(String message,Object... args){
            if(!logger.isLoggable(level))return;
            String value=String.valueOf(message);
            for(Object arg:args){int i=value.indexOf("{}");if(i<0)break;value=value.substring(0,i)+String.valueOf(arg)+value.substring(i+2);}
            logger.log(level,value,error);
        }
        public void log(CharSequence msg){write(String.valueOf(msg));}
        public void log(String msg){write(msg);}
        public void log(String msg,Object a){write(msg,a);}
        public void log(String msg,Object a,Object b){write(msg,a,b);}
        public void log(String msg,Object a,Object b,Object c){write(msg,a,b,c);}
        public void log(String msg,Object a,Object b,Object c,Object d){write(msg,a,b,c,d);}
        public void log(Supplier<?> s){if(logger.isLoggable(level)){Object x=s.get();write(x instanceof Message?((Message)x).getFormattedMessage():String.valueOf(x));}}
    }
}
