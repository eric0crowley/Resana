# Rasana release rules: keep transport/QR entry points; libraries carry their own consumer rules.
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault
-keep class com.google.android.gms.nearby.** { *; }
-keep class com.google.zxing.** { *; }
-dontwarn com.google.android.gms.**
-dontwarn org.conscrypt.**
