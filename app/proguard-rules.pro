# CarPlay Music — release R8 / ProGuard

# Keep line numbers for crash stacks
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin / coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# MediaSessionCompat / notification (reflection + parcelables)
-keep class android.support.v4.media.** { *; }
-keep class androidx.media.** { *; }
-dontwarn android.support.v4.media.**

# Compose (Compose compiler + runtime keep most; keep preview-free release)
-dontwarn androidx.compose.**

# Enums used across Process / Parcel boundaries
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Application entry + exported components
-keep class com.carplay.music.CarPlayMusicApp { *; }
-keep class com.carplay.music.MainActivity { *; }
-keep class com.carplay.music.playback.PlaybackForegroundService { *; }
-keep class com.carplay.music.data.bluetooth.BluetoothMediaNotificationListener { *; }
