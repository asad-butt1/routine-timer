package com.asad.routines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.Snapshot
import app.cash.paparazzi.SnapshotHandler
import com.android.resources.ScreenOrientation
import com.asad.routines.data.Engine
import com.asad.routines.data.Templates
import com.asad.routines.service.PremiumPrices
import com.asad.routines.ui.AlertProblem
import com.asad.routines.ui.DoneContent
import com.asad.routines.ui.EditContent
import com.asad.routines.ui.HomeContent
import com.asad.routines.ui.Palette
import com.asad.routines.ui.PickTemplateContent
import com.asad.routines.ui.PremiumContent
import com.asad.routines.ui.RoutinesTheme
import com.asad.routines.ui.RunContent
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

/**
 * Writes full-resolution PNGs (Paparazzi's normal output is scaled down).
 * Uses reflection because java.awt isn't on the Android unit-test compile classpath.
 */
private class FullResHandler(private val dir: File) : SnapshotHandler {
    override fun newFrameHandler(snapshot: Snapshot, frameCount: Int, fps: Int): SnapshotHandler.FrameHandler {
        val out = File(dir, "${snapshot.name}.png")
        return Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(SnapshotHandler.FrameHandler::class.java),
        ) { _, method, args ->
            if (method.name == "handle") {
                dir.mkdirs()
                Class.forName("javax.imageio.ImageIO")
                    .getMethod("write", Class.forName("java.awt.image.RenderedImage"), String::class.java, File::class.java)
                    .invoke(null, args[0], "png", out)
            }
            null
        } as SnapshotHandler.FrameHandler
    }
    override fun close() = Unit
}

/**
 * Play Store screenshots. Output: tiles in app/build/store-shots (each screen is 4 strips of
 * 1000 x 542 px; stitch them top to bottom for a 1000 x 2168 image).
 */
private const val TILE = 542
private const val TILES = 4

class StoreShotsTest {
    @get:Rule
    val paparazzi = Paparazzi(
        // Paparazzi shrinks any image bigger than 1000px, so each screen is rendered in strips.
        deviceConfig = DeviceConfig.PIXEL_5.copy(screenWidth = 1000, screenHeight = TILE, orientation = ScreenOrientation.LANDSCAPE),
        showSystemUi = false,
        snapshotHandler = FullResHandler(File("build/store-shots")),
    )

    private val morning = Templates.all[0].copy(finishBy = 8 * 60, remindAt = 7 * 60, remindDays = setOf(1, 2, 3, 4, 5))
    private val bedtime = Templates.all[1]
    private val start = 1_762_700_000_000L

    private fun shot(name: String, content: @Composable () -> Unit) {
        for (k in 0 until TILES) {
            paparazzi.snapshot("${name}__$k") {
                val tileDp = with(LocalDensity.current) { TILE.toDp() }
                RoutinesTheme {
                    Box(
                        Modifier
                            .wrapContentHeight(align = Alignment.Top, unbounded = true)
                            .requiredHeight(tileDp * TILES)
                            .offset(y = -tileDp * k)
                            .background(Palette.Cream)
                    ) { content() }
                }
            }
        }
    }

    @Test fun running() = shot("store_1_running") {
        val run = Engine.start(morning, start).let { Engine.next(morning, it, start + 2 * Engine.MINUTE)!! }
        RunContent(
            routine = morning, run = run, now = run.stepEndsAt - 1 * Engine.MINUTE - 12_000,
            nowMinuteOfDay = 7 * 60 + 31, confirmingStop = false,
            onDone = {}, onAddMinute = {}, onPauseToggle = {}, onAskStop = {}, onStop = {}, onCancelStop = {},
        )
    }

    @Test fun home() = shot("store_2_home") {
        HomeContent(
            greeting = "Good morning", routines = listOf(morning, bedtime), doneToday = setOf(bedtime.id),
            streak = 6, atFreeLimit = false, alertProblem = AlertProblem.None,
            onFixAlerts = {}, onStart = {}, onEdit = {}, onAdd = {}, isPremium = true,
        )
    }

    @Test fun timesUp() = shot("store_3_times_up") {
        val run = Engine.start(morning, start)
        RunContent(
            routine = morning, run = run, now = run.stepEndsAt + 42_000,
            nowMinuteOfDay = 7 * 60 + 40, confirmingStop = false,
            onDone = {}, onAddMinute = {}, onPauseToggle = {}, onAskStop = {}, onStop = {}, onCancelStop = {},
        )
    }

    @Test fun edit() = shot("store_4_edit") {
        EditContent(draft = morning, isNew = false, onChange = {}, onSave = {}, onDelete = {}, onBack = {}, isPremium = true)
    }

    @Test fun done() = shot("store_5_done") {
        DoneContent(routine = morning, tookMs = 29 * Engine.MINUTE, streak = 7, onHome = {}, still = 0.3f)
    }

    @Test fun pick() = shot("store_6_templates") {
        PickTemplateContent(templates = Templates.all, onPick = {}, onBlank = {}, onBack = {})
    }

    @Test fun premium() = shot("store_7_premium") {
        PremiumContent(
            prices = PremiumPrices(monthly = "$2.99", yearly = "$14.99", monthlyTrialDays = 0, yearlyTrialDays = 0),
            isPremium = false, note = null, onBuy = {}, onRestore = {}, onCode = {}, onBack = {},
        )
    }
}
