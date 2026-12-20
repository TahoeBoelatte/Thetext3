# Project-specific ProGuard rules.

# Preserve JNI native method names used by the C++ engine.
-keepclasseswithmembernames class * {
    native <methods>;
}
