-keepattributes *Annotation*, InnerClasses
-keep class com.vyora.editor.data.model.** { *; }
-keep class com.vyora.editor.data.db.** { *; }
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    public static ** INSTANCE;
}
-keep,includedescriptorclasses class com.vyora.editor.data.model.**$$serializer { *; }
-dontwarn androidx.media3.**
