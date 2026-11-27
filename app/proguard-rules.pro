-dontwarn okhttp3.internal.platform.**
-keep,allowobfuscation @interface kotlinx.serialization.SerialName
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <gaz> {
    <fields>;
}
-keepclassmembers,allowobfuscation class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepclassmembers class * {
    @retrofit2.http.* <methods>;
}
-keep,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}