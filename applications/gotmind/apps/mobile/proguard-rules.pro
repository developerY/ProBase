# Kotlinx Serialization Rules
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @kotlinx.serialization.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation class * {
    @kotlinx.serialization.* <methods>;
    @kotlinx.serialization.* <fields>;
}

# Keep classes that are specifically serialized by name (including Learn CDN DTOs & Nav3 routes)
-keepnames @kotlinx.serialization.Serializable class com.zoewave.probase.gotmind.**
-keepclassmembers class com.zoewave.probase.gotmind.** {
    <fields>;
    <init>(...);
}
-keepclassmembers class com.zoewave.probase.gotmind.model.learn.** {
    *;
}

# Keep GotMind Catalog & Learn CDN Pipeline Symbols
-keep class com.zoewave.probase.gotmind.data.catalog.ZenCatalog { *; }
-keep interface com.zoewave.probase.gotmind.data.cdn.LearnCdnApi { *; }
-keep class com.zoewave.probase.gotmind.data.cdn.LearnBundleVerifier { *; }
-keep class com.zoewave.probase.gotmind.data.repository.LearnSyncRepository { *; }
-keep class com.zoewave.probase.gotmind.data.worker.LearnSyncWorker { *; }

# Retrofit & OkHttp Rules
-keepattributes RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# Zstd JNI Rules (prevent stripping JNI bridge classes & methods)
-keep class com.github.luben.zstd.** { *; }

# SQLCipher / SQLite JNI Rules
-keep class net.sqlcipher.** { *; }
-keep class net.sqlcipher.database.** { *; }
-keep class androidx.sqlite.db.framework.** { *; }

# Google Tink Ed25519 Rules
-keep class com.google.crypto.tink.** { *; }
-keep class * extends com.google.crypto.tink.KeyTypeManager { *; }
-keep class * extends com.google.crypto.tink.PrimitiveWrapper { *; }

# Google API Client and Joda Time (Dependencies for Tink)
-dontwarn com.google.api.client.http.**
-dontwarn org.joda.time.**
