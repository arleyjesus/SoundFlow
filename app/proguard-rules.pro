# The JVM resolves this entry point by class and method name.
-keep class sf.SignalCore { native <methods>; }
-keep class sf.Lab { native <methods>; }
-keep class * extends androidx.room.RoomDatabase
-keep class **_Impl extends androidx.room.RoomDatabase { *; }
