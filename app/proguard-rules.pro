# kotlinx.serialization : conserve les sérialiseurs générés pour nos modèles
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.lovehina13.nflpredictions.**$$serializer { *; }
-keepclassmembers class com.lovehina13.nflpredictions.** { *** Companion; }
-keepclasseswithmembers class com.lovehina13.nflpredictions.** { kotlinx.serialization.KSerializer serializer(...); }
-keepclassmembers enum com.lovehina13.nflpredictions.** { *; }

# OkHttp : fournisseurs TLS optionnels absents d'Android
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
