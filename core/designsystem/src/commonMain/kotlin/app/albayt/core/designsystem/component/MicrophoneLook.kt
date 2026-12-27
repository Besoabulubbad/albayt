package app.albayt.core.designsystem.component

/** How a person's own microphone is, as its control shows it. */
enum class MicrophoneLook {
    /** Open and sent: it fills with the voice. */
    Open,

    /** Closed: crossed out, and empty whatever is said of the sound. */
    Closed,

    /** Neither yet: the sound is being joined, or it dropped and returns. Empty, and nothing can be pressed. */
    Waiting,
}
