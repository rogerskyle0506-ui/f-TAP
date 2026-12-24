# f-TAP Production R8 Hardening Rules
-keep class com.theftap.model.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Android system-bound components
-keep class com.theftap.service.** { *; }

# Preserve offline ML Kit OCR classes
-keep class com.google.mlkit.vision.text.** { *; }
-dontwarn com.google.mlkit.**

# Optional reflection-detected Chip-AI & LiteRT-LM hooks
-dontwarn com.google.mlkit.genai.**
-dontwarn com.google.ai.edge.litertlm.**

# Strip all debug logging bytecode from release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}
