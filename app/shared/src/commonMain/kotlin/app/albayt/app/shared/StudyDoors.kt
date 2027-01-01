package app.albayt.app.shared

import app.albayt.core.domain.StudyDoor
import app.albayt.core.live.PartId
import app.albayt.core.realtime.House
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.scope.Scope

/**
 * The door of «دراسة»: [open] is the build's own word (ADR 0069), and the house's is what an owner set for this person
 * (design v10 O6, Q8L). It is locked only when the service said what is open for them and the study is not among it: a
 * phone with no account, or one the service has not answered, goes by the build.
 */
fun Scope.studyDoor(open: Boolean): StudyDoor = StudyDoor(
    open,
    get<House>().state.map { house -> house.open?.let { STUDY !in it } ?: false }.distinctUntilChanged(),
)

private val STUDY = PartId("study")
