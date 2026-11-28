package io.github.corebonts.muxgrid.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import coil3.ImageLoader
import io.github.corebonts.muxgrid.core.htsp.HtspClient
import io.github.corebonts.muxgrid.core.model.ServerProfile

/**
 * Platform-specific AEAD primitive backing [CredentialCipher].
 */
interface PlatformAead {
    fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray
    fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray
}

/**
 * Platform bridge providing DataStore persistence, encrypted credential storage, Coil picon
 * [ImageLoader], and legacy file cleanup for [TvheadendRepository].
 */
interface PlatformDataContext {
    fun createPreferencesDataStore(): DataStore<Preferences>
    fun buildCredentialAead(): PlatformAead
    fun clearCorruptedCredentialKeyset()
    fun createPiconImageLoader(
        htspClient: HtspClient,
        profileProvider: () -> ServerProfile,
    ): ImageLoader

    fun cleanupLegacyFiles() {}
}
