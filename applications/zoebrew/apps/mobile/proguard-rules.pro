-keep class com.zoewave.probase.zoebrew.model.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keep class * extends androidx.room.RoomDatabase { *; }
