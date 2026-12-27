# Keep application entry points and members; preserve all names for troubleshooting.
-dontobfuscate
-dontoptimize
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keep class ru.myconcert.stage.** { *; }
# The crypto provider performs dynamic lookups and is intentionally kept intact.
-keep class org.bouncycastle.** { *; }
# PDFBox uses dynamic font/encoding and filter dispatch; keep names/constructors.
-keepclassmembers class com.tom_roush.pdfbox.** { public <init>(...); }
# ServiceLoader classes referred to by resource files.
# Known optional desktop-only and optional logging backends, not Android dependencies.
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**
-dontwarn javax.naming.**
-dontwarn javax.management.**
-dontwarn java.beans.**
-dontwarn java.lang.management.**
-dontwarn org.apache.xmlbeans.**
-dontwarn org.apache.logging.log4j.core.**
-dontwarn org.apache.commons.logging.**
-dontwarn org.slf4j.**
-dontwarn org.apache.commons.compress.**
-dontwarn org.apache.xml.**
-dontwarn org.openxmlformats.**
-dontwarn org.w3.x2000.**
-dontwarn com.microsoft.**
-dontwarn sun.misc.**
-dontwarn jdk.internal.**
# In classfile mode, LambdaMetafactory is a JVM bootstrap; D8 desugars it in the next step.
-dontwarn java.lang.invoke.LambdaMetafactory
# Optional PDF JPEG2000 image codec already absent from the bundled AAR. Text extraction unchanged.
-dontwarn com.gemalto.jp2.JP2Decoder
-dontwarn com.gemalto.jp2.JP2Encoder
