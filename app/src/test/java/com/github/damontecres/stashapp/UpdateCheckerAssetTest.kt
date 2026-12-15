package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.ReleaseAsset
import com.github.damontecres.stashapp.util.UpdateChecker
import com.github.damontecres.stashapp.util.Version
import org.junit.Assert
import org.junit.Test

class UpdateCheckerAssetTest {
    private val sampleAssets =
        listOf(
            ReleaseAsset("StashAppAndroidTV-sideBySide-armeabi-v7a.apk", "https://example.com/sbs-v7a.apk"),
            ReleaseAsset("StashAppAndroidTV-sideBySide-arm64-v8a.apk", "https://example.com/sbs-v8a.apk"),
            ReleaseAsset("StashAppAndroidTV-sideBySide.apk", "https://example.com/sbs-univ.apk"),
            ReleaseAsset("StashAppAndroidTV-release-armeabi-v7a.apk", "https://example.com/rel-v7a.apk"),
            ReleaseAsset("StashAppAndroidTV-release-arm64-v8a.apk", "https://example.com/rel-v8a.apk"),
            ReleaseAsset("StashAppAndroidTV-release.apk", "https://example.com/rel-univ.apk"),
        )

    @Test
    fun `sideBySide prefers matching armeabi-v7a apk`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = sampleAssets,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
            )
        Assert.assertEquals("https://example.com/sbs-v7a.apk", url)
    }

    @Test
    fun `sideBySide prefers arm64-v8a when first abi is arm64`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = sampleAssets,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
            )
        Assert.assertEquals("https://example.com/sbs-v8a.apk", url)
    }

    @Test
    fun `sideBySide falls back to universal sideBySide when ABI apk missing`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = listOf(ReleaseAsset("StashAppAndroidTV-sideBySide.apk", "https://example.com/sbs-univ.apk")),
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
            )
        Assert.assertEquals("https://example.com/sbs-univ.apk", url)
    }

    @Test
    fun `release package never selects sideBySide apk`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = sampleAssets,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
                isSideBySidePackage = false,
                preferRelease = true,
            )
        Assert.assertEquals("https://example.com/rel-v8a.apk", url)
    }

    @Test
    fun `returns null when no apk assets exist`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = listOf(ReleaseAsset("mapping.txt", "https://example.com/mapping.txt")),
                supportedAbis = listOf("arm64-v8a"),
                isSideBySidePackage = true,
                preferRelease = true,
            )
        Assert.assertNull(url)
    }

    @Test
    fun `sideBySide selects renamed Stashoid apk assets`() {
        val stashoidAssets =
            listOf(
                ReleaseAsset("Stashoid-sideBySide-armeabi-v7a.apk", "https://example.com/stashoid-v7a.apk"),
                ReleaseAsset("Stashoid-sideBySide.apk", "https://example.com/stashoid-univ.apk"),
            )
        val abiUrl =
            UpdateChecker.selectReleaseAssetUrl(
                assets = stashoidAssets,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
            )
        Assert.assertEquals("https://example.com/stashoid-v7a.apk", abiUrl)

        val fallbackUrl =
            UpdateChecker.selectReleaseAssetUrl(
                assets = listOf(ReleaseAsset("Stashoid-sideBySide.apk", "https://example.com/stashoid-univ.apk")),
                supportedAbis = listOf("arm64-v8a"),
                isSideBySidePackage = true,
                preferRelease = true,
            )
        Assert.assertEquals("https://example.com/stashoid-univ.apk", fallbackUrl)
    }

    private val mixedFlavorAssets =
        listOf(
            ReleaseAsset("Stashoid-sideBySide-armeabi-v7a.apk", "https://example.com/stashoid-v7a.apk"),
            ReleaseAsset("Stashoid-sideBySide-arm64-v8a.apk", "https://example.com/stashoid-v8a.apk"),
            ReleaseAsset("Stashoid-sideBySide.apk", "https://example.com/stashoid-univ.apk"),
            ReleaseAsset("GigVault-sideBySide-armeabi-v7a.apk", "https://example.com/gigvault-v7a.apk"),
            ReleaseAsset("GigVault-sideBySide-arm64-v8a.apk", "https://example.com/gigvault-v8a.apk"),
            ReleaseAsset("GigVault-sideBySide.apk", "https://example.com/gigvault-univ.apk"),
        )

    @Test
    fun `mixed release gives each flavor only its own apk`() {
        val gigVaultUrl =
            UpdateChecker.selectReleaseAssetUrl(
                assets = mixedFlavorAssets,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
                appName = "GigVault",
            )
        Assert.assertEquals("https://example.com/gigvault-v7a.apk", gigVaultUrl)

        val stashoidUrl =
            UpdateChecker.selectReleaseAssetUrl(
                assets = mixedFlavorAssets,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
                appName = "Stashoid",
            )
        Assert.assertEquals("https://example.com/stashoid-v7a.apk", stashoidUrl)
    }

    @Test
    fun `mixed release picks universal apk for the right flavor when abi apk missing`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = mixedFlavorAssets,
                supportedAbis = listOf("x86_64", "x86"),
                isSideBySidePackage = true,
                preferRelease = true,
                appName = "GigVault",
            )
        Assert.assertEquals("https://example.com/gigvault-univ.apk", url)
    }

    @Test
    fun `debug app label suffix is ignored when matching the flavor`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = mixedFlavorAssets,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
                appName = "GigVault (Debug)",
            )
        Assert.assertEquals("https://example.com/gigvault-v7a.apk", url)
    }

    @Test
    fun `release with only the other flavor never matches`() {
        val otherFlavorOnly =
            mixedFlavorAssets.filter { it.name.startsWith("GigVault-") }
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = otherFlavorOnly,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
                appName = "Stashoid",
            )
        Assert.assertNull(url)
    }

    @Test
    fun `legacy non-flavored release still matches a flavored app`() {
        val url =
            UpdateChecker.selectReleaseAssetUrl(
                assets = sampleAssets,
                supportedAbis = listOf("armeabi-v7a"),
                isSideBySidePackage = true,
                preferRelease = true,
                appName = "GigVault",
            )
        Assert.assertEquals("https://example.com/sbs-v7a.apk", url)
    }

    @Test
    fun `flavor filter keeps own assets and leaves legacy assets alone`() {
        val filtered = UpdateChecker.filterAssetsByFlavor(mixedFlavorAssets, "Stashoid")
        Assert.assertEquals(3, filtered.size)
        Assert.assertTrue(filtered.all { it.name.startsWith("Stashoid-") })

        val legacy = UpdateChecker.filterAssetsByFlavor(sampleAssets, "Stashoid")
        Assert.assertEquals(sampleAssets, legacy)
    }

    @Test
    fun `update file name is per flavor and keeps media store cleanup prefix`() {
        Assert.assertEquals("GigVault-update.apk", UpdateChecker.updateFileName("GigVault (Debug)"))
        Assert.assertEquals("Stashoid-update.apk", UpdateChecker.updateFileName("Stashoid"))
        Assert.assertEquals("StashAppAndroidTV-update.apk", UpdateChecker.updateFileName(null))
    }

    @Test
    fun `release title version string parses`() {
        val version = Version.tryFromString("v1.0.3-12-gabcdef12")
        Assert.assertNotNull(version)
        Assert.assertEquals(1, version!!.major)
        Assert.assertEquals(0, version.minor)
        Assert.assertEquals(3, version.patch)
        Assert.assertEquals(12, version.numCommits)
        Assert.assertTrue(version.isGreaterThan(Version.tryFromString("v1.0.2-35-gd170b2b3")!!))
    }
}
