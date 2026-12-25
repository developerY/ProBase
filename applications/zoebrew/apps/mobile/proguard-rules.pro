# Keep Kotlinx Serialization models, companion objects, and synthetic serializers
-keep class com.zoewave.probase.zoebrew.model.** { *; }
-keep class com.zoewave.probase.zoebrew.model.**$* { *; }
-keep class com.zoewave.probase.zoebrew.model.**$$* { *; }
-keep class com.zoewave.probase.zoebrew.model.**$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.**$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.Product$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.Order$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.CartItem$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.ZoeBrewCatalogBundle$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.ZoeBrewLocation$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.RewardOffer$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.RewardCatalogueItem$$serializer { *; }
-keep class com.zoewave.probase.zoebrew.model.AcademyLesson$$serializer { *; }

-keepclassmembers class com.zoewave.probase.zoebrew.model.** {
    *** Companion;
    *** serializer(...);
}
-keep class * implements kotlinx.serialization.KSerializer { *; }
-keepclassmembers class * implements kotlinx.serialization.KSerializer { *; }

# Keep Room entities & database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.zoewave.probase.zoebrew.db.** { *; }

# Keep attributes required for kotlinx.serialization reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
