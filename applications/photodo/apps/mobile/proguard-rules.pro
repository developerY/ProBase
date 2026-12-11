# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep kotlinx.serialization and PhotoTodoRoute models for backstack JSON persistence
-keepattributes *Annotation*, Signature, InnerClasses
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
    @kotlinx.serialization.Serializable *;
}
-keep class com.zoewave.probase.photodo.model.navigation.** { *; }
-keepclassmembers class com.zoewave.probase.photodo.model.navigation.** { *; }
