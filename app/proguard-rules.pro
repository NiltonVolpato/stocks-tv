# Keep kotlinx.serialization serializers for Yahoo DTOs and Navigation routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class to.volpa.stockstv.**$$serializer { *; }
-keepclassmembers class to.volpa.stockstv.** {
    *** Companion;
}
-keepclasseswithmembers class to.volpa.stockstv.** {
    kotlinx.serialization.KSerializer serializer(...);
}
