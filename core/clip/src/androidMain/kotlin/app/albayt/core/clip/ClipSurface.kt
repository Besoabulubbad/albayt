package app.albayt.core.clip

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.view.Surface
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Brings pictures to a film's coder: [surface] is what the coder reads, [width] by [height]; the pictures are
 * [drawnWidth] by [drawnHeight]. It belongs to the thread it was made on.
 */
internal class ClipSurface(
    private val surface: Surface,
    private val width: Int,
    private val height: Int,
    private val drawnWidth: Int,
    private val drawnHeight: Int,
) : AutoCloseable {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var window: EGLSurface = EGL14.EGL_NO_SURFACE
    private val numbers = ByteBuffer.allocateDirect(drawnWidth * drawnHeight * BYTES).order(ByteOrder.nativeOrder())

    /** The picture as it was given, and whether the film has not been shown it yet. */
    private var given: IntArray? = null
    private var new = false

    init {
        open()
    }

    private fun open() {
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) { "No drawing surface for a film" }
        val config = config()
        context = EGL14.eglCreateContext(
            display,
            config,
            EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
            0,
        )
        window = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(display, window, window, context)) { "The film's surface cannot be drawn on" }
        prepare()
    }

    private fun config(): EGLConfig {
        val asked = intArrayOf(
            EGL14.EGL_RED_SIZE, EIGHT,
            EGL14.EGL_GREEN_SIZE, EIGHT,
            EGL14.EGL_BLUE_SIZE, EIGHT,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGLExt.EGL_RECORDABLE_ANDROID, 1,
            EGL14.EGL_NONE,
        )
        val found = arrayOfNulls<EGLConfig>(1)
        EGL14.eglChooseConfig(display, asked, 0, found, 0, 1, IntArray(1), 0)
        return checkNotNull(found[0]) { "No form of picture a film can be made of" }
    }

    /** One picture that covers the whole of the film, top at the top. */
    private fun prepare() {
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, shader(GLES20.GL_VERTEX_SHADER, PLACES))
        GLES20.glAttachShader(program, shader(GLES20.GL_FRAGMENT_SHADER, COLOURS))
        GLES20.glLinkProgram(program)
        GLES20.glUseProgram(program)
        val corners = ByteBuffer.allocateDirect(CORNERS.size * BYTES).order(ByteOrder.nativeOrder()).asFloatBuffer()
        corners.put(CORNERS).position(0)
        val corner = GLES20.glGetAttribLocation(program, "corner")
        GLES20.glEnableVertexAttribArray(corner)
        GLES20.glVertexAttribPointer(corner, 2, GLES20.GL_FLOAT, false, 0, corners)
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[0])
        listOf(
            GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR,
            GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR,
            GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE,
            GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE,
        ).forEach { (what, how) -> GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, what, how) }
        GLES20.glViewport(0, 0, width, height)
    }

    private fun shader(kind: Int, source: String): Int = GLES20.glCreateShader(kind).also {
        GLES20.glShaderSource(it, source)
        GLES20.glCompileShader(it)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(it, GLES20.GL_COMPILE_STATUS, compiled, 0)
        check(compiled[0] != 0) { "The film's drawing was refused: " + GLES20.glGetShaderInfoLog(it) }
    }

    /**
     * Begins again, with the picture it has. What a phone keeps for drawing is not sure to outlast the app's time
     * behind another: on the emulator, pictures taken after it were lost without an error (ADR 0074).
     */
    fun again() {
        leave()
        open()
        given?.let(::take)
    }

    /** From now on the picture is [argb], which is not changed before the next. */
    fun take(argb: IntArray) {
        given = argb
        new = true
        numbers.asIntBuffer().put(argb)
        numbers.position(0)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES20.GL_RGBA,
            drawnWidth,
            drawnHeight,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            numbers,
        )
    }

    /** Gives the film the picture as it is, at [timeNs]. */
    fun show(timeNs: Long) {
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, CORNERS.size / 2)
        if (new) given?.let(::compare)
        new = false
        EGLExt.eglPresentationTimeANDROID(display, window, timeNs)
        check(EGL14.eglSwapBuffers(display, window)) { "The film took no more pictures" }
    }

    /**
     * Reads rows of what the film is about to be given, and holds them against [argb]: an ayah is never shown under
     * the sound of another. In a film made smaller than its
     * pictures each point is held against the nearest one.
     */
    private fun compare(argb: IntArray) {
        val row = ByteBuffer.allocateDirect(width * BYTES).order(ByteOrder.nativeOrder())
        for (part in 1 until ROWS) {
            val y = height * part / ROWS
            GLES20.glReadPixels(0, height - 1 - y, width, 1, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, row)
            var apart = 0L
            for (x in 0 until width) {
                val drawn = argb[y * drawnHeight / height * drawnWidth + x * drawnWidth / width]
                apart += abs((drawn shr GREEN and BYTE) - (row.get(x * BYTES + 1).toInt() and BYTE))
            }
            check(apart <= width * NEAR) { "The film was given another picture, $apart apart in row $y" }
        }
    }

    override fun close() {
        leave()
        EGL14.eglReleaseThread()
        surface.release()
    }

    private fun leave() {
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, window)
        EGL14.eglDestroyContext(display, context)
        EGL14.eglTerminate(display)
    }

    private companion object {
        const val BYTES = 4
        const val EIGHT = 8
        const val GREEN = 8
        const val BYTE = 0xFF

        /** The picture is compared in the rows between so many parts of it; [NEAR] is a mean that is still the same. */
        const val ROWS = 24
        const val NEAR = 3
        val CORNERS = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        const val PLACES = """
            attribute vec2 corner;
            varying vec2 place;
            void main() {
                gl_Position = vec4(corner, 0.0, 1.0);
                place = vec2(corner.x + 1.0, 1.0 - corner.y) / 2.0;
            }
        """

        /** A number of four bytes, ARGB, lies in memory with its blue first. */
        const val COLOURS = """
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif
            varying vec2 place;
            uniform sampler2D picture;
            void main() {
                gl_FragColor = vec4(texture2D(picture, place).bgr, 1.0);
            }
        """
    }
}
