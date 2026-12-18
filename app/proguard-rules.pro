# Add project specific ProGuard rules here.
-keepattributes *Annotation*

-keep class com.valry.app.data.local.** { *; }
-keep class com.valry.app.data.remote.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

-keepattributes Signature, InnerClasses, EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.valry.app.**$$serializer { *; }
-keepclassmembers class com.valry.app.** {
    *** Companion;
}
-dontwarn com.google.firebase.ai.**
-dontwarn com.google.firebase.appcheck.**
