package dev.whitevr

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.Typeface
import kotlin.math.roundToInt

class MainActivity : Activity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var rotationVector: Sensor? = null
    private var accelerometer: Sensor? = null
    private lateinit var preview: StereoPreview

    private var pitch = 0f
    private var roll = 0f
    private var yaw = 0f
    private var trackingSource = "Aguardando sensores"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        preview = StereoPreview(this)
        setContentView(preview)
    }

    override fun onResume() {
        super.onResume()
        val sensor = rotationVector ?: accelerometer
        sensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        if (sensor == null) {
            trackingSource = "Sem sensor compatível"
            preview.updatePose(pitch, roll, yaw, trackingSource)
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val matrix = FloatArray(9)
            val orientation = FloatArray(3)
            SensorManager.getRotationMatrixFromVector(matrix, event.values)
            SensorManager.getOrientation(matrix, orientation)
            yaw = Math.toDegrees(orientation[0].toDouble()).toFloat()
            pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
            roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
            trackingSource = "Vetor de rotação"
        } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            // Approximate fallback only; accelerometer alone is not full head tracking.
            val ax = event.values[0]
            val ay = event.values[1]
            pitch = Math.toDegrees(kotlin.math.atan2(ay.toDouble(), event.values[2].toDouble())).toFloat()
            roll = Math.toDegrees(kotlin.math.atan2(ax.toDouble(), event.values[2].toDouble())).toFloat()
            trackingSource = "Acelerômetro (limitado)"
        }
        preview.updatePose(pitch, roll, yaw, trackingSource)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

private class StereoPreview(context: Context) : View(context) {
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 25, 39) }
    private val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(70, 220, 210); strokeWidth = 2.5f; style = Paint.Style.STROKE
    }
    private val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 18f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val info = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(170, 190, 210); textSize = 16f
    }
    private var pitch = 0f
    private var roll = 0f
    private var yaw = 0f
    private var source = "Aguardando sensores"

    fun updatePose(pitch: Float, roll: Float, yaw: Float, source: String) {
        this.pitch = pitch; this.roll = roll; this.yaw = yaw; this.source = source
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        val half = width / 2f
        drawEye(canvas, 0f, half, "OLHO ESQUERDO")
        drawEye(canvas, half, width.toFloat(), "OLHO DIREITO")
        canvas.drawRect(half - 1f, 0f, half + 1f, height.toFloat(), panel)
        canvas.drawText("WHITEVR  •  PROTÓTIPO 0.1", 22f, 30f, info)
        canvas.drawText(
            "P ${pitch.roundToInt()}°   R ${roll.roundToInt()}°   Y ${yaw.roundToInt()}°   •   $source",
            22f, height - 20f, info
        )
    }

    private fun drawEye(canvas: Canvas, left: Float, right: Float, label: String) {
        val top = 48f
        val bottom = height - 48f
        canvas.drawRoundRect(left + 10f, top, right - 10f, bottom, 20f, 20f, panel)
        val cx = (left + right) / 2f
        val cy = height / 2f
        val dx = (yaw / 90f).coerceIn(-1f, 1f) * 16f
        val dy = (pitch / 60f).coerceIn(-1f, 1f) * 16f
        canvas.save()
        canvas.rotate(roll.coerceIn(-35f, 35f), cx, cy)
        canvas.drawCircle(cx + dx, cy + dy, 34f, cyan)
        canvas.drawLine(cx - 52f + dx, cy + dy, cx + 52f + dx, cy + dy, cyan)
        canvas.drawLine(cx + dx, cy - 52f + dy, cx + dx, cy + 52f + dy, cyan)
        canvas.restore()
        canvas.drawText(label, left + 24f, 78f, title)
        canvas.drawText("Preview estereoscópico", left + 24f, height - 64f, info)
    }
}
