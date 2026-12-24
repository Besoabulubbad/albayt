package app.albayt.core.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * The phone's compass, for pointing at the moon (design v10 H7). It needs no permission, nothing it reads is kept,
 * and nothing is sent anywhere.
 */
interface Compass {
    /** Whether the phone has a compass at all. Without one the page gives the direction in words only. */
    val available: Boolean

    /**
     * The direction the top of the phone points to, in degrees clockwise from north, for as long as it is collected.
     * While the phone is held up, it is the direction its back faces. With [near], the readings are corrected from
     * magnetic north to true north for that part of the earth, where the platform can do so.
     */
    fun headings(near: GeoPoint? = null): Flow<Float>
}

/** A phone with no compass. */
object NoCompass : Compass {
    override val available: Boolean = false

    override fun headings(near: GeoPoint?): Flow<Float> = emptyFlow()
}
