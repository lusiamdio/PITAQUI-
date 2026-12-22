# Keep Firestore / Firebase serialized models & annotations
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
-keep class com.example.data.model.** { *; }
-keep class com.example.data.remote.** { *; }

# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Moshi
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
-dontwarn com.squareup.moshi.**
