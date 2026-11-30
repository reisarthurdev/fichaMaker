# kotlinx.serialization: mantém os serializers gerados das fichas salvas em JSON.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class com.reisarthurdev.fichamaker.data.model.**$$serializer { *; }
-keepclassmembers class com.reisarthurdev.fichamaker.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.reisarthurdev.fichamaker.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
