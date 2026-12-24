// use an integer for version numbers
version = 1

cloudstream {
    language = "tr"
    authors = listOf("YourName")
    description = "TurkAnime.to - Turkish anime streaming site"
    status = 1 // 0: Down, 1: Ok, 2: Slow, 3: Beta only
    tvTypes = listOf(
        "AnimeMovie",
        "Anime",
        "OVA"
    )
    iconUrl = "https://www.google.com/s2/favicons?domain=turkanime.to&sz=%size%"
}

android {
    buildFeatures {
        viewBinding = true
    }
}
