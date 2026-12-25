/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.enigma.patches.instagram.transcript

import app.enigma.patches.instagram.transcript.Constants.MEDIA_OPTION_CLASS
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.InstructionLocation.MatchFirst
import app.morphe.patcher.checkCast
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.newInstance
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

private const val EDIT_MEDIA_INFO_FRAGMENT = "Linstagram/features/creation/fragment/EditMediaInfoFragment;"

internal object CurrentMediaIdFingerprint : Fingerprint(
    definingClass = EDIT_MEDIA_INFO_FRAGMENT,
    returnType = "Ljava/lang/String;",
    parameters = listOf(EDIT_MEDIA_INFO_FRAGMENT),
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT, location = MatchFirst()),
        opcode(Opcode.IF_EQZ, location = MatchAfterImmediately()),
        fieldAccess(type = "I", opcode = Opcode.IGET, location = MatchAfterImmediately()),
        opcode(Opcode.IF_LTZ, location = MatchAfterImmediately()),
        fieldAccess(
            definingClass = "this",
            type = "Ljava/util/List;",
            opcode = Opcode.IGET_OBJECT,
            location = MatchAfterImmediately()
        ),
        methodCall(smali = "Ljava/util/List;->size()I", location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT, location = MatchAfterImmediately()),
        opcode(Opcode.IF_GE, location = MatchAfterImmediately()),
        methodCall(smali = "Ljava/util/List;->get(I)Ljava/lang/Object;", location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        opcode(Opcode.CHECK_CAST, location = MatchAfterImmediately())
    )
) {
    val mediaIndexField get() = instructionMatches[2].fieldReference
    val mediaClass get() = instructionMatches.last().getInstruction<ReferenceInstruction>().reference.toString()
}

internal fun modelValueFingerprint(modelClass: String) = Fingerprint(
    definingClass = modelClass,
    parameters = listOf("I"),
    returnType = "Ljava/lang/Object;",
    isStatic = false,
    filters = listOf(
        opcode(Opcode.SHR_INT_LIT8),
        opcode(Opcode.AND_INT_LIT8, location = MatchAfterImmediately()),
        opcode(Opcode.PACKED_SWITCH, location = MatchAfterImmediately())
    )
)

internal object VideoVersionMapperFingerprint : Fingerprint(
    returnType = "Ljava/util/Map;",
    parameters = listOf("/VideoVersionIntf;"),
    strings = listOf("fallback", "url_expiration_timestamp_us"),
    filters = listOf(
        string("url"),
        methodCall(opcode = Opcode.INVOKE_INTERFACE, parameters = listOf(), location = MatchAfterImmediately())
    )
)

internal object ClipsItemStateToStringFingerprint : Fingerprint(
    name = "toString",
    strings = listOf("ClipsItemState(lastUserPausedPositionMs=")
)

internal object ReelMenuBuilderFingerprint : Fingerprint(
    isStatic = true,
    strings = listOf("reels"),
    filters = listOf(
        string("ClipsOrganicMediaItemViewMoreOptionsController"),
        newInstance("L", location = MatchAfterImmediately()),
        methodCall(name = "<init>", opcode = Opcode.INVOKE_DIRECT, location = MatchAfterWithin(2))
    )
)

internal object ReelReplaceAudioFingerprint : Fingerprint(
    filters = listOf(
        string("FeedReplaceAudioDialogHelper"),
        opcode(Opcode.INVOKE_DIRECT_RANGE),
        methodCall(
            parameters = listOf("Landroid/content/Context;", "Landroid/view/View\$OnClickListener;", "Ljava/lang/String;", "I"),
            returnType = "V",
            location = MatchAfterImmediately()
        )
    )
)

internal object FeedOptionClickFingerprint : Fingerprint(
    parameters = listOf(MEDIA_OPTION_CLASS),
    strings = listOf("MediaOptionsOverflowHelper"),
    returnType = "V"
)

internal fun feedMediaFingerprint(mediaClass: String) = Fingerprint(
    classFingerprint = FeedOptionClickFingerprint,
    parameters = listOf("L"),
    returnType = mediaClass,
    filters = listOf(
        fieldAccess(definingClass = "this", opcode = Opcode.IGET_OBJECT),
        methodCall(
            name = "getValue",
            parameters = emptyList(),
            returnType = "Ljava/lang/Object;",
            opcode = Opcode.INVOKE_INTERFACE,
            location = MatchAfterImmediately()
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        checkCast(mediaClass, location = MatchAfterImmediately()),
        opcode(Opcode.RETURN_OBJECT, location = MatchAfterImmediately())
    )
)

internal object FeedMenuCreatorFingerprint : Fingerprint(
    returnType = "V",
    strings = listOf("MediaOptionsOverflowMenuCreator")
)

internal object AddFeedOptionFingerprint : Fingerprint(
    classFingerprint = FeedMenuCreatorFingerprint,
    parameters = listOf("L", MEDIA_OPTION_CLASS, "L", "L", "Ljava/lang/CharSequence;", "Ljava/util/ArrayList;", "Z")
)

internal fun feedMenuListFingerprint(creatorClass: String, modelClass: String) = Fingerprint(
    strings = listOf("TEXT_POST_APP_INACTIVE"),
    filters = listOf(
        fieldAccess(type = creatorClass, opcode = Opcode.IGET_OBJECT),
        newInstance(modelClass),
        methodCall(name = "<init>", location = MatchAfterImmediately()),
        newInstance("Ljava/util/ArrayList;", location = MatchAfterImmediately()),
        methodCall(smali = "Ljava/util/ArrayList;-><init>()V", location = MatchAfterImmediately())
    )
)

internal fun bridgeFingerprint(methodName: String) = Fingerprint(
    definingClass = Constants.BRIDGE_CLASS,
    name = methodName
)
