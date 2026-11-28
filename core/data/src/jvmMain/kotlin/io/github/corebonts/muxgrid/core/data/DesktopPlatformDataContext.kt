package io.github.corebonts.muxgrid.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import com.google.crypto.tink.Aead
import com.google.crypto.tink.InsecureSecretKeyAccess
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.TinkJsonProtoKeysetFormat
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.sun.jna.platform.win32.Crypt32Util
import io.github.corebonts.muxgrid.core.htsp.HtspClient
import io.github.corebonts.muxgrid.core.model.ServerProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toOkioPath
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission

data class DesktopWindowPlacement(
    val x: Int? = null,
    val y: Int? = null,
    val width: Int = 1280,
    val height: Int = 720,
    val isMaximized: Boolean = false,
    val isFullscreen: Boolean = false,
)

data class DesktopDirectories(
    val configDir: File,
    val cacheDir: File,
) {
    companion object {
        fun resolveDefault(): DesktopDirectories {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val userHome = System.getProperty("user.home").orEmpty().ifBlank { "." }
            return if (os.contains("win")) {
                val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
                    ?.let { File(it) } ?: File(userHome, "AppData/Roaming")
                val localAppData = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
                    ?.let { File(it) } ?: File(userHome, "AppData/Local")
                DesktopDirectories(
                    configDir = File(appData, "MuxGrid"),
                    cacheDir = File(localAppData, "MuxGrid/cache"),
                )
            } else {
                val xdgConfig = System.getenv("XDG_CONFIG_HOME")?.takeIf { it.isNotBlank() }
                    ?.let { File(it) } ?: File(userHome, ".config")
                val xdgCache = System.getenv("XDG_CACHE_HOME")?.takeIf { it.isNotBlank() }
                    ?.let { File(it) } ?: File(userHome, ".cache")
                DesktopDirectories(
                    configDir = File(xdgConfig, "muxgrid"),
                    cacheDir = File(xdgCache, "muxgrid"),
                )
            }
        }
    }
}

class DesktopPlatformDataContext(
    val directories: DesktopDirectories = DesktopDirectories.resolveDefault(),
) : PlatformDataContext {

    val dataStore: DataStore<Preferences> by lazy {
        directories.configDir.mkdirs()
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                File(directories.configDir, "muxgrid_settings.preferences_pb").toOkioPath()
            },
        )
    }

    private val isWindows: Boolean =
        System.getProperty("os.name").orEmpty().lowercase().contains("win")

    private val keysetFile: File
        get() = File(directories.configDir, "muxgrid_keyset.json")

    val appLanguageTag: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_DESKTOP_LANGUAGE_TAG].orEmpty()
    }

    val windowPlacement: Flow<DesktopWindowPlacement> = dataStore.data.map { prefs ->
        DesktopWindowPlacement(
            x = prefs[KEY_WIN_X],
            y = prefs[KEY_WIN_Y],
            width = (prefs[KEY_WIN_WIDTH] ?: 1280).coerceAtLeast(640),
            height = (prefs[KEY_WIN_HEIGHT] ?: 720).coerceAtLeast(360),
            isMaximized = prefs[KEY_WIN_MAXIMIZED] ?: false,
            isFullscreen = prefs[KEY_WIN_FULLSCREEN] ?: false,
        )
    }

    suspend fun setAppLanguageTag(tag: String) {
        dataStore.edit { prefs ->
            if (tag.isBlank()) {
                prefs.remove(KEY_DESKTOP_LANGUAGE_TAG)
            } else {
                prefs[KEY_DESKTOP_LANGUAGE_TAG] = tag
            }
        }
    }

    suspend fun saveWindowPlacement(placement: DesktopWindowPlacement) {
        dataStore.edit { prefs ->
            if (placement.x != null) prefs[KEY_WIN_X] = placement.x else prefs.remove(KEY_WIN_X)
            if (placement.y != null) prefs[KEY_WIN_Y] = placement.y else prefs.remove(KEY_WIN_Y)
            prefs[KEY_WIN_WIDTH] = placement.width.coerceAtLeast(640)
            prefs[KEY_WIN_HEIGHT] = placement.height.coerceAtLeast(360)
            prefs[KEY_WIN_MAXIMIZED] = placement.isMaximized
            prefs[KEY_WIN_FULLSCREEN] = placement.isFullscreen
        }
    }

    override fun createPreferencesDataStore(): DataStore<Preferences> = dataStore

    override fun buildCredentialAead(): PlatformAead {
        if (isWindows) {
            return object : PlatformAead {
                override fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray =
                    Crypt32Util.cryptProtectData(plaintext)

                override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray =
                    Crypt32Util.cryptUnprotectData(ciphertext)
            }
        }

        AeadConfig.register()
        directories.configDir.mkdirs()
        val handle = if (keysetFile.isFile) {
            TinkJsonProtoKeysetFormat.parseKeyset(
                keysetFile.readText(Charsets.UTF_8),
                InsecureSecretKeyAccess.get(),
            )
        } else {
            val generated = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM)
            val serialized = TinkJsonProtoKeysetFormat.serializeKeyset(
                generated,
                InsecureSecretKeyAccess.get(),
            )
            keysetFile.writeText(serialized, Charsets.UTF_8)
            restrictFilePermissions(keysetFile)
            generated
        }
        val aead = handle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        return object : PlatformAead {
            override fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray =
                aead.encrypt(plaintext, associatedData)

            override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray =
                aead.decrypt(ciphertext, associatedData)
        }
    }

    override fun clearCorruptedCredentialKeyset() {
        runCatching { keysetFile.delete() }
    }

    override fun createPiconImageLoader(
        htspClient: HtspClient,
        profileProvider: () -> ServerProfile,
    ): ImageLoader {
        val okHttp = PiconFetcher.buildOkHttpClient(profileProvider)
        val piconCacheDir = File(directories.cacheDir, "picon_cache").apply { mkdirs() }
        return ImageLoader.Builder(PlatformContext.INSTANCE)
            .components {
                add(PiconFetcher.KeyerImpl(profileProvider))
                add(PiconFetcher.Factory(htspClient, okHttp, profileProvider))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizeBytes(48L * 1024L * 1024L)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(piconCacheDir.toOkioPath())
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .build()
    }

    private fun restrictFilePermissions(file: File) {
        runCatching {
            Files.setPosixFilePermissions(
                file.toPath(),
                setOf(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE,
                ),
            )
        }
    }

    private companion object {
        private val KEY_DESKTOP_LANGUAGE_TAG = stringPreferencesKey("desktop_language_tag")
        private val KEY_WIN_X = intPreferencesKey("desktop_win_x")
        private val KEY_WIN_Y = intPreferencesKey("desktop_win_y")
        private val KEY_WIN_WIDTH = intPreferencesKey("desktop_win_width")
        private val KEY_WIN_HEIGHT = intPreferencesKey("desktop_win_height")
        private val KEY_WIN_MAXIMIZED = booleanPreferencesKey("desktop_win_maximized")
        private val KEY_WIN_FULLSCREEN = booleanPreferencesKey("desktop_win_fullscreen")
    }
}
