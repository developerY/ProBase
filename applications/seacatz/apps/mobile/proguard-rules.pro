-keep class kotlinx.serialization.** { *; }
-keep class * extends kotlinx.serialization.KSerializer { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

-keep class dagger.** { *; }
-keep class hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ActivityComponentManager { *; }

-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn org.slf4j.impl.StaticLoggerBinder
