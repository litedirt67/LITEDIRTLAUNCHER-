# Litedirt Launcher ProGuard / R8 Rules (Ready for R8 verification)

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Coroutines & Serialization
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.flow.**

# Keep Litedirt domain models & database entities if R8 minification is enabled after testing
-keep class com.litedirts.launcher.core.model.** { *; }
-keep class com.litedirts.launcher.core.database.** { *; }
-keep class com.litedirts.launcher.controls.** { *; }
