# Stack trace deobfuscation
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*
-keepattributes Signature, InnerClasses, EnclosingMethod

# MapLibre Native SDK
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**

# Firebase RTDB DataSnapshot POJO/DTO reflection
-keep class com.adynu.GPSLiveTrackerRN.data.firebase.MemberDto { *; }
-keepclassmembers class com.adynu.GPSLiveTrackerRN.data.firebase.MemberDto { *; }

# Kotlinx Serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Ktor warnings
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
