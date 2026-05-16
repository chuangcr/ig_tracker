-keep class com.visionwild.igtracker.data.model.** { *; }
-keep class com.visionwild.igtracker.data.local.** { *; }
-keepattributes *Annotation*
-dontwarn okhttp3.**
-dontwarn okio.**

# Strip debug/verbose log calls in release builds — 避免 sessionid、user pk 等敏感資料
# 被 logcat 觀察者 (USB / 第三方 app via READ_LOGS on rooted device) 收走
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
