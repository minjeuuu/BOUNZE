package com.example.bounze.core.integration

import com.example.orng.online.BounzeMultiSourceMediaBridge

import com.example.orng.online.BounzeMultiSourceAudioResolver

import com.example.orng.online.BounzeNativeGoogleAccountPicker

import com.example.orng.online.BounzeArtistClickLock

import com.example.bounze.ui.stages.RechordStageLayout
import com.example.bounze.ui.stages.VinylPressingFinish

import android.content.Context
import java.util.concurrent.atomic.AtomicBoolean

object BounzeMasterIntegration {

    private val initialized = AtomicBoolean(false)

    @Volatile
    private var appContext: Context? = null

    fun initialize(context: Context) {
        if (initialized.compareAndSet(false, true)) {
            appContext = context.applicationContext
        }
    }

    fun isInitialized(): Boolean = initialized.get()

    fun providerCount(): Int = BounzeProviderCatalog.allProviders.size

    fun licenseCount(): Int = BounzeOpenSourceLicenses.entries.size

    fun appContextOrNull(): Context? = appContext

    fun availableRechordStages(): List<RechordStageLayout> = RechordStageLayout.values().toList()

    fun availableVinylPressings(): List<VinylPressingFinish> = VinylPressingFinish.values().toList()

    fun isExactArtistNameMatch(a: String, b: String): Boolean = BounzeArtistClickLock.isExactArtistNameMatch(a, b)

    fun youtubeReadOnlyScope(): String = BounzeNativeGoogleAccountPicker.YOUTUBE_READONLY_SCOPE

    fun multiSourceAudioReady(): Boolean = BounzeMultiSourceAudioResolver.containsCjkOrAsianScript("R1SE 曜")

    fun shouldPreferMultiSourceFirst(videoId: String, title: String, artist: String): Boolean = BounzeMultiSourceMediaBridge.shouldPreferMultiSourceFirst(videoId, title, artist)
}
