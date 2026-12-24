# Keep Room entities/DAOs and Compose runtime metadata minimal
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn java.lang.invoke.StringConcatFactory
