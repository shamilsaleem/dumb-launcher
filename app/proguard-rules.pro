# Keep serialization metadata for the launcher state document.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.dumpphone.launcher.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.dumpphone.launcher.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
