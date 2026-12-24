package com.lagradost.TurkAnimeProvider

import android.content.Context
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class MainPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(TurkAnimeProvider())
    }
}
