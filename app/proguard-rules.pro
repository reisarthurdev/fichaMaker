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

# Mensagens das salas na rede local (mesmo esquema de serialização).
-keep,includedescriptorclasses class com.reisarthurdev.fichamaker.data.room.**$$serializer { *; }
-keepclassmembers class com.reisarthurdev.fichamaker.data.room.** {
    *** Companion;
}
-keepclasseswithmembers class com.reisarthurdev.fichamaker.data.room.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.reisarthurdev.fichamaker.data.room.RoomMessage$* { *; }
