# Preserve kotlinx.serialization metadata for strict Gemini JSON schemas
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.regionalfoodscanner.app.**$$serializer { *; }
-keepclassmembers class com.regionalfoodscanner.app.** {
    *** Companion;
}
