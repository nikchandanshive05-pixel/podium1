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
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class app.podiumpodcasts.podium.**$$serializer { *; }
-keepclassmembers class app.podiumpodcasts.podium.** {
    *** Companion;
}
-keepclasseswithmembers class app.podiumpodcasts.podium.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep @kotlinx.serialization.Serializable class * { *; }
-keep class app.podiumpodcasts.podium.ui.DeepLink { *; }
-keep class * extends app.podiumpodcasts.podium.ui.DeepLink { *; }
-keep class app.podiumpodcasts.podium.ui.DetailPaneKey { *; }
-keep class * extends app.podiumpodcasts.podium.ui.DetailPaneKey { *; }

# xmlutil
-keep class nl.adaptivity.xmlutil.** { *; }
-dontwarn nl.adaptivity.xmlutil.**

# rssparser
-keep class com.prof18.rssparser.** { *; }
-dontwarn com.prof18.rssparser.**

# ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**