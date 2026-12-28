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

# Preserve readable line numbers for Play Console deobfuscation while hiding original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep enum lookup methods used by persisted preferences (e.g. DesertTrail, GraphicsQuality).
-keepclassmembers enum com.example.game.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Remove verbose debug/verbose Android log calls from optimized release DEX.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
