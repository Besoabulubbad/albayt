package app.albayt.core.platform

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlin.math.abs

/**
 * The compass from Android's rotation sensor, which joins the magnetometer with the phone's other motion sensors.
 * True north comes from Android's own model of the earth's field at the given place.
 */
internal class AndroidCompass(private val context: Context) : Compass {

    private val sensors: SensorManager? get() = context.getSystemService(SensorManager::class.java)

    override val available: Boolean
        get() = sensors?.let {
            it.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null &&
                it.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
        } == true

    override fun headings(near: GeoPoint?): Flow<Float> = callbackFlow {
        val manager = sensors
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (manager == null || sensor == null || !available) {
            close()
            return@callbackFlow
        }
        val declination = near?.let { declinationAt(it, System.currentTimeMillis()) } ?: 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(heading(event.values, declination))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { manager.unregisterListener(listener) }
    }.conflate()

    internal companion object {
        /** How far true north is from magnetic north at [place], in degrees east, by Android's model of the field. */
        fun declinationAt(place: GeoPoint, atMillis: Long): Float =
            GeomagneticField(place.latitude.toFloat(), place.longitude.toFloat(), 0f, atMillis).declination

        /**
         * The heading a rotation-vector reading gives, with [declination] added: where the phone's top points
         * while it lies flat, and where its back faces once it is held up more than half way, since the top then
         * points at the sky and says nothing of direction.
         */
        fun heading(rotationVector: FloatArray, declination: Float): Float {
            val matrix = FloatArray(MATRIX)
            SensorManager.getRotationMatrixFromVector(matrix, rotationVector)
            val orientation = FloatArray(AXES)
            SensorManager.getOrientation(matrix, orientation)
            if (abs(Math.toDegrees(orientation[1].toDouble())) > HELD_UP) {
                val upright = FloatArray(MATRIX)
                SensorManager.remapCoordinateSystem(matrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, upright)
                SensorManager.getOrientation(upright, orientation)
            }
            val degrees = Math.toDegrees(orientation[0].toDouble()).toFloat() + declination
            return ((degrees % FULL_TURN) + FULL_TURN) % FULL_TURN
        }

        private const val MATRIX = 9
        private const val AXES = 3
        private const val FULL_TURN = 360f

        /** Tilted up past this, in degrees, the phone is being held up, not lying. */
        private const val HELD_UP = 45.0
    }
}
