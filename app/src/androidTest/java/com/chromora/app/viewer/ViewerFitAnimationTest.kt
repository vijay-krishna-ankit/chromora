package com.chromora.app.viewer

import androidx.activity.ComponentActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ViewerFitAnimationTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun interruptedFitLeavesTheCurrentTransformForPinch() {
        rule.mainClock.autoAdvance = false
        var scope: CoroutineScope? = null
        var animation: Job? = null
        var transform = ViewerTransform(2f, 30f, 0f)
        var completed = false
        rule.setContent { val currentScope = rememberCoroutineScope(); SideEffect { scope = currentScope } }
        rule.runOnIdle {
            animation = scope!!.launch {
                animateViewerFit(transform, ViewerTransform(4f, 150f, 0f)) { transform = it }
                completed = true
            }
        }
        rule.mainClock.advanceTimeBy(120)
        lateinit var pinchResult: ViewerTransform
        rule.runOnIdle {
            assertTrue(transform.scale > 2f && transform.scale < 4f)
            animation!!.cancel()
            pinchResult = transform.copy(scale = transform.scale * 1.2f, panX = transform.panX + 15f)
            transform = pinchResult
        }
        rule.mainClock.advanceTimeBy(500)
        rule.runOnIdle { assertEquals(pinchResult, transform); assertFalse(completed) }
        rule.mainClock.autoAdvance = true
    }
    @Test fun localFallbackAnimatesFitHeightAndReturnsToFitScreen() {
        rule.mainClock.autoAdvance = false
        var scope: CoroutineScope? = null
        var transform = ViewerTransform(1f, 0f, 0f)
        val fitScale = heightFitRatio(300, 600, 2000, 1000)
        rule.setContent { val currentScope = rememberCoroutineScope(); SideEffect { scope = currentScope } }
        rule.runOnIdle { scope!!.launch { animateViewerFit(transform, ViewerTransform(fitScale, 450f, 0f)) { transform = it } } }
        rule.mainClock.advanceTimeBy(120)
        rule.runOnIdle { assertTrue(transform.scale > 1f && transform.scale < fitScale); assertTrue(transform.panX > 0f && transform.panX < 450f) }
        rule.mainClock.advanceTimeBy(400)
        rule.runOnIdle {
            assertEquals(fitScale, transform.scale, 0.001f)
            assertEquals(450f, transform.panX, 0.001f)
            scope!!.launch { animateViewerFit(transform, ViewerTransform(1f, 0f, 0f)) { transform = it } }
        }
        rule.mainClock.advanceTimeBy(120)
        rule.runOnIdle { assertTrue(transform.scale > 1f && transform.scale < fitScale) }
        rule.mainClock.advanceTimeBy(400)
        rule.runOnIdle { assertEquals(1f, transform.scale, 0.001f); assertEquals(0f, transform.panX, 0.001f) }
        rule.mainClock.autoAdvance = true
    }}
