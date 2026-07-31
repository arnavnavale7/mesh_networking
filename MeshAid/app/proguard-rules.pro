# MeshAid ProGuard Rules

# Keep kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.meshaid.**$$serializer { *; }
-keepclassmembers class com.meshaid.** {
    *** Companion;
}
-keepclasseswithmembers class com.meshaid.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities
-keep class com.meshaid.core.database.entity.** { *; }

# Keep crypto classes (reflection may be used)
-keep class com.meshaid.core.crypto.** { *; }

# osmdroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
