package io.github.corebonts.muxgrid.core.data

import io.github.corebonts.muxgrid.core.model.FormFactor
import io.github.corebonts.muxgrid.core.model.ServerProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Path

class DesktopPlatformDataContextTest {

    @Test
    fun `persists encrypted server profile and desktop preferences`(@TempDir tempDir: Path) = runBlocking {
        val dirs = DesktopDirectories(
            configDir = File(tempDir.toFile(), "config"),
            cacheDir = File(tempDir.toFile(), "cache"),
        )
        val ctx = DesktopPlatformDataContext(dirs)
        val repo = SettingsRepository(ctx, FormFactor.DESKTOP)

        val profile = ServerProfile(
            name = "Home TVH",
            host = "192.168.1.50",
            htspPort = 9982,
            httpPort = 9981,
            username = "mux",
            password = "super-secret-password",
        )
        repo.saveServerProfile(profile)
        ctx.setAppLanguageTag("hu")

        val loadedProfile = repo.serverProfile.first()
        assertEquals("Home TVH", loadedProfile.name)
        assertEquals("192.168.1.50", loadedProfile.host)
        assertEquals("mux", loadedProfile.username)
        assertEquals("super-secret-password", loadedProfile.password)
        assertEquals("hu", ctx.appLanguageTag.first())

        // Verify persisted AEAD keyset reloads across DesktopPlatformDataContext instances
        val ad = "test-ad".toByteArray(StandardCharsets.UTF_8)
        val encrypted = ctx.buildCredentialAead().encrypt("roundtrip".toByteArray(StandardCharsets.UTF_8), ad)
        val reloadedCtx = DesktopPlatformDataContext(dirs)
        val decrypted = String(reloadedCtx.buildCredentialAead().decrypt(encrypted, ad), StandardCharsets.UTF_8)
        assertEquals("roundtrip", decrypted)
    }
}
