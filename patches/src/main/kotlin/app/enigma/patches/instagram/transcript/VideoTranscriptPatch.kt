package app.enigma.patches.instagram.transcript

import app.enigma.patches.instagram.transcript.Constants.COMPATIBILITY_INSTAGRAM
import app.enigma.patches.instagram.transcript.Constants.FRAGMENT_ACTIVITY_CLASS
import app.enigma.patches.instagram.transcript.Constants.MEDIA_OPTION_CLASS
import app.enigma.patches.instagram.transcript.Constants.MENU_CLASS
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.registersUsed
import app.morphe.patcher.util.smali.ExternalLabel

private const val REEL_STATE_PARAMETER = 2
private const val REEL_MEDIA_PARAMETER = 3
private const val REEL_CONTROLLER_PARAMETER = 4

@Suppress("unused")
val videoTranscriptPatch = patch(
    name = "Video transcript",
    description = "Adds a Transcript option to the menu of reels and video posts. It copies the Instagram captions " +
            "when there are any, or transcribes the video on the device with Whisper.",
    default = true
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    dependsOn(whisperLibraryPatch)

    extendWith("extensions/instagram.mpe")

    execute {
        val mediaClass = CurrentMediaIdFingerprint.mediaClass
        val mediaIndexField = CurrentMediaIdFingerprint.mediaIndexField
        val mediaExtraClass = mediaIndexField.definingClass

        implementBridge(mediaClass)

        val stateClass = ClipsItemStateToStringFingerprint.originalClassDef
        val stateExtraField = stateClass.fields.single { it.type == mediaExtraClass }
        bridge(
            "carouselIndex",
            """
                if-eqz p0, :none
                check-cast p0, ${stateClass.type}
                iget-object p0, p0, $stateExtraField
                if-eqz p0, :none
                iget t0, p0, $mediaIndexField
                return t0
                :none
                const/4 t0, 0x0
                return t0
            """
        )

        ReelMenuBuilderFingerprint.method.apply {
            val controllerClass = ReelMenuBuilderFingerprint.originalClassDef
            if (parameterTypes[REEL_STATE_PARAMETER].toString() != stateClass.type ||
                parameterTypes[REEL_MEDIA_PARAMETER].toString() != mediaClass ||
                parameterTypes[REEL_CONTROLLER_PARAMETER].toString() != controllerClass.type
            ) throw PatchException("Unexpected reel menu parameters")

            val activityField = controllerClass.fields.single { it.type == FRAGMENT_ACTIVITY_CLASS }
            val matches = ReelMenuBuilderFingerprint.instructionMatches
            val menuRegister = matches[1].instruction.registersUsed.single()
            addInstructions(
                matches.last().index + 1,
                """
                    move-object/from16 t0, p$REEL_CONTROLLER_PARAMETER
                    iget-object t0, t0, $activityField
                    move-object/from16 t1, p$REEL_MEDIA_PARAMETER
                    move-object/from16 t2, p$REEL_STATE_PARAMETER
                    invoke-static { t0, v$menuRegister, t1, t2 }, $MENU_CLASS->addReelOption(Landroid/content/Context;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V
                """
            )
        }

        val addOption = AddFeedOptionFingerprint.originalMethod
        feedMenuListFingerprint(addOption.definingClass, addOption.parameterTypes[3].toString()).apply {
            val matches = instructionMatches
            val creatorRegister = matches[0].instruction.registersUsed.first()
            val modelRegister = matches[1].instruction.registersUsed.single()
            val listRegister = matches[4].instruction.registersUsed.single()
            method.addInstructions(
                matches[4].index + 1,
                "invoke-static { v$creatorRegister, v$modelRegister, v$listRegister }, " +
                        "$MENU_CLASS->addFeedOption(Ljava/lang/Object;Ljava/lang/Object;Ljava/util/ArrayList;)V"
            )
        }

        val getFeedMedia = feedMediaFingerprint(mediaClass).originalMethod
        val clickClass = FeedOptionClickFingerprint.originalClassDef
        val feedActivityField = clickClass.fields.first { it.type == FRAGMENT_ACTIVITY_CLASS }
        val feedExtraField = clickClass.fields.first { it.type == mediaExtraClass }
        FeedOptionClickFingerprint.method.apply {
            addInstructions(
                0,
                """
                    move-object/from16 t0, p0
                    iget-object t1, t0, $feedActivityField
                    invoke-static { t0 }, $getFeedMedia
                    move-result-object t2
                    iget-object t3, t0, $feedExtraField
                    iget t3, t3, $mediaIndexField
                    move-object/from16 t0, p1
                    invoke-static { t0, t1, t2, t3 }, $MENU_CLASS->onFeedOption(Ljava/lang/Object;Landroid/content/Context;Ljava/lang/Object;I)Z
                    move-result t0
                    if-eqz t0, :original
                    return-void
                """,
                ExternalLabel("original", getInstruction(0))
            )
        }
    }
}

private fun implementBridge(mediaClass: String) {
    bridge(
        "modelValue",
        """
            check-cast p0, $mediaClass
            invoke-virtual { p0, p1 }, ${modelValueFingerprint(mediaClass).originalMethod}
            move-result-object t0
            return-object t0
        """
    )

    val videoUrl = VideoVersionMapperFingerprint.instructionMatches.last().methodReference
    bridge(
        "videoUrl",
        """
            check-cast p0, ${videoUrl.definingClass}
            invoke-interface { p0 }, $videoUrl
            move-result-object t0
            return-object t0
        """
    )

    bridge(
        "createFeedOption",
        """
            new-instance t0, $MEDIA_OPTION_CLASS
            invoke-direct { t0, p0, p1, p2 }, $MEDIA_OPTION_CLASS-><init>(Ljava/lang/String;II)V
            return-object t0
        """
    )

    val addFeedOption = AddFeedOptionFingerprint.originalMethod
    bridge(
        "feedOptionStyleClass",
        """
            const-class t0, ${addFeedOption.parameterTypes[0]}
            return-object t0
        """
    )
    bridgeString("feedOptionMethodName", addFeedOption.name)
    bridgeString(
        "reelOptionMethodName",
        ReelReplaceAudioFingerprint.instructionMatches.last().methodReference.name
    )
}

private fun bridge(methodName: String, smali: String) =
    bridgeFingerprint(methodName).method.addInstructions(0, smali)

private fun bridgeString(methodName: String, value: String) = bridge(
    methodName,
    """
        const-string t0, "$value"
        return-object t0
    """
)
