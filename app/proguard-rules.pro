# KAPLAN MEKANİK PRO - Release ProGuard / R8 Configuration

# Preserve stack trace line numbers with anonymized SourceFile
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod

# Strip debug/verbose/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Room entities, DAOs and Database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Keep BuildConfig fields
-keep class com.example.BuildConfig { *; }

# PDFBox-Android (Apache PDFBox port references optional desktop/BouncyCastle classes)
-keep class com.tom_roush.pdfbox.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn org.bouncycastle.**

# ML Kit Text Recognition
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# Firebase AI Logic & App Check
-keepattributes *Annotation*
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Firestore POJO / Data classes deserialized via reflection (.toObject / .toObjects)
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers class com.example.data.membership.UserProfile { *; }
-keepclassmembers class com.example.data.membership.AiUsageLog { *; }
-keepclassmembers class com.example.data.membership.SystemErrorLog { *; }
-keepclassmembers class com.example.data.membership.AiCapacityConfig { *; }
-keep class com.example.data.membership.UserProfile { *; }
-keep class com.example.data.membership.AiUsageLog { *; }
-keep class com.example.data.membership.SystemErrorLog { *; }
-keep class com.example.data.membership.AiCapacityConfig { *; }
