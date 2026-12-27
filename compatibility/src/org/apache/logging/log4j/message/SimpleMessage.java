package org.apache.logging.log4j.message;
public final class SimpleMessage implements Message {
    private static final long serialVersionUID=1L;
    private final String message;
    public SimpleMessage(CharSequence message){this.message=String.valueOf(message);}
    public SimpleMessage(String message){this((CharSequence)message);}
    public String getFormattedMessage(){return message;}
    public String getFormat(){return message;}
    public Object[] getParameters(){return null;}
    public Throwable getThrowable(){return null;}
    @Override public String toString(){return message;}
}
