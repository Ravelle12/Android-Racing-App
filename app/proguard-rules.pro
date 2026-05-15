# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
# Ktor
-keep class io.ktor.** { *; }
# Firebase
-keep class com.google.firebase.** { *; }
