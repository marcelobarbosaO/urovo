# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

-dontshrink
-keepclasseswithmembernames interface com.suprema.IBioMiniDevice
-keepclasseswithmembernames interface com.suprema.IUsbEventHandler
-keepclasseswithmembernames class com.suprema.android.BioMiniJni
-keepclasseswithmembernames class com.suprema.android.BioMiniJniTest
-keepclasseswithmembernames class com.suprema.CaptureResponder

-keepclasseswithmembernames interface com.suprema.util.IBioMiniCallback
-keepclasseswithmembernames interface com.suprema.util.IBioMiniDeviceCallback

-keep public interface com.suprema.util.IBioMiniCallback {*;}
-keep public interface com.suprema.util.IBioMiniDeviceCallback {*;}

-keep public interface com.suprema.IBioMiniDevice {*;}
-keep public class com.suprema.IBioMiniDevice$** {*;}
-keep public interface com.suprema.IBioMiniDevice$** {*;}
-keep public interface com.suprema.IUsbEventHandler {*;}

-keep class com.suprema.devices.BioMiniOC4 {
	#noinspection ShrinkerUnresolvedReference
	enum **;
	public final byte[] m_ImageLast;
	private boolean SetOC4IntegrationTime(int,int);
}
-keep class com.suprema.devices.*{
	#noinspection ShrinkerUnresolvedReference
	enum **;
	public final byte[] m_ImageLast;
}
-keep class com.suprema.hid.*{
	#noinspection ShrinkerUnresolvedReference
	enum **;
	public byte[] m_ImageLast;
}
-keep public enum com.suprema.IUsbEventHandler$** {
    **[] $VALUES;
    public *;
}
-keep class com.suprema.BioMiniFactory {
    public *;
    #noinspection ShrinkerUnresolvedReference
    enum **;
}
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-keep class com.suprema.CaptureResponder {
	public *;
}

-keepattributes InnerClasses

-keep class com.suprema.util.IBridgeCallback
-keep class com.suprema.util.IBridgeCallback{
	public *;
}
-keep class com.suprema.util.Security{
	public *;
}
-keep class com.suprema.util.Logger{
	public *;
}
-keep class com.android.biomini.BioMiniAndroid {
	public *;
	#noinspection ShrinkerUnresolvedReference
	public enum **;
}

-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
    public static *** i(...);
}
#urovo标准SDK混淆规则
-dontwarn com.lib.**
-keep class com.lib.**{*;}
-dontwarn android.device.**
-keep class android.device.**{*;}
-dontwarn android.content.**
-keep class android.content.**{*;}
-dontwarn android.os.**
-keep class android.os.**{*;}