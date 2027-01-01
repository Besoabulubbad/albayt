package app.albayt.core.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Whether «دراسة» is [open] in this build (ADR 0069). The words' roots and forms come from data whose owner has not
 * yet said that it may be handed out in this way, so the study is in the early versions alone: where it is closed,
 * nothing on any page leads to it. The app says which, once, as it starts.
 *
 * In a build that has it, the house may still close it for this person (design v10 O6, Q8L): while it is [locked] the
 * ways into it stay where they are, each with a lock and «قريبًا», and open nothing.
 *
 * What a person put in a study in an early version stays on their phone, and shows again when it opens.
 */
class StudyDoor(val open: Boolean, val locked: Flow<Boolean> = flowOf(false))
