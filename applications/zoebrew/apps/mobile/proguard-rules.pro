# Keep Kotlinx Serialization models and companion serializers
-keep class com.zoewave.probase.zoebrew.model.** { *; }
-keep class com.zoewave.probase.zoebrew.model.**$$serializer { *; }
-keepclassmembers class com.zoewave.probase.zoebrew.model.** {
    *** Companion;
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    *;
}
-keep class * extends androidx.room.RoomDatabase { *; }
