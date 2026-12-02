package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.ReleaseAsset
import com.github.damontecres.stashapp.util.UpdateChecker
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
}
