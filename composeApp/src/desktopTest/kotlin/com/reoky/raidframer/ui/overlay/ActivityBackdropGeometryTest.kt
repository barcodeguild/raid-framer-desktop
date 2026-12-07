package com.reoky.raidframer.ui.overlay

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ActivityBackdropGeometryTest {
  @Test
  fun wavePositionsAndVelocitiesMatchAtCycleBoundary() {
    val activity = ActivityBackdropGeometry.smoothActivity(listOf(0f, 0.2f, 0.9f, 0.1f, 0.4f))
    val epsilon = 0.001f
    val endPhase = ActivityBackdropGeometry.PHASE_CYCLE_RADIANS

    for (ribbon in 0 until ActivityBackdropGeometry.RIBBON_COUNT) {
      for (pointer in listOf(Offset(-1f, -1f), Offset(0.48f, 0.56f))) {
        for (pulse in listOf(0f, 0.78f)) {
          val start = point(ribbon, 0f, activity, pointer, pulse)
          val end = point(ribbon, endPhase, activity, pointer, pulse)
          val beforeStart = point(ribbon, -epsilon, activity, pointer, pulse)
          val afterStart = point(ribbon, epsilon, activity, pointer, pulse)
          val beforeEnd = point(ribbon, endPhase - epsilon, activity, pointer, pulse)
          val afterEnd = point(ribbon, endPhase + epsilon, activity, pointer, pulse)

          assertNear(start.x, end.x, 0.001f)
          assertNear(start.y, end.y, 0.001f)
          assertNear((afterStart.x - beforeStart.x) / (2f * epsilon), (afterEnd.x - beforeEnd.x) / (2f * epsilon), 0.025f)
          assertNear((afterStart.y - beforeStart.y) / (2f * epsilon), (afterEnd.y - beforeEnd.y) / (2f * epsilon), 0.025f)
        }
      }
    }
  }

  @Test
  fun pointsExtendPastBothCardEdges() {
    val left = point(0, 0f, emptyList(), Offset(-1f, -1f), 0f, t = -ActivityBackdropGeometry.EDGE_OVERSCAN)
    val right = point(0, 0f, emptyList(), Offset(-1f, -1f), 0f, t = 1f + ActivityBackdropGeometry.EDGE_OVERSCAN)

    assertTrue(left.x < 0f)
    assertTrue(right.x > 1_000f)
  }

  @Test
  fun activitySmoothingSoftensInteriorAndLeftEdgeSpikes() {
    val interiorSpike = List(120) { index -> if (index == 60) 1f else 0f }
    val leftEdgeSpike = List(120) { index -> if (index == 0) 1f else 0f }
    val interiorSmoothed = ActivityBackdropGeometry.smoothActivity(interiorSpike)
    val leftEdgeSmoothed = ActivityBackdropGeometry.smoothActivity(leftEdgeSpike)
    val largestNeighborChange = leftEdgeSmoothed.zipWithNext { first, second -> abs(second - first) }.maxOrNull() ?: 0f

    assertTrue(largestNeighborChange < 0.12f)
    assertTrue(interiorSmoothed[60] > interiorSmoothed[50])
    assertEquals(emptyList(), ActivityBackdropGeometry.smoothActivity(emptyList()))
    assertEquals(0f, ActivityBackdropGeometry.activityAt(emptyList(), 0.5f))
  }

  @Test
  fun activitySmoothingPreservesConstantAndSingleSampleSeries() {
    val constant = ActivityBackdropGeometry.smoothActivity(List(17) { 0.4f })
    val single = ActivityBackdropGeometry.smoothActivity(listOf(0.7f))

    assertTrue(constant.all { abs(it - 0.4f) < 0.0001f })
    assertTrue(abs(single.single() - 0.7f) < 0.0001f)
  }

  private fun point(ribbon: Int, phase: Float, activity: List<Float>, pointer: Offset, pulse: Float, t: Float = 0.42f) =
    ActivityBackdropGeometry.point(
      t = t,
      ribbon = ribbon,
      width = 1_000f,
      height = 300f,
      phase = phase,
      activity = activity,
      pointerPosition = pointer,
      combatPulse = pulse
    )

  private fun assertNear(expected: Float, actual: Float, tolerance: Float) {
    assertTrue(abs(expected - actual) <= tolerance, "Expected $expected to be within $tolerance of $actual")
  }
}