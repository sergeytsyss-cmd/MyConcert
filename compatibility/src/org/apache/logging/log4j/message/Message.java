package org.apache.logging.log4j.message;
public interface Message extends java.io.Serializable {
    String getFormattedMessage();
    String getFormat();
    Object[] getParameters();
    Throwable getThrowable();
}
