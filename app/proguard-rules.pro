# ProGuard / R8 Full-Mode Rules for Echo Music

# Preserve line numbers and source names for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# =============================================================================
# WebView JavaScript Interfaces (named & anonymous bridges)
# =============================================================================
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class echo.music.iad1tya.utils.cipher.** { *; }
-keep class echo.music.iad1tya.utils.sabr.** { *; }
-keep class echo.music.iad1tya.utils.potoken.** { *; }

# Keep coroutine continuation callbacks invoked from WebView bridges
-keepclassmembers class * {
    void resume(...);
    void resumeWithException(...);
}

# =============================================================================
# Hilt / Dagger (R8 Full Mode safety)
# =============================================================================
-keep,allowobfuscation,allowshrinking @dagger.hilt.EntryPoint class *
-keep,allowobfuscation,allowshrinking @dagger.hilt.android.AndroidEntryPoint class *
-keep,allowobfuscation,allowshrinking @dagger.hilt.internal.GeneratedEntryPoint class *
-keep @dagger.hilt.android.HiltAndroidApp class * { <init>(); }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-keepclassmembers,allowshrinking,allowoptimization class * {
    @javax.inject.Inject <init>(...);
    @javax.inject.Inject <fields>;
}
-keepattributes *Annotation*,EnclosingMethod,InnerClasses,Signature

# =============================================================================
# Media3 / ExoPlayer (R8 Full Mode safety)
# =============================================================================
-keepclassmembers class androidx.media3.exoplayer.** {
    <init>(...);
}
-keep class * implements androidx.media3.exoplayer.audio.AudioProcessor { <init>(...); }
-keep class * extends androidx.media3.common.BasePlayer { *; }
-keep class androidx.media3.extractor.** { <init>(...); }
-keep class androidx.media3.decoder.** { <init>(...); }
-keep class androidx.media3.session.MediaLibraryService$* { *; }
-dontwarn androidx.media3.**

# =============================================================================
# Kotlinx Serialization
# =============================================================================
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclasseswithmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclasseswithmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class **$$serializer {
    *;
}

# =============================================================================
# Gson / OkHttp / Ktor / Optional TLS warnings
# =============================================================================
-keepattributes Signature
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn javax.servlet.ServletContainerInitializer
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE
-dontwarn org.slf4j.impl.StaticLoggerBinder
-dontwarn com.google.re2j.**
-dontwarn java.beans.**

# Ktor Serialization & runtime plugins
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# =============================================================================
# Queue & Java Serialization Persistence
# =============================================================================
-keep class echo.music.iad1tya.models.PersistQueue { *; }
-keep class echo.music.iad1tya.models.PersistPlayerState { *; }
-keep class echo.music.iad1tya.models.QueueData { *; }
-keep class echo.music.iad1tya.models.QueueType { *; }
-keep class echo.music.iad1tya.models.MediaMetadata { *; }
-keep class echo.music.iad1tya.models.MediaMetadata$* { *; }
-keep class echo.music.iad1tya.models.QueueItemSource { *; }
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# =============================================================================
# NewPipeExtractor & Rhino JS engine
# =============================================================================
-keep class org.schabi.newpipe.extractor.services.youtube.protos.** { *; }
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.javascript.engine.** { *; }
-dontwarn org.mozilla.javascript.JavaToJSONConverters
-dontwarn org.mozilla.javascript.tools.**
-keep class javax.script.** { *; }
-dontwarn javax.script.**
-keep class jdk.dynalink.** { *; }
-dontwarn jdk.dynalink.**

# =============================================================================
# Kuromoji, UCrop, Shazam, Listen Together
# =============================================================================
-keep class com.atilika.kuromoji.** { *; }
-dontwarn com.yalantis.ucrop**
-keep class com.yalantis.ucrop** { *; }
-keep interface com.yalantis.ucrop** { *; }
-keep class com.music.shazamkit.models.** { *; }
-keep class echo.music.iad1tya.listentogether.** { *; }

# =============================================================================
# Google Cast & Reflective GMS Location Fallback
# =============================================================================
-keep class echo.music.iad1tya.cast.** { *; }
-keep class com.google.android.gms.cast.** { *; }
-keep class androidx.mediarouter.** { *; }
-keep class com.google.android.gms.location.LocationServices {
    public static ** getFusedLocationProviderClient(android.content.Context);
}
-keep class com.google.android.gms.location.FusedLocationProviderClient {
    public ** getLastLocation();
}
-keep class com.google.android.gms.tasks.Task {
    public boolean isComplete();
    public boolean isSuccessful();
    public java.lang.Object getResult();
}

## Nothing Phone Glyph Bar SDK (accessed via reflection; keep safely even if AAR absent)
-dontwarn com.nothing.ketchum.**
-dontwarn com.nothing.thirdparty.**
-keep class com.nothing.ketchum.** { *; }
-keep class com.nothing.thirdparty.** { *; }

# =============================================================================
# Kotlin Metadata / Reflection
# =============================================================================
-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }
-dontwarn kotlin.reflect.**

# =============================================================================
# JNI Native Bridges (Rust echo_dsp & echo_metadata)
# Note: ONNX Runtime & echo_usbaudio rules are bundled via consumer-rules.pro.
# =============================================================================
-keep class echo.music.dsp.core.NativeDspBridge { *; }
-keepclassmembers class echo.music.dsp.core.NativeDspBridge {
    native <methods>;
}
-keep class com.music.echo.metadata.models.** { *; }
-keep class com.music.echo.metadata.cleaner.NativeMetadataCleaner { *; }
-keepclassmembers class com.music.echo.metadata.cleaner.NativeMetadataCleaner {
    native <methods>;
}

# =============================================================================
# Strip verbose/debug Android Log calls in release builds
# =============================================================================
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
