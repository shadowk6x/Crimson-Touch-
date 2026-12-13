# R8 / ProGuard rules for Crimson Touch

-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses, RuntimeVisibleAnnotations, AnnotationDefault

# Injekt resolves registered types through the generic superclass of its
# runtime type tokens. Keep those token subclasses and their Signature data in
# minified builds so FullTypeReference can recover the concrete type.
-keep,allowshrinking class * extends uy.kohesive.injekt.api.FullTypeReference

# Suppress optional library missing class warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn io.ktor.**
-dontwarn coil3.**

# Aniyomi / Tachiyomi Extensions & Injekt (dynamically loaded extensions)
-keep class eu.kanade.** { *; }
-dontwarn eu.kanade.**
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class uy.kohesive.injekt.** { *; }
-dontwarn uy.kohesive.injekt.**

# Extensions are loaded after R8 has run and share these host classes through
# ChildFirstPathClassLoader. Keep their binary names and members stable: the
# extension APKs were compiled against the public RxJava 1 and OkHttp APIs.
-keep class rx.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class org.jsoup.** { *; }
-keep class tachiyomi.** { *; }

# Source implementations use Jsoup types in overridden parser methods, and
# configurable extensions call the host's AndroidX Preference API by name.
-keep class androidx.preference.** { *; }

# OkHttp Zstandard compression JNI classes
-keep class com.squareup.zstd.** { *; }
-dontwarn com.squareup.zstd.**

# Kotlinx Serialization
-keepattributes *Annotation*,ElementValuePairs,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializer *** companion(...);
}
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <init>(...);
}
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,allowobfuscation,allowshrinking class * implements kotlinx.serialization.KSerializer

# Application Domain Models & Serialization Targets
-keep @kotlinx.serialization.Serializable class com.crimson.touch.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable class com.crimson.touch.** { *; }
-keep class com.crimson.touch.core.model.** { *; }
