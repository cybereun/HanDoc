# Keep WebView JS bridge interface methods for rHWP engine communication
-keepclassmembers class com.handoc.app.ui.RhwpJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*
