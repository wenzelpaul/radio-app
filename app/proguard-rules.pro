# Keep kotlinx.serialization generated serializers for the app's model classes.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class de.wellenreiter.radio.** {
    *** Companion;
}
-keepclasseswithmembers class de.wellenreiter.radio.** {
    kotlinx.serialization.KSerializer serializer(...);
}
