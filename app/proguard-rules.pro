# ---- Kotlin / serialization ------------------------------------------------
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class kurumi.unshackle.**$$serializer { *; }
-keepclassmembers class kurumi.unshackle.** {
    *** Companion;
}
-keepclasseswithmembers class kurumi.unshackle.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ---- Retrofit ---------------------------------------------------------------
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-if interface * { @retrofit2.http.* public *** *(...); }
-keep,allowoptimization,allowshrinking,allowobfuscation class <3>

# ---- Room ------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# ---- OkHttp ----------------------------------------------------------------
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
