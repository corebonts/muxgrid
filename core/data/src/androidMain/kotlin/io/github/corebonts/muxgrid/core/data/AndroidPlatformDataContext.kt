package io.github.corebonts.muxgrid.core.data

import android.content.Context
import android.graphics.Bitmap
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import io.github.corebonts.muxgrid.core.htsp.HtspClient
import io.github.corebonts.muxgrid.core.model.FormFactor
import io.github.corebonts.muxgrid.core.model.ServerProfile
import kotlinx.coroutines.CoroutineScope
import okio.Path.Companion.toOkioPath
import java.io.File
import java.security.KeyStore

private val Context.muxGridDataStore: DataStore<Preferences> by preferencesDataStore(name = "muxgrid_settings")

class AndroidPlatformDataContext(
    context: Context,
) : PlatformDataContext {

    private val appContext = context.applicationContext

    override fun createPreferencesDataStore(): DataStore<Preferences> =
        appContext.muxGridDataStore

    override fun buildCredentialAead(): PlatformAead {
        AeadConfig.register()
        val aead = AndroidKeysetManager.Builder()
            .withSharedPref(appContext, KEYSET_NAME, KEYSET_PREF_FILE)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        return object : PlatformAead {
            override fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray =
                aead.encrypt(plaintext, associatedData)

            override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray =
                aead.decrypt(ciphertext, associatedData)
        }
    }

    override fun clearCorruptedCredentialKeyset() {
        runCatching {
            appContext.getSharedPreferences(KEYSET_PREF_FILE, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
        runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore")
            keyStore.load(null)
            if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_ALIAS)
            }
        }
    }

    override fun createPiconImageLoader(
        htspClient: HtspClient,
        profileProvider: () -> ServerProfile,
    ): ImageLoader {
        val okHttp = PiconFetcher.buildOkHttpClient(profileProvider)
        return ImageLoader.Builder(appContext)
            .allowHardware(false)
            .bitmapConfig(Bitmap.Config.ARGB_8888)
            .components {
                add(PiconFetcher.KeyerImpl(profileProvider))
                add(PiconFetcher.Factory(htspClient, okHttp, profileProvider))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(appContext, 0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(appContext.cacheDir, "picon_cache").toOkioPath())
                    .maxSizeBytes(32L * 1024L * 1024L)
                    .build()
            }
            .build()
    }

    override fun cleanupLegacyFiles() {
        val filesDir = appContext.filesDir
        runCatching { File(filesDir, "epg_cache.dat").delete() }
        runCatching { File(filesDir, "epg_cache.dat.tmp").delete() }
    }

    private companion object {
        private const val KEYSET_NAME = "muxgrid_master_keyset"
        private const val KEYSET_PREF_FILE = "muxgrid_tink_prefs"
        private const val KEYSTORE_ALIAS = "muxgrid_master_key"
        private const val MASTER_KEY_URI = "android-keystore://$KEYSTORE_ALIAS"
    }
}

fun TvheadendRepository(
    context: Context,
    formFactor: FormFactor,
    scope: CoroutineScope,
): TvheadendRepository = TvheadendRepository(
    platformContext = AndroidPlatformDataContext(context.applicationContext),
    formFactor = formFactor,
    scope = scope,
)
