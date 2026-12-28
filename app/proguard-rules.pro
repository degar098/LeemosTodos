# R8 rules for LeemosTodos (release builds).
#
# Most libraries bring their own rules: libarchive keeps its JNI classes, and AndroidX, Room,
# Glance, kotlinx and the WebView JavaScript interfaces Readium uses are covered by theirs or by
# proguard-android-optimize.txt. Add a rule here only for code reached by reflection or JNI.

# Readable stack traces in Play Console crash reports (upload the mapping file with each release).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# WorkManager (used by Glance to run the home screen widget) creates its input mergers by
# reflection through their no-argument constructor, which R8 otherwise removes:
# "InstantiationException: OverwritingInputMerger has no zero argument constructor".
-keep class * extends androidx.work.InputMerger { public <init>(); }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
