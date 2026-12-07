# Hilt
-keep,allowobfuscation,allowshrinking interface dagger.hilt.internal.GeneratedComponent

# Navigation 3 Route Keys (Kotlinx Serialization)
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}

# Room
-keep class * extends androidx.room.RoomDatabase
-keep class androidx.room.migration.Migration
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}

# Health Connect
-keep class androidx.health.connect.client.** { *; }

# Models
-keep class com.zoewave.probase.goswift.model.** { *; }
