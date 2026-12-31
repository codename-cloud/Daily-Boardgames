# Proguard rules

# Preserve Moshi reflection DTOs and Kotlin metadata used by GitHubUpdater
-keep class kotlin.Metadata { *; }
-keep class com.example.common.GitHub*Dto { *; }
-keepclassmembers class com.example.common.GitHub*Dto { *; }
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature

# OkHttp 4.10 optional non-Android TLS provider checks
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
