package app.albayt

import android.content.Context
import app.albayt.core.voice.voiceModule
import org.koin.core.module.Module

/**
 * The voice, in a `direct` build that was given the address of a voice server (`-Palbayt.voiceServer=…`; ADR 0058,
 * ADR 0059). This file is that build's; every other `direct` build has the other one (`src/noVoice`), which holds
 * nothing, and does not carry the module this one names.
 *
 * It binds the sound of a room by LiveKit's library in place of "no voice", and says that the build holds the
 * library, which «مصادر النص والصوت» then names.
 */
internal object VoiceBuild {
    fun modules(context: Context): List<Module> =
        listOfNotNull(voiceModule(context, context.getString(R.string.voice_server)))
}
