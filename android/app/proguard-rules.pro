# f-TAP Release R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

# Keep all Android entry points & ViewModels (never stripped or renamed by R8)
-keep class com.theftap.FTapApplication { *; }
-keep class com.theftap.MainActivity { *; }
-keep class com.theftap.SobrietyAlarmActivity { *; }
-keep class com.theftap.Api34ScreenCaptureBridge { *; }
-keep class com.theftap.Api35ScreenRecordBridge { *; }
-keep class com.theftap.viewmodel.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Keep models, services, and all enums used with valueOf/entries/EnumMap
-keep class com.theftap.model.** { *; }
-keep class com.theftap.service.** { *; }
-keep class com.theftap.data.SecureKeyVault { *; }
-keep class com.theftap.engine.LegalTab { *; }
-keep class com.theftap.engine.BartenderPose { *; }
-keep class com.theftap.engine.StageReactionType { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Kotlin Coroutines MainDispatcher & ServiceLoader classes
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Preserve offline ML Kit OCR & Google Play Services Tasks
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# Optional reflection-detected Chip-AI & LiteRT-LM hooks
-dontwarn com.google.mlkit.genai.**
-dontwarn com.google.ai.edge.litertlm.**

# Strip debug logging bytecode from release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# Preserve Embedded 100% Offline Neural Voice Engine (sherpa-onnx JNI & Kotlin API)
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**

# Keep AndroidX FileProvider for sharing compact transparent bartender PNGs
-keep class androidx.core.content.FileProvider { *; }
