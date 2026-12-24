dependencies {
    implementation("androidx.legacy:legacy-support-v4:1.0.0")
    implementation("com.google.android.material:material:1.4.0")
    implementation("androidx.recyclerview:recyclerview:1.2.1")
}
// use an integer for version numbers
version = -1


cloudstream {
    // All of these properties are optional, you can safely remove them

    description = "TurkAnime provider for CloudStream 3 - Turkish anime streaming"
    authors = listOf("HachiTheStampede")

    /**
    * Status int as the following:
    * 0: Down
    * 1: Ok
    * 2: Slow
    * 3: Beta only
    * */
    status = 1

    tvTypes = listOf("Anime", "AnimeMovie")

    requiresResources = true
    language = "tr"

    // TurkAnime logo
    iconUrl = "https://turkanime.to/favicon.ico"
}

android {
    buildFeatures {
        viewBinding = true
    }
}