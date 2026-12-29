package com.chromora.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.positionOnScreen

class BottomPillTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun destinationsSwitchSelection() {
        rule.setContent {
            var selected by remember { mutableStateOf("Home") }
            BottomPill(selected, onHome = { selected = "Home" }, onLibrary = { selected = "Library" }, onSettings = { selected = "Settings" })
        }
        rule.onNodeWithContentDescription("Home").assertIsSelected()
        rule.onNodeWithContentDescription("Library").performClick().assertIsSelected()
        rule.onNodeWithContentDescription("Settings").performClick().assertIsSelected()
        rule.onNodeWithContentDescription("Home").performClick().assertIsSelected()
    }
    @Test fun dockControlsKeepMinimumTouchTargetsInBothLayoutDirections() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                BottomPill("Home", {}, {}, {}, motionEnabled = false,
                    orb = DockOrb("Options", R.drawable.ic_filters, {}, emptyList()))
            }
        }
        fun verifyTargets() {
            val minimum = with(rule.density) { 48.dp.toPx() }
            listOf("Home", "Library", "Settings", "Options").forEach { label ->
                val bounds = rule.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot
                assertTrue("$label width ${bounds.width} is below $minimum", bounds.width + 1f >= minimum)
                assertTrue("$label height ${bounds.height} is below $minimum", bounds.height + 1f >= minimum)
            }
        }
        verifyTargets()
        rule.runOnIdle { direction = LayoutDirection.Rtl }
        verifyTargets()
    }
    @Test fun selectionStretchesAndSettlesDuringNavigation() {
        var selected by mutableStateOf("Home")
        rule.setContent { BottomPill(selected, {}, {}, {}) }
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { selected = "Settings" }
        rule.mainClock.advanceTimeBy(120)
        val moving = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        assertTrue(moving.width > moving.height + 1f)
        rule.mainClock.advanceTimeBy(3_000)
        val settled = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs(settled.width - settled.height) < 2f)
        rule.mainClock.autoAdvance = true
    }
    @Test fun highlightTracksMeasuredControlsInBothLayoutDirections() {
        var direction by mutableStateOf(LayoutDirection.Ltr)
        var selected by mutableStateOf("Home")
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                BottomPill(selected, { selected = "Home" }, { selected = "Library" }, { selected = "Settings" },
                    motionEnabled = false, orbLeading = true,
                    orb = DockOrb("Options", R.drawable.ic_filters, {}, emptyList()))
            }
        }
        fun assertAt(label: String) {
            val highlight = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
            val control = rule.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot
            assertTrue(kotlin.math.abs(highlight.left - control.left) < 2f)
            assertTrue(kotlin.math.abs(highlight.right - control.right) < 2f)
        }
        assertAt("Home")
        rule.onNodeWithContentDescription("Settings").performClick()
        assertAt("Settings")
        rule.runOnIdle { direction = LayoutDirection.Rtl }
        assertAt("Settings")
        rule.onNodeWithContentDescription("Home").performClick()
        assertAt("Home")
    }
    @Test fun rapidDestinationChangesRetargetOneHighlight() {
        var selected by mutableStateOf("Home")
        rule.mainClock.autoAdvance = false
        rule.setContent {
            BottomPill(selected, onHome = { selected = "Home" }, onLibrary = { selected = "Library" }, onSettings = { selected = "Settings" })
        }
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.mainClock.advanceTimeBy(80)
        rule.onNodeWithContentDescription("Library").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithContentDescription("Library").assertIsSelected()
        rule.onAllNodesWithTag("navigation_highlight").assertCountEquals(1)
        rule.mainClock.advanceTimeBy(3000)
        val highlight = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        val library = rule.onNodeWithContentDescription("Library").fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs(highlight.center.x - library.center.x) < 2f)
        rule.mainClock.autoAdvance = true
    }
    @Test fun selectedBlobMovesAtRestOnlyWhenMotionIsEnabled() {
        var motionEnabled by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent { BottomPill("Home", {}, {}, {}, motionEnabled = motionEnabled) }
        fun phase() = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().config[blobIdleMotionKey]
        rule.mainClock.advanceTimeByFrame()
        val start = phase()
        val samples = (1..6).map {
            rule.mainClock.advanceTimeBy(800)
            phase()
        }
        assertTrue(samples.any { kotlin.math.abs(start - it) > 0.05f })
        rule.runOnIdle { motionEnabled = false }
        rule.mainClock.advanceTimeByFrame()
        val still = phase()
        rule.mainClock.advanceTimeBy(2600)
        assertEquals(0.5f, still, 0.001f)
        assertEquals(still, phase(), 0.001f)
        rule.mainClock.autoAdvance = true
    }
    @Test fun arrivingAtAnotherTabEvolvesFromTheCurrentShape() {
        var selected by mutableStateOf("Home")
        rule.mainClock.autoAdvance = false
        rule.setContent { BottomPill(selected, {}, {}, {}) }
        fun phase() = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().config[blobIdleMotionKey]
        rule.mainClock.advanceTimeBy(1500)
        val before = phase()
        rule.runOnIdle { selected = "Settings" }
        rule.mainClock.advanceTimeByFrame()
        assertTrue(kotlin.math.abs(phase() - before) < 0.1f)
        rule.mainClock.advanceTimeBy(900)
        assertTrue(kotlin.math.abs(phase() - before) > 0.2f)
        rule.mainClock.autoAdvance = true
    }
    @Test fun searchSelectsOrbAndHighlightTracksEachControl() {
        var selected by mutableStateOf("Home")
        var searchOpen by mutableStateOf(false)
        var hasSearchResults by mutableStateOf(false)
        rule.setContent {
            BottomPill(selected, onHome = { selected = "Home"; searchOpen = false }, onLibrary = { selected = "Library"; searchOpen = false },
                onSettings = { selected = "Settings"; searchOpen = false }, motionEnabled = false, orbSelected = searchOpen || hasSearchResults,
                orb = DockOrb(if (searchOpen) "Focus search" else "Search and filters", R.drawable.ic_search, { searchOpen = true }, emptyList()))
        }
        fun assertHighlightAt(label: String) {
            val highlight = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
            val target = rule.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot
            assertTrue(kotlin.math.abs(highlight.center.x - target.center.x) < 2f)
            assertTrue(kotlin.math.abs(highlight.center.y - target.center.y) < 2f)
            assertTrue(kotlin.math.abs(highlight.width - highlight.height) < 2f)
        }
        assertHighlightAt("Home")
        rule.onNodeWithContentDescription("Search and filters").performClick()
        rule.onNodeWithContentDescription("Focus search").assertIsSelected()
        rule.onNodeWithContentDescription("Home").assertIsNotSelected()
        assertHighlightAt("Focus search")
        rule.runOnIdle { searchOpen = false; hasSearchResults = true }
        rule.onNodeWithContentDescription("Search and filters").assertIsSelected()
        assertHighlightAt("Search and filters")
        rule.runOnIdle { hasSearchResults = false }
        rule.onNodeWithContentDescription("Home").assertIsSelected()
        assertHighlightAt("Home")
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithContentDescription("Settings").assertIsSelected()
        assertHighlightAt("Settings")
        rule.onNodeWithContentDescription("Home").performClick()
        assertHighlightAt("Home")
    }
    @Test fun settingsAndContextCentersFollowDockSections() {
        var leading by mutableStateOf(false)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                BottomPill("Home", {}, {}, {}, motionEnabled = false, orbLeading = leading,
                    orb = DockOrb("Search", R.drawable.ic_search, {}, emptyList()))
            }
        }
        val desired = with(rule.density) { 68.dp.toPx() }
        for (layout in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            for (isLeading in listOf(false, true)) {
                rule.runOnIdle { direction = layout; leading = isLeading }
                val context = rule.onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInRoot
                val nearest = rule.onNodeWithContentDescription(if (isLeading) "Home" else "Settings").fetchSemanticsNode().boundsInRoot
                assertTrue("The context-adjacent icon should align with the main capsule", kotlin.math.abs(kotlin.math.abs(context.center.x - nearest.center.x) - desired) < 3f)
            }
        }
    }
    @Test fun contextHighlightFollowsEndInsetOnEitherSide() {
        var leading by mutableStateOf(false)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                BottomPill("Home", {}, {}, {}, motionEnabled = false, orbLeading = leading, orbSelected = true,
                    orb = DockOrb("Search", R.drawable.ic_search, {}, emptyList()))
            }
        }
        for (layout in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            for (isLeading in listOf(false, true)) {
                rule.runOnIdle { direction = layout; leading = isLeading }
                val dock = rule.onNodeWithTag("navigation_surface").fetchSemanticsNode().boundsInRoot
                val highlight = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
                val outerInset = if (isLeading == (layout == LayoutDirection.Ltr)) highlight.left - dock.left else dock.right - highlight.right
                assertTrue("Context highlight should follow the outer circle", kotlin.math.abs(outerInset - (highlight.top - dock.top)) < 2f)
            }
        }
    }
    @Test fun compactDockKeepsEndControlsEvenlyInset() {
        rule.setContent { BottomPill("Settings", {}, {}, {}, motionEnabled = false) }
        val dock = rule.onNodeWithTag("navigation_surface").fetchSemanticsNode().boundsInRoot
        val home = rule.onNodeWithContentDescription("Home").fetchSemanticsNode().boundsInRoot
        val settings = rule.onNodeWithContentDescription("Settings").fetchSemanticsNode().boundsInRoot
        val highlight = rule.onNodeWithTag("navigation_highlight").fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs((home.left - dock.left) - (dock.right - settings.right)) < 2f)
        assertTrue(kotlin.math.abs(highlight.center.x - settings.center.x) < 2f)
        assertTrue("Highlight inset should follow the dock curve", kotlin.math.abs((dock.right - highlight.right) - (highlight.top - dock.top)) < 2f)
        assertTrue(dock.width <= with(rule.density) { 248.dp.toPx() } + 1f)
    }
    @Test fun filterOrbOpensAndOffersContextActions() {
        var action = ""
        rule.setContent {
            BottomPill("Home", onHome = {}, onLibrary = {}, onSettings = {},
                orb = DockOrb("Search and filters", R.drawable.ic_filters, { action = "filters" }, listOf(
                    DockOrbAction("Sort") { action = "Sort" },
                    DockOrbAction("Random wallpapers") { action = "random" },
                    DockOrbAction("Content rating") { action = "Ratings" })))
        }
        rule.onNodeWithContentDescription("Search and filters").performClick()
        rule.runOnIdle { assertEquals("filters", action) }
        rule.onNodeWithContentDescription("Search and filters").performTouchInput { longClick() }
        val menuBounds = listOf("Sort", "Random wallpapers", "Content rating").map {
            rule.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot
        }
        assertTrue(menuBounds[0].center.x < menuBounds[1].center.x)
        assertTrue(menuBounds[2].center.y > menuBounds[1].center.y)
        for (i in menuBounds.indices) for (j in i + 1 until menuBounds.size) assertTrue(!menuBounds[i].overlaps(menuBounds[j]))
        rule.onNodeWithContentDescription("Sort").performClick()
        rule.runOnIdle { assertEquals("Sort", action) }
        rule.onNodeWithContentDescription("Search and filters").performTouchInput { longClick() }
        rule.onNodeWithContentDescription("Random wallpapers").performClick()
        rule.runOnIdle { assertEquals("random", action) }
        rule.onNodeWithContentDescription("Search and filters").performTouchInput { longClick() }
        rule.onNodeWithContentDescription("Content rating").performClick()
        rule.runOnIdle { assertEquals("Ratings", action) }
        rule.onNodeWithContentDescription("Search and filters").performTouchInput { swipeUp() }
        rule.onNodeWithContentDescription("Sort").assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals("Sort", action) }
    }
    @Test fun openOrbClosesItsActionsWithoutRunningPrimaryAction() {
        var primaryClicks = 0
        rule.setContent {
            BottomPill("Home", {}, {}, {}, motionEnabled = false,
                orb = DockOrb("Search and filters", R.drawable.ic_filters, { primaryClicks++ },
                    listOf(DockOrbAction("Sort") {})))
        }
        rule.onNodeWithContentDescription("Search and filters").performTouchInput { longClick() }
        rule.onNodeWithContentDescription("Sort").assertIsDisplayed()
        rule.onNodeWithContentDescription("Close actions").performTouchInput { click() }
        rule.onNodeWithContentDescription("Sort").assertDoesNotExist()
        rule.runOnIdle { assertEquals(0, primaryClicks) }
        rule.onNodeWithContentDescription("Search and filters").performClick()
        rule.runOnIdle { assertEquals(1, primaryClicks) }
    }
    @Test fun libraryOrbRunsItsOwnActions() {
        var action = ""
        rule.setContent {
            BottomPill("Library", onHome = {}, onLibrary = {}, onSettings = {},
                orb = DockOrb("Library options", R.drawable.ic_filters, {}, listOf(
                    DockOrbAction("Show liked") { action = "Liked" },
                    DockOrbAction("Show downloaded") { action = "Downloaded" },
                    DockOrbAction("Refresh downloads") { action = "refresh" }), opensMenuOnTap = true))
        }
        rule.onNodeWithContentDescription("Library options").performClick()
        rule.onNodeWithContentDescription("Refresh downloads").performClick()
        rule.runOnIdle { assertEquals("refresh", action) }
        rule.onNodeWithContentDescription("Library options").performClick()
        rule.onNodeWithContentDescription("Show liked").performClick()
        rule.runOnIdle { assertEquals("Liked", action) }
        rule.onNodeWithContentDescription("Library options").performClick()
        rule.onNodeWithContentDescription("Show downloaded").performClick()
        rule.runOnIdle { assertEquals("Downloaded", action) }
    }
    @Test fun viewerOrbTapOpensActionsAndLongPressDownloads() {
        var downloads = 0
        rule.setContent {
            BottomPill("Home", {}, {}, {}, motionEnabled = false,
                orb = DockOrb("Wallpaper options", R.drawable.ic_filters, {}, listOf(
                    DockOrbAction("Like") {}, DockOrbAction("Download") { downloads++ }, DockOrbAction("Set") {}),
                    opensMenuOnTap = true, longPressLabel = "Download wallpaper", onLongPress = { downloads++ }))
        }
        rule.onNodeWithContentDescription("Wallpaper options").performTouchInput { longClick() }
        rule.runOnIdle { assertEquals(1, downloads) }
        rule.onNodeWithContentDescription("Wallpaper options").performClick()
        rule.onNodeWithContentDescription("Like").assertIsDisplayed()
        rule.onNodeWithContentDescription("Download").performClick()
        rule.runOnIdle { assertEquals(2, downloads) }
    }
    @Test fun disabledOrbActionsCannotBeInvoked() {
        var actionCount = 0
        rule.setContent {
            BottomPill("Library", {}, {}, {}, motionEnabled = false,
                orb = DockOrb("Wallpaper options", R.drawable.ic_filters, {}, listOf(
                    DockOrbAction("Wallpaper downloaded", R.drawable.ic_download, enabled = false) { actionCount++ },
                    DockOrbAction("Set wallpaper", R.drawable.ic_wallpaper) { actionCount += 10 }), opensMenuOnTap = true))
        }
        rule.onNodeWithContentDescription("Wallpaper options").performClick()
        rule.onNodeWithContentDescription("Wallpaper downloaded").assertIsNotEnabled().performTouchInput { click() }
        rule.runOnIdle { assertEquals(0, actionCount) }
        rule.onNodeWithContentDescription("Set wallpaper").performClick()
        rule.runOnIdle { assertEquals(10, actionCount) }
    }
    @Test fun libraryRefreshOrbActsDirectlyWithoutAnEmptyMenu() {
        var refreshes = 0
        rule.setContent {
            BottomPill("Library", {}, {}, {}, motionEnabled = false,
                orb = DockOrb("Refresh downloads", R.drawable.ic_refresh, { refreshes++ }, emptyList()))
        }
        rule.onNodeWithContentDescription("Refresh downloads").performClick()
        rule.runOnIdle { assertEquals(1, refreshes) }
        rule.onNodeWithContentDescription("Refresh downloads").performTouchInput { longClick() }
        rule.onNodeWithContentDescription("Close actions").assertDoesNotExist()
        rule.runOnIdle { refreshes = 0 }
        rule.onNodeWithContentDescription("Refresh downloads").performClick()
        rule.runOnIdle { assertEquals(1, refreshes) }
    }
    @Test fun radialActionsRemainSeparateAndBackDismissesThem() {
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                BottomPill("Library", {}, {}, {}, modifier = Modifier.align(Alignment.BottomCenter),
                    orb = DockOrb("Refresh library", R.drawable.ic_refresh, {},
                        (1..5).map { number -> DockOrbAction("Action $number") {} }))
            }
        }
        rule.onNodeWithContentDescription("Refresh library").performTouchInput { longClick() }
        val bounds = (1..4).map { rule.onNodeWithContentDescription("Action $it").assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
        rule.onNodeWithContentDescription("Action 5").assertDoesNotExist()
        for (i in bounds.indices) for (j in i + 1 until bounds.size) assertTrue(!bounds[i].overlaps(bounds[j]))
        val windowBounds = (1..4).map { rule.onNodeWithContentDescription("Action $it").fetchSemanticsNode().boundsInWindow }
        val popupCenter = with(rule.density) { 112.dp.toPx() }
        val orbCenterY = with(rule.density) { 104.dp.toPx() }
        assertTrue(windowBounds.first().center.x < popupCenter)
        assertTrue(windowBounds.drop(1).all { it.center.x > popupCenter })
        assertTrue(windowBounds.take(3).all { it.center.y < orbCenterY })
        assertTrue(windowBounds.last().center.y > orbCenterY)
        val radius = with(rule.density) { 80.dp.toPx() }
        windowBounds.forEach {
            val dx = it.center.x - popupCenter
            val dy = it.center.y - orbCenterY
            assertTrue(kotlin.math.abs(kotlin.math.sqrt(dx * dx + dy * dy) - radius) < 3f)
        }
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription("Action 1").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithContentDescription("Action 1").assertDoesNotExist()
    }
    @Test fun twoRadialActionsRemainAboveTheDockOnEitherSide() {
        var orbOnLeft by mutableStateOf(false)
        rule.setContent {
            RadialOrbMenu(listOf(DockOrbAction("Select items") {}, DockOrbAction("Refresh downloads") {}),
                orbOnLeft = orbOnLeft, expanded = true, motionEnabled = false, onDismiss = {})
        }
        for (left in listOf(false, true)) {
            rule.runOnIdle { orbOnLeft = left }
            val select = rule.onNodeWithContentDescription("Select items").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            val refresh = rule.onNodeWithContentDescription("Refresh downloads").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            val dockTop = with(rule.density) { 104.dp.toPx() }
            assertTrue(!select.overlaps(refresh))
            assertTrue(select.bottom < dockTop && refresh.bottom < dockTop)
            assertTrue(kotlin.math.abs(select.center.y - refresh.center.y) < 1f)
        }
    }
    @Test fun radialPopupCentersOnAnchorAndStaysOnScreen() {
        val window = IntSize(1000, 1800)
        val popup = IntSize(400, 416)
        val centered = radialMenuPosition(IntRect(680, 1500, 728, 1548), window, popup, 24)
        assertEquals(704, centered.x + popup.width / 2)
        assertEquals(600, radialMenuPosition(IntRect(960, 1500, 1000, 1548), window, popup, 24).x)
        assertEquals(0, radialMenuPosition(IntRect(0, 1500, 40, 1548), window, popup, 24).x)
    }
    @Test fun radialDropTravelsOutAndReturns() {
        var expanded by mutableStateOf(false)
        rule.setContent {
            RadialOrbMenu(listOf(DockOrbAction("Animated action") {}), orbOnLeft = false,
                expanded = expanded, motionEnabled = true, onDismiss = {})
        }
        fun center() = rule.onNodeWithContentDescription("Animated action").fetchSemanticsNode().boundsInRoot.center
        fun distance(a: androidx.compose.ui.geometry.Offset, b: androidx.compose.ui.geometry.Offset) = kotlin.math.hypot(a.x - b.x, a.y - b.y)
        val origin = center()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { expanded = true }
        rule.mainClock.advanceTimeBy(160)
        val outward = center()
        rule.mainClock.advanceTimeBy(400)
        val settled = center()
        assertTrue(distance(origin, outward) > 1f)
        assertTrue(distance(origin, outward) < distance(origin, settled))
        rule.runOnIdle { expanded = false }
        rule.mainClock.advanceTimeBy(160)
        val returning = center()
        rule.mainClock.advanceTimeBy(400)
        assertTrue(distance(origin, returning) < distance(origin, settled))
        assertTrue(distance(origin, center()) < 3f)
        rule.mainClock.autoAdvance = true
    }
    @Test fun radialDropSkipsAnimationWhenMotionIsDisabled() {
        var expanded by mutableStateOf(false)
        rule.setContent {
            RadialOrbMenu(listOf(DockOrbAction("Static action") {}), orbOnLeft = false,
                expanded = expanded, motionEnabled = false, onDismiss = {})
        }
        fun center() = rule.onNodeWithContentDescription("Static action").fetchSemanticsNode().boundsInRoot.center
        val origin = center()
        rule.runOnIdle { expanded = true }
        val settled = center()
        assertTrue(kotlin.math.hypot(settled.x - origin.x, settled.y - origin.y) > 1f)
        rule.runOnIdle { expanded = false }
        assertTrue(kotlin.math.hypot(center().x - origin.x, center().y - origin.y) < 3f)
    }
    @Test fun homeMenuRemainsCloseToItsOrbOnScreen() {
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                BottomPill("Home", {}, {}, {}, modifier = Modifier.align(Alignment.BottomCenter),
                    orb = DockOrb("Search and filters", R.drawable.ic_filters, {}, listOf(
                        DockOrbAction("Sort") {}, DockOrbAction("Random") {}, DockOrbAction("Rating") {})))
            }
        }
        val orb = rule.onNodeWithContentDescription("Search and filters").fetchSemanticsNode()
        val orbTop = orb.layoutInfo.coordinates.positionOnScreen()
        rule.onNodeWithContentDescription("Search and filters").performTouchInput { longClick() }
        val action = rule.onNodeWithContentDescription("Sort").fetchSemanticsNode()
        val actionTop = action.layoutInfo.coordinates.positionOnScreen()
        val maxGap = with(rule.density) { 100.dp.toPx() }
        assertTrue("orb=$orbTop action=$actionTop", orbTop.y - actionTop.y <= maxGap)
        val radius = with(rule.density) { 80.dp.toPx() }
        listOf("Sort", "Random", "Rating").forEach { label ->
            val top = rule.onNodeWithContentDescription(label).fetchSemanticsNode().layoutInfo.coordinates.positionOnScreen()
            val distance = kotlin.math.hypot(top.x - orbTop.x, top.y - orbTop.y)
            assertTrue("$label is $distance from the orb; expected $radius", kotlin.math.abs(distance - radius) < 4f)
        }
    }
    @Test fun orbPositionFollowsPreferenceAndLayoutDirection() {
        var leading by mutableStateOf(false)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                BottomPill("Home", {}, {}, {}, orbLeading = leading,
                    orb = DockOrb("Search and filters", R.drawable.ic_filters, {}, emptyList()))
            }
        }
        fun orbIsLeft() = rule.onNodeWithContentDescription("Search and filters").fetchSemanticsNode().boundsInRoot.center.x <
            rule.onNodeWithContentDescription("Home").fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(!orbIsLeft())
        rule.runOnIdle { leading = true }
        rule.waitForIdle()
        assertTrue(orbIsLeft())
        rule.runOnIdle { direction = LayoutDirection.Rtl }
        rule.waitForIdle()
        assertTrue(!orbIsLeft())
    }
    @Test fun dockCentersWhenOrbIsRemovedAndReturns() {
        var showOrb by mutableStateOf(true)
        rule.setContent {
            BottomPill("Home", {}, {}, {}, motionEnabled = false, orb = if (showOrb) DockOrb("Search and filters", R.drawable.ic_filters, {}, emptyList()) else null)
        }
        fun center() = (rule.onNodeWithContentDescription("Home").fetchSemanticsNode().boundsInRoot.center.x +
            rule.onNodeWithContentDescription("Settings").fetchSemanticsNode().boundsInRoot.center.x) / 2f
        val before = center()
        rule.runOnIdle { showOrb = false }
        val after = center()
        val screenCenter = rule.onRoot().fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(kotlin.math.abs(after - screenCenter) < 2f)
        assertTrue(after > before)
        rule.runOnIdle { showOrb = true }
        assertTrue(kotlin.math.abs(before - center()) < 2f)
    }
    @Test fun dockMovesGraduallyInBothDirections() {
        var showOrb by mutableStateOf(true)
        rule.setContent {
            BottomPill("Home", {}, {}, {}, orb = if (showOrb) DockOrb("Search and filters", R.drawable.ic_filters, {}, emptyList()) else null)
        }
        fun center() = (rule.onNodeWithContentDescription("Home").fetchSemanticsNode().boundsInRoot.center.x +
            rule.onNodeWithContentDescription("Settings").fetchSemanticsNode().boundsInRoot.center.x) / 2f
        val withOrb = center()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { showOrb = false }
        rule.mainClock.advanceTimeBy(120)
        val midwayOut = center()
        rule.mainClock.advanceTimeBy(300)
        val withoutOrb = center()
        assertTrue(midwayOut > withOrb && midwayOut < withoutOrb)
        rule.runOnIdle { showOrb = true }
        rule.mainClock.advanceTimeBy(120)
        val midwayIn = center()
        rule.mainClock.advanceTimeBy(300)
        val restored = center()
        assertTrue(midwayIn < withoutOrb && midwayIn > restored)
        assertTrue(kotlin.math.abs(restored - withOrb) < 2f)
        rule.mainClock.autoAdvance = true
    }
}
