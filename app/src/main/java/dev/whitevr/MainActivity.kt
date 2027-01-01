package dev.whitevr

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

class MainActivity : Activity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var activeSensor: Sensor? = null
    private lateinit var preview: StereoPreview
    private var rawPitch = 0f
    private var rawRoll = 0f
    private var rawYaw = 0f
    private var basePitch = 0f
    private var baseRoll = 0f
    private var baseYaw = 0f
    private var filteredPitch = 0f
    private var filteredRoll = 0f
    private var filteredYaw = 0f
    private var hasBaseline = false
    private var hasFilterValue = false
    private var trackingSource = "Procurando sensores"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        activeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        preview = StereoPreview(this, { recenter() }, { preview.toggleComfortMode() })
        setContentView(preview)
    }

    override fun onResume() {
        super.onResume()
        if (activeSensor == null) {
            trackingSource = "Sem sensor compatível"
            preview.updatePose(0f, 0f, 0f, trackingSource)
        } else {
            sensorManager.registerListener(this, activeSensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    private fun recenter() {
        basePitch = rawPitch
        baseRoll = rawRoll
        baseYaw = rawYaw
        filteredPitch = 0f
        filteredRoll = 0f
        filteredYaw = 0f
        hasBaseline = true
        hasFilterValue = true
        preview.updatePose(0f, 0f, 0f, trackingSource)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                val matrix = FloatArray(9)
                val orientation = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                SensorManager.getOrientation(matrix, orientation)
                rawYaw = Math.toDegrees(orientation[0].toDouble()).toFloat()
                rawPitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
                rawRoll = Math.toDegrees(orientation[2].toDouble()).toFloat()
                trackingSource = "Vetor de rotação"
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                rawPitch = Math.toDegrees(kotlin.math.atan2(ay.toDouble(), az.toDouble())).toFloat()
                rawRoll = Math.toDegrees(kotlin.math.atan2(ax.toDouble(), az.toDouble())).toFloat()
                rawYaw = 0f
                trackingSource = "Acelerômetro (limitado)"
            }
        }
        if (!hasBaseline) {
            basePitch = rawPitch
            baseRoll = rawRoll
            baseYaw = rawYaw
            hasBaseline = true
        }

        // Smooth small sensor jumps while keeping angle wraparound correct.
        val targetPitch = normalizeAngle(rawPitch - basePitch)
        val targetRoll = normalizeAngle(rawRoll - baseRoll)
        val targetYaw = normalizeAngle(rawYaw - baseYaw)
        if (!hasFilterValue) {
            filteredPitch = targetPitch
            filteredRoll = targetRoll
            filteredYaw = targetYaw
            hasFilterValue = true
        } else {
            filteredPitch = smoothAngle(filteredPitch, targetPitch, FILTER_ALPHA)
            filteredRoll = smoothAngle(filteredRoll, targetRoll, FILTER_ALPHA)
            filteredYaw = smoothAngle(filteredYaw, targetYaw, FILTER_ALPHA)
        }
        preview.updatePose(filteredPitch, filteredRoll, filteredYaw, trackingSource)
    }

    private fun smoothAngle(current: Float, target: Float, alpha: Float): Float =
        normalizeAngle(current + normalizeAngle(target - current) * alpha)

    private fun normalizeAngle(value: Float): Float {
        var angle = value
        while (angle > 180f) angle -= 360f
        while (angle < -180f) angle += 360f
        return angle
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val FILTER_ALPHA = 0.22f
    }
}

private class StereoPreview(
    context: Context,
    private val onRecenter: () -> Unit,
    private val onComfortChanged: () -> Unit
) : View(context) {
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 36, 54) }
    private val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(74, 222, 210)
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }
    private val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val info = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(177, 195, 214)
        textSize = 14f
    }
    private val button = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(35, 94, 112) }
    private val comfortButton = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(47, 74, 91) }
    private val buttonText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 15f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val buttonRect = RectF()
    private val comfortRect = RectF()
    private var pitch = 0f
    private var roll = 0f
    private var yaw = 0f
    private var source = "Aguardando sensores"
    private var comfortMode = true

    fun updatePose(pitch: Float, roll: Float, yaw: Float, source: String) {
        this.pitch = pitch
        this.roll = roll
        this.yaw = yaw
        this.source = source
        postInvalidateOnAnimation()
    }

    fun toggleComfortMode() {
        comfortMode = !comfortMode
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        val half = width / 2f
        drawEye(canvas, 0f, half, "OLHO ESQUERDO")
        drawEye(canvas, half, width.toFloat(), "OLHO DIREITO")
        canvas.drawRect(half - 1f, 0f, half + 1f, height.toFloat(), accent)
        canvas.drawText("WHITEVR  •  PROTÓTIPO 0.1.1", 20f, 28f, info)
        canvas.drawText("P ${pitch.roundToInt()}°   R ${roll.roundToInt()}°   Y ${yaw.roundToInt()}°", 20f, height - 18f, info)
        canvas.drawText(source, 20f, 52f, info)

        buttonRect.set(width - 170f, 16f, width - 20f, 58f)
        canvas.drawRoundRect(buttonRect, 12f, 12f, button)
        canvas.drawText("CENTRALIZAR", buttonRect.centerX(), buttonRect.centerY() + 5f, buttonText)

        comfortRect.set(width - 170f, 66f, width - 20f, 108f)
        canvas.drawRoundRect(comfortRect, 12f, 12f, comfortButton)
        canvas.drawText(
            if (comfortMode) "CONFORTO: ON" else "CONFORTO: OFF",
            comfortRect.centerX(), comfortRect.centerY() + 5f, buttonText
        )
    }

    private fun drawEye(canvas: Canvas, left: Float, right: Float, label: String) {
        val top = 120f
        val bottom = height - 58f
        canvas.drawRoundRect(left + 9f, top, right - 9f, bottom, 18f, 18f, panel)
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        val movementLimit = if (comfortMode) 10f else 18f
        val rotationLimit = if (comfortMode) 18f else 35f
        val dx = (yaw / 90f).coerceIn(-1f, 1f) * movementLimit
        val dy = (pitch / 60f).coerceIn(-1f, 1f) * movementLimit
        canvas.save()
        canvas.rotate(roll.coerceIn(-rotationLimit, rotationLimit), cx, cy)
        canvas.drawCircle(cx + dx, cy + dy, 34f, accent)
        canvas.drawLine(cx - 52f + dx, cy + dy, cx + 52f + dx, cy + dy, accent)
        canvas.drawLine(cx + dx, cy - 52f + dy, cx + dx, cy + 52f + dy, accent)
        canvas.restore()
        canvas.drawText(label, left + 22f, 146f, title)
        canvas.drawText("Prévia 2D lado a lado", left + 22f, height - 34f, info)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            when {
                buttonRect.contains(event.x, event.y) -> {
                    onRecenter()
                    performClick()
                }
                comfortRect.contains(event.x, event.y) -> {
                    onComfortChanged()
                    performClick()
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
