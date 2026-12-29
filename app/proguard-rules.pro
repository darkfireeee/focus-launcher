# Keep SQLCipher, Room, and kotlinx.serialization models for R8 release builds
-keep class net.zetetic.** { *; }
-keep class kotlinx.serialization.** { *; }
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    static ** INSTANCE;
}
-keep,includedescriptorclasses class com.focuslauncher.**$$serializer { *; }
-keepclassmembers class com.focuslauncher.** {
    *** Companion;
}
-keepclasseswithmembers class com.focuslauncher.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.focuslauncher.core.data.db.** { *; }
-keep class com.focuslauncher.core.domain.model.** { *; }
-keep class com.focuslauncher.core.uiengine.pack.** { *; }
-keep class com.focuslauncher.core.ai.** { *; }
