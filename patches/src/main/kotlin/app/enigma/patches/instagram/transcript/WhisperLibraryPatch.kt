package app.enigma.patches.instagram.transcript

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile

private const val ABI = "arm64-v8a"

internal val whisperLibraryPatch = patch(
    description = "Adds the whisper.cpp libraries."
) {
    execute {
        listOf("libenigma_whisper.so", "libenigma_whisper_v82.so").forEach { name ->
            val library = object {}.javaClass.classLoader.getResourceAsStream("instagram/transcript/$ABI/$name")
                ?: throw PatchException("Bundled library not found: $name")
            val target = resourceFile("lib/$ABI/$name", false)
            target.parentFile.mkdirs()
            library.use { input -> target.outputStream().use(input::copyTo) }
        }
    }
}
