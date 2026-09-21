package com.ktun.ailabapp

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AiLabApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    /**
     * Profil fotoğrafı URL'leri değişmezdir (yüklemede UUID'li dosya adı, hazır
     * avatarlar sabit), bu yüzden sunucu Cache-Control göndermese bile diske
     * kaydedilir ve sayfalar arası geçişte ağa tekrar gidilmez.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val taskChannel = NotificationChannel(
                "ailab_task",
                "Gorev Bildirimleri",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Yeni gorev atamalari, yaklasan ve gecen due date bildirimleri"
            }

            val announcementChannel = NotificationChannel(
                "ailab_announcement",
                "Duyuru Bildirimleri",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Yeni duyurular ve okunmamis duyuru hatirlaticilari"
            }

            val labChannel = NotificationChannel(
                "ailab_lab",
                "Lab Bildirimleri",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Otomatik cikis uyarilari ve lab ile ilgili bildirimler"
            }

            val defaultChannel = NotificationChannel(
                "ailab_default",
                "Genel Bildirimler",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Diger bildirimler"
            }

            manager.createNotificationChannels(
                listOf(taskChannel, announcementChannel, labChannel, defaultChannel)
            )
        }
    }
}
