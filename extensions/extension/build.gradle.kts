extension {
    name = "extensions/extension.mpe"
}

android {
    namespace = "app.template.extension"
}

// The Java extension uses the host APK's Kotlin runtime through compileOnly AndroidX.
// Keep Kotlin available to compilation, but do not merge a second stdlib into the extension DEX.
configurations.configureEach {
    if (name.endsWith("RuntimeClasspath")) {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk7")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
    }
}

dependencies {
    // Present in the Letterboxd APK at runtime; not bundled.
    compileOnly("androidx.fragment:fragment:1.8.5")
    compileOnly("androidx.annotation:annotation:1.9.1")
    // For MaterialButton, to match trailer_button's own style (StreamingButton).
    compileOnly("com.google.android.material:material:1.12.0")
    // For the Watchlist nav item — navigate the tabs controller like a real tab (WatchlistNav).
    compileOnly("androidx.navigation:navigation-runtime:2.8.5")
    // The review filter is a destination in the native FilterActivity graph.
    compileOnly("androidx.navigation:navigation-fragment:2.8.5")
    // For intercepting the back gesture on the Watchlist screen (WatchlistNav).
    compileOnly("androidx.activity:activity:1.9.3")
    // For hiding the Watchlist screen's toolbar back arrow (WatchlistNav).
    compileOnly("androidx.appcompat:appcompat:1.7.0")
}
