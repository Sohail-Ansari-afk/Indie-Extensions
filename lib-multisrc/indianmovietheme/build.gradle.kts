plugins { id("lib-multisrc") }

baseVersionCode = 1

android {
    namespace = "eu.kanade.tachiyomi.multisrc.indianmovietheme"
}

dependencies {
    compileOnly("androidx.preference:preference:1.2.1")
}
