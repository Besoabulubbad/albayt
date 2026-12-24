package app.albayt.feature.account

/**
 * What the app's shell does for the update's row, since each has a sheet of the shell's the first time: [download]
 * fetches the update and asks once for leave to notify; [install] installs, with the sheet before Android's question
 * (design v10 U3).
 */
class UpdateActions(val download: () -> Unit, val install: () -> Unit)
