package app.enigma.patches.instagram.transcript

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi.ARM64_V8A

internal object Constants {
    val COMPATIBILITY_INSTAGRAM = Compatibility(
        name = "Instagram",
        packageName = "com.instagram.android",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0xFC483C,
        targets = listOf(
            AppTarget(
                version = "458.0.0.58.163",
                minSdk = 28,
                versionCodes = mapOf(ARM64_V8A to 386421780)
            )
        )
    )

    const val EXTENSION_PACKAGE = "Lapp/enigma/extension/instagram/transcript"
    const val MENU_CLASS = "$EXTENSION_PACKAGE/TranscriptMenu;"
    const val BRIDGE_CLASS = "$EXTENSION_PACKAGE/InstagramBridge;"
    const val MEDIA_OPTION_CLASS = "Lcom/instagram/feed/media/mediaoption/MediaOption\$Option;"
    const val FRAGMENT_ACTIVITY_CLASS = "Landroidx/fragment/app/FragmentActivity;"
}
