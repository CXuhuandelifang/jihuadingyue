# Keep Kotlinx Serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.jihuadingyue.app.**$$serializer { *; }
-keepclassmembers class com.jihuadingyue.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.jihuadingyue.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities, enums, and JSON backup payload models intact under R8
-keep class com.jihuadingyue.app.data.local.** { *; }
-keep class com.jihuadingyue.app.data.model.** { *; }
-keep class com.jihuadingyue.app.data.preferences.** { *; }
-keep class com.jihuadingyue.app.data.repository.BackupPayload { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
