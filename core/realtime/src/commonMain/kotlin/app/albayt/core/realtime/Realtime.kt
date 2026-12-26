package app.albayt.core.realtime

/**
 * Everything that talks to a server, behind one seam, by area (the brief asks that it "stay behind one interface
 * ... so the server can be swapped"). A screen is handed the one area it needs and never learns what is behind it:
 * nothing today ([NoService]), the stand-in in a test and a developer's build, the real service later
 * (docs/specs/realtime.md).
 */
interface Realtime {
    val session: Session
    val account: OwnAccount
    val house: House
    val schedule: Schedule
    val requests: RecitingRequests
    val lives: Lives
    val voice: VoiceDoor
    val notices: Notices
}
