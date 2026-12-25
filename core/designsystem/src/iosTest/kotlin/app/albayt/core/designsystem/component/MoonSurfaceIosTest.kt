package app.albayt.core.designsystem.component

import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** The moon's surface as the iPhone reads it from the app's file: the same pixels Android reads. */
class MoonSurfaceIosTest {
    @Test
    fun the_surface_is_the_file_given() = runBlocking { theSurfaceIsTheFileGiven() }
}
