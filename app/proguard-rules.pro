# Kotlinx serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.anfaro.courier.**$$serializer { *; }
-keepclassmembers class com.anfaro.courier.** {
    *** Companion;
}
-keepclasseswithmembers class com.anfaro.courier.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor / OkHttp
-dontwarn org.slf4j.**
-dontwarn okhttp3.**
-dontwarn io.ktor.**

# Tink (via security-crypto) references ErrorProne annotations that are
# not shipped at runtime; annotations are stripped, so warn-only is safe.
-dontwarn com.google.errorprone.annotations.**
