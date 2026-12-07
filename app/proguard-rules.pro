# Kotlinx Serialization (models, API DTOs, Gmail DTOs, OTA DTOs)
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.ambient.weatherlauncher.data.**$$serializer { *; }
-keepclassmembers class com.ambient.weatherlauncher.data.** { *** Companion; }
-keepclasseswithmembers class com.ambient.weatherlauncher.data.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.ambient.weatherlauncher.data.model.** { *; }
-keep,includedescriptorclasses class com.ambient.weatherlauncher.data.api.** { *; }
-keep,includedescriptorclasses class com.ambient.weatherlauncher.data.gmail.** { *; }

# Retrofit & OkHttp
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# ML Kit / Play Services optional references
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
