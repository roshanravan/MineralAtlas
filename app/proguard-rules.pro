# MineralAtlas R8 / ProGuard Configuration (v1.8.2+)
# Minimal, deterministic rules preserving runtime safety and Play Console stack traces.

# Keep source file names and line numbers for Play Console deobfuscation via mapping.txt
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin enum values(), valueOf(), and entries used in SQLite/Preferences serialization
-keepclassmembers enum com.roshanravan.mineralatlas.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static kotlin.enums.EnumEntries getEntries();
}

# Preserve Kotlin metadata annotations used by Compose/Navigation reflection if any
-keep class kotlin.Metadata { *; }

# Keep BuildConfig flags intact for distribution flavor gating
-keep class com.roshanravan.mineralatlas.BuildConfig { *; }

# Keep FileProvider & AndroidX core entry points (consumer ProGuard rules from AARs also apply)
-keep class androidx.core.content.FileProvider { *; }
