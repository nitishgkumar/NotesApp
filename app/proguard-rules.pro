# Library consumer rules (Retrofit, OkHttp, kotlinx.serialization, Room, Hilt) are bundled
# with those libraries. Only app-specific rules belong here.

# Keep line numbers for readable crash reports; hide the original file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Strip verbose/debug logging from release builds.
-assumenosideeffects class timber.log.Timber {
    public static *** v(...);
    public static *** d(...);
}
