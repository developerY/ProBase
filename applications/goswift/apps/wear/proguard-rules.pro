# Hilt
-keep,allowobfuscation,allowshrinking interface dagger.hilt.internal.GeneratedComponent

# Navigation 3 Route Keys (Kotlinx Serialization)
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}
-keep class com.zoewave.probase.goswift.features.main.navigation.GoSwiftDestination** { *; }

# Room 2 & Room 3
-keep class * extends androidx.room.RoomDatabase
-keep class androidx.room.migration.Migration
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class * extends androidx.room3.RoomDatabase
-keep class androidx.room3.migration.Migration
-keepclassmembers class * extends androidx.room3.RoomDatabase {
    <init>();
}

# Health Connect
-keep class androidx.health.connect.client.** { *; }

# Models
-keep class com.zoewave.probase.goswift.model.** { *; }
