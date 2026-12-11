package com.aura.music

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.aura.music.data.AppDatabase
import com.aura.music.data.LocalRepository
import com.aura.music.online.OnlineRepository
import com.aura.music.player.EqualizerManager
import com.aura.music.player.PlayerController

class AuraApp : Application(), ImageLoaderFactory {
    lateinit var settings: AppSettings
    lateinit var db: AppDatabase
    lateinit var localRepo: LocalRepository
    lateinit var onlineRepo: OnlineRepository
    lateinit var player: PlayerController

    override fun onCreate() {
        super.onCreate()
        settings = AppSettings(this)
        db = AppDatabase.create(this)
        localRepo = LocalRepository(this)
        onlineRepo = OnlineRepository()
        EqualizerManager.init(this)
        player = PlayerController(this)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(AudioArtFetcher.Factory(this@AuraApp)) }
            .crossfade(true)
            .build()
}
