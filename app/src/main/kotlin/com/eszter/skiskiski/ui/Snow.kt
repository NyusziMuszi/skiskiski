package com.eszter.skiskiski.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.eszter.skiskiski.logic.SnowPile
import com.eszter.skiskiski.logic.bankLimits
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt
import kotlin.random.Random

/** About 12 moves a second: flakes step like lamps switching on and off, which is easy on the battery. */
private const val TICK_MS = 80L

/** New flakes a second, across the whole width. At 4, a bare card fills up in about two minutes. */
private const val FLAKES_PER_SECOND = 4f

/** How far a movement has to differ from gravity to loosen snow, in m/s². Lower is more sensitive. */
private const val JOLT = 4f

/**
 * The snow lying on one thing, such as a card. Give the same bank to [snowLayer], which draws it, and
 * [Snowfall], which adds to it. It is kept on the phone under [name] between visits.
 */
class SnowBank(context: Context, private val name: String, private val seed: Int) {
    private val store = context.getSharedPreferences("snow", Context.MODE_PRIVATE)

    /** Null until the ledge has been measured. */
    var pile: SnowPile? = null
        private set

    /** Goes up when the pile changes, to have it drawn again. */
    var version by mutableIntStateOf(0)
        private set

    /** Shows the bank at its deepest, for when nothing is falling. */
    var still by mutableStateOf(false)

    /** Where the ledge is. */
    var ledge: LayoutCoordinates? = null

    fun fit(columns: Int) {
        if (pile?.columns == columns) return
        val snow = pile?.encode() ?: store.getString(name, null).orEmpty()
        pile = SnowPile(bankLimits(columns, seed), snow)
        version++
    }

    fun land(column: Int) {
        if (pile?.land(column) == true) version++
    }

    fun shake(random: Random) = pile?.shake(random).orEmpty().also { if (it.isNotEmpty()) version++ }

    fun save() {
        val snow = pile?.encode() ?: return
        store.edit().putString(name, snow).apply()
    }
}

/** [name] is what the snow is saved under. The same [seed] always gives the same shape when full. */
@Composable
fun rememberSnowBank(name: String, seed: Int): SnowBank {
    val context = LocalContext.current
    return remember(name) { SnowBank(context, name, seed) }
}

/** Exactly the size of every other dot, with no outline: anything bigger looks off the grid. */
private fun DrawScope.snowDots(centres: List<Offset>, extras: ExtraColors, pitch: Float) =
    dots(SolidColor(extras.snow), centres, pitch * DOT)

/**
 * Dots of snow lying along the top edge, heaped above it and straight underneath. Put it before
 * anything that clips, and after [onMatrix], so that the snow is on the same grid as the rest. It reaches 10dp above the edge, so leave room in a scrolling list.
 */
@Composable
fun Modifier.snowLayer(bank: SnowBank): Modifier {
    val extras = LocalExtraColors.current
    val pitch = LocalDensity.current.dotPitchPx()
    return onSizeChanged { bank.fit((it.width / pitch).toInt()) }
        .onGloballyPositioned { bank.ledge = it }
        .drawWithContent {
            drawContent()
            // Read here, so that a landing flake redraws this and rebuilds nothing.
            bank.version
            val pile = bank.pile ?: return@drawWithContent
            val centres = buildList {
                for (column in 0 until pile.columns) {
                    // The bottom row is just inside the edge.
                    repeat(if (bank.still) pile.limit(column) else pile.height(column)) { row ->
                        add(Offset((column + 0.5f) * pitch, (0.5f - row) * pitch))
                    }
                }
            }
            snowDots(centres, extras, pitch)
        }
}

/** [row] counts down from the top of the screen, and [speed] is rows a tick. [loose] ones were shaken off. */
private class Flake(var column: Int, var row: Float, val speed: Float, val loose: Boolean = false)

/** The falling flakes, on the same grid of dots as the snow lying on [bank]. */
private class Flurry(private val bank: SnowBank, private val pitch: Float) {
    private val random = Random.Default
    private val flakes = mutableListOf<Flake>()
    private var begun = false

    /** Where column 0, row 0 of the grid starts. */
    private var origin = Offset.Zero
    private var rows = 0

    /** The row the ledge's top edge is at. Negative when it has scrolled away. */
    private var ledgeRow = 0

    /** Finds the ledge again, as it moves when the page is scrolled. Null if it isn't on the screen yet. */
    private fun measure(sky: LayoutCoordinates?): SnowPile? {
        val pile = bank.pile ?: return null
        val ledge = bank.ledge?.takeIf { it.isAttached } ?: return null
        if (sky == null || !sky.isAttached) return null
        val corner = sky.localPositionOf(ledge, Offset.Zero)
        ledgeRow = floor(corner.y / pitch).toInt()
        origin = Offset(corner.x, corner.y - ledgeRow * pitch)
        rows = ceil(sky.size.height / pitch).toInt()
        return pile
    }

    private fun flake(across: IntRange, row: Float) =
        Flake(across.random(random), row, speed = 0.5f + random.nextFloat() * 0.6f)

    fun step(sky: LayoutCoordinates?) {
        val pile = measure(sky) ?: return
        // The ledge's own columns, and as many more as reach the sides of the screen.
        val left = -ceil(origin.x / pitch).toInt()
        val right = ceil((sky!!.size.width - origin.x) / pitch).toInt()
        val across = left until right
        val perTick = FLAKES_PER_SECOND * TICK_MS / 1000f

        if (!begun) {
            begun = true
            // As if it had been snowing for a while. None below the ledge, where it is sheltered.
            repeat((rows * perTick / 0.8f).toInt()) {
                val flake = flake(across, random.nextFloat() * rows)
                if (flake.column !in 0 until pile.columns || flake.row < ledgeRow - MAX_DEPTH) flakes += flake
            }
        }
        if (random.nextFloat() < perTick) flakes += flake(across, 0f)

        flakes.removeAll { flake ->
            flake.row += flake.speed
            if (random.nextInt(12) == 0) drift(flake, pile.columns)
            when {
                flake.row >= rows -> true
                flake.loose || flake.column !in 0 until pile.columns -> false
                flake.row < ledgeRow - pile.height(flake.column) -> false
                else -> {
                    if (ledgeRow >= 0) bank.land(flake.column)
                    true
                }
            }
        }
    }

    /** One column to either side, but never in under the ledge or out from it. */
    private fun drift(flake: Flake, columns: Int) {
        val to = flake.column + if (random.nextBoolean()) 1 else -1
        if (flake.loose || (to in 0 until columns) == (flake.column in 0 until columns)) flake.column = to
    }

    fun shake(sky: LayoutCoordinates?) {
        measure(sky) ?: return
        bank.shake(random).forEach {
            val row = (ledgeRow - it.row).toFloat()
            if (ledgeRow >= 0) flakes += Flake(it.column, row, speed = 2.4f + random.nextFloat() * 1.6f, loose = true)
        }
    }

    fun centres() = flakes.map { origin + Offset((it.column + 0.5f) * pitch, (floor(it.row) + 0.5f) * pitch) }

    private companion object {
        /** The deepest a bank gets, in dots. */
        const val MAX_DEPTH = 4
    }
}

/**
 * Snow falling in front of whatever is underneath. It settles on [bank], falls past it on either side,
 * and comes off when the phone is shaken. Touches go straight through it. It stops while the app is out
 * of sight, and there is none if the phone is set to remove animations.
 */
@Composable
fun Snowfall(bank: SnowBank, modifier: Modifier = Modifier) {
    val extras = LocalExtraColors.current
    val context = LocalContext.current
    val pitch = LocalDensity.current.dotPitchPx()
    val owner = LocalLifecycleOwner.current
    val flurry = remember(bank, pitch) { Flurry(bank, pitch) }
    val sky = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var tick by remember { mutableIntStateOf(0) }

    LifecycleStartEffect(bank) {
        onStopOrDispose { bank.save() }
    }
    LaunchedEffect(owner, flurry) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Looked at again on each return, in case the setting has changed.
            val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            bank.still = scale == 0f
            if (bank.still) return@repeatOnLifecycle

            val sensors = context.getSystemService(SensorManager::class.java)
            val onJolt = JoltListener { flurry.shake(sky[0]) }
            // Does nothing on a phone without the sensor.
            sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                ?.let { sensors.registerListener(onJolt, it, SensorManager.SENSOR_DELAY_UI) }
            try {
                while (true) {
                    delay(TICK_MS)
                    flurry.step(sky[0])
                    tick++
                }
            } finally {
                sensors.unregisterListener(onJolt)
            }
        }
    }

    // Its own layer, so a move redraws the flakes and not the screen underneath.
    Canvas(modifier.onGloballyPositioned { sky[0] = it }.graphicsLayer()) {
        tick
        if (!bank.still) snowDots(flurry.centres(), extras, pitch)
    }
}

/** Calls [onJolt] for every reading that is well off plain gravity, so a longer shake calls it more. */
private class JoltListener(private val onJolt: () -> Unit) : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = event.values
        if (abs(sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH) > JOLT) onJolt()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
