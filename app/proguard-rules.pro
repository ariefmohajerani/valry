# Add project specific ProGuard rules here.
-keepattributes *Annotation*

-keep class com.valry.app.data.local.** { *; }

-keepattributes Signature, InnerClasses, EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.valry.app.**$$serializer { *; }
-keepclassmembers class com.valry.app.** {
    *** Companion;
}
