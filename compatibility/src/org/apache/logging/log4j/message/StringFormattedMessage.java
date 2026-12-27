package org.apache.logging.log4j.message;
public final class StringFormattedMessage implements Message {
    private static final long serialVersionUID=1L;
    private final String format; private final Object[] args;
    public StringFormattedMessage(String format,Object... args){this.format=format;this.args=args==null?new Object[0]:args.clone();}
    public String getFormattedMessage(){try{return String.format(java.util.Locale.ROOT,format,args);}catch(RuntimeException e){return String.valueOf(format);}}
    public String getFormat(){return format;}
    public Object[] getParameters(){return args.clone();}
    public Throwable getThrowable(){return args.length>0&&args[args.length-1] instanceof Throwable?(Throwable)args[args.length-1]:null;}
    @Override public String toString(){return getFormattedMessage();}
}
