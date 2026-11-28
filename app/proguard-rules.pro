# Memento release ProGuard rules (MVP uses debug APK; keep Room/WorkManager/Compose entry points safe)
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <methods>;
}
-keep class com.memento.data.db.** { *; }
-keep class com.memento.platform.scheduler.** { *; }
