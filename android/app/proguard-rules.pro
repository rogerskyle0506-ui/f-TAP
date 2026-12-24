# Keep f-TAP models and optional reflection-detected AI SDK hooks intact if minification is enabled later
-keep class com.theftap.model.** { *; }
-dontwarn com.google.mlkit.genai.**
-dontwarn com.google.ai.edge.litertlm.**
