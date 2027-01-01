package app.albayt.core.domain

/**
 * Whether «دراسة» is [open] in this build (ADR 0069). The words' roots and forms come from data whose owner has not
 * yet said that it may be handed out in this way, so the study is in the early versions alone: where it is closed,
 * nothing on any page leads to it. The app says which, once, as it starts.
 *
 * What a person put in a study in an early version stays on their phone, and shows again when it opens.
 */
class StudyDoor(val open: Boolean)
