# makmirzaCar 2.0 Release ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep MapLibre GL & JNI bindings
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**

# Keep OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep ZXing QR encoder
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Keep app entry points & system services
-keep class com.makmirza.car.MainActivity { *; }
-keep class com.makmirza.car.services.CarNotificationListener { *; }
