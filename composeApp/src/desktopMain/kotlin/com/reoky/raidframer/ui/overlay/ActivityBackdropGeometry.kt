package com.reoky.raidframer.ui.overlay

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal object ActivityBackdropGeometry {
  const val RIBBON_COUNT = 11
  const val NODE_COLUMNS = 16
  const val EDGE_OVERSCAN = 0.07f
  val PHASE_CYCLE_RADIANS = (2.0 * PI).toFloat()

  fun smoothActivity(values: List<Float>): List<Float> {
    if (values.isEmpty()) return emptyList()
    val sigma = (values.size * 0.035f).coerceAtLeast(0.75f)
    val radius = (sigma * 3f).toInt().coerceAtLeast(1)
    val weights = FloatArray(radius * 2 + 1) { index ->
      val offset = index - radius
      val distance = offset / sigma
      kotlin.math.exp(-0.5f * distance * distance)
    }
    val weightSum = weights.sum()

    return values.indices.map { index ->
      var weightedValue = 0f
      for (offset in -radius..radius) {
        var sampleIndex = index + offset
        while (sampleIndex !in values.indices) {
          sampleIndex = if (sampleIndex < 0) -sampleIndex - 1 else 2 * values.lastIndex - sampleIndex + 1
        }
        weightedValue += values[sampleIndex] * weights[offset + radius]
      }
      weightedValue / weightSum
    }
  }

  fun eventAnchor(width: Float, height: Float, phase: Float): Offset = Offset(
    x = (0.5f + 0.5f * sin(phase * 2f)) * width,
    y = (0.5f + 0.5f * cos(phase * 3f)) * height
  )

  fun point(
    t: Float,
    ribbon: Int,
    width: Float,
    height: Float,
    phase: Float,
    activity: List<Float>,
    pointerPosition: Offset,
    combatPulse: Float
  ): Offset {
    val x = t * width
    val amplitude = height * 0.18f
    val baseY = height * (0.08f + ribbon * 0.105f)
    val spatialTravel = t * (3.4f + ribbon * 0.075f) + ribbon * 0.91f
    val ribbonFrequency = (1 + ribbon % 3).toFloat()
    val travel = spatialTravel - phase * ribbonFrequency
    val broadWave = sin(travel) * amplitude * (0.48f + (ribbon % 4) * 0.055f)
    val secondaryWave = sin(spatialTravel * 0.67f - phase * (ribbonFrequency * 2f + 1f) + ribbon * 1.4f) * amplitude * 0.25f
    val signal = activityAt(activity, t)
    val px = x + sin(spatialTravel * 0.61f - phase * (ribbonFrequency * 3f + 2f) + ribbon) * width * 0.018f
    val py = baseY + broadWave + secondaryWave + (signal - 0.25f) * height * 0.16f
    val pointer = Offset(pointerPosition.x * width, pointerPosition.y * height)
    val dx = px - pointer.x
    val dy = py - pointer.y
    val pointerInfluence = if (pointerPosition.x >= 0f) {
      radialInfluence(sqrt(dx * dx + dy * dy), height * 0.62f)
    } else 0f
    val eventAnchor = eventAnchor(width, height, phase)
    val eventDx = px - eventAnchor.x
    val eventDy = py - eventAnchor.y
    val eventInfluence = combatPulse * radialInfluence(sqrt(eventDx * eventDx + eventDy * eventDy), height * 0.75f)
    val lift = (pointerInfluence * 0.10f + eventInfluence * 0.16f) * height
    return Offset(px, py - lift)
  }

  private fun radialInfluence(distance: Float, radius: Float): Float {
    val influence = (1f - distance / radius).coerceIn(0f, 1f)
    return influence * influence * (3f - 2f * influence)
  }

  fun activityAt(activity: List<Float>, t: Float): Float {
    if (activity.isEmpty()) return 0f
    val position = t.coerceIn(0f, 1f) * (activity.size - 1)
    val lowerIndex = position.toInt()
    val upperIndex = (lowerIndex + 1).coerceAtMost(activity.lastIndex)
    val fraction = position - lowerIndex
    val easedFraction = fraction * fraction * (3f - 2f * fraction)
    val lower = activity[lowerIndex]
    val upper = activity[upperIndex]
    return lower + (upper - lower) * easedFraction
  }
}