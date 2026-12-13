-keepattributes SourceFile,LineNumberTable

-keep class com.github.damontecres.wholphin.mpv.MPVLib { *; }

-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
  <fields>;
  <methods>;
}
-dontwarn com.google.protobuf.**

# TODO investigate using smaller scope
-keep class com.google.common.cache.** { *; }

-keepclassmembers class com.github.damontecres.stashapp.api.type.** {
  <fields>;
}

-keep class * extends androidx.lifecycle.ViewModel {
  public <init>();
}

-keep class com.github.damontecres.stashapp.util.HomeLayoutCodec { *; }
-keep class com.github.damontecres.stashapp.util.HomeLayoutCodec$** { *; }
