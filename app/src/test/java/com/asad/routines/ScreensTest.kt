package com.asad.routines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.asad.routines.data.Engine
import com.asad.routines.data.Templates
import com.asad.routines.ui.AlertProblem
import com.asad.routines.ui.DoneContent
import com.asad.routines.ui.EditContent
import com.asad.routines.ui.HomeContent
import com.asad.routines.ui.OnboardingContent
import com.asad.routines.ui.Palette
import com.asad.routines.ui.PickTemplateContent
import com.asad.routines.ui.PremiumContent
import com.asad.routines.ui.RoutinesTheme
import com.asad.routines.ui.RunContent
import com.asad.routines.service.PremiumPrices
import org.junit.Rule
import org.junit.Test

/**
 * Renders every screen to a PNG so the design can be checked without a phone.
 * Run: ./gradlew :app:recordPaparazziDebug  → images in app/src/test/snapshots/images
 */
class ScreensTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, showSystemUi = false)

    private val morning = Templates.all[0].copy(finishBy = 8 * 60)
    private val bedtime = Templates.all[1]

    private fun shot(name: String, content: @Composable () -> Unit) {
        paparazzi.snapshot(name) {
            RoutinesTheme {
                Box(Modifier.fillMaxSize().background(Palette.Cream)) { content() }
            }
        }
    }

    private fun intro(page: Int, picked: Int = 0) = shot("0_intro_${page + 1}") {
        OnboardingContent(
            page = page, templates = Templates.all, picked = Templates.all[picked], needsAlertPermission = true,
            onPick = {}, onNext = {}, onSkip = {}, onFinish = {},
        )
    }

    @Test fun introWhat() = intro(0)
    @Test fun introRoutine() = intro(1, picked = 1)
    @Test fun introAlerts() = intro(2)

    @Test fun home() = shot("1_home") {
        HomeContent(
            greeting = "Good morning",
            routines = listOf(morning, bedtime),
            doneToday = setOf(bedtime.id),
            streak = 4,
            atFreeLimit = true,
            alertProblem = AlertProblem.None,
            onFixAlerts = {}, onStart = {}, onEdit = {}, onAdd = {},
        )
    }

    @Test fun homeAlertBanner() = shot("1b_home_alerts_off") {
        HomeContent(
            greeting = "Good evening",
            routines = listOf(Templates.all[0]),
            doneToday = emptySet(),
            streak = 0,
            atFreeLimit = false,
            alertProblem = AlertProblem.Notifications,
            onFixAlerts = {}, onStart = {}, onEdit = {}, onAdd = {},
        )
    }

    @Test fun pick() = shot("2_new_routine") {
        PickTemplateContent(templates = Templates.all, onPick = {}, onBlank = {}, onBack = {})
    }

    @Test fun edit() = shot("3_edit") {
        EditContent(draft = morning, isNew = false, onChange = {}, onSave = {}, onDelete = {}, onBack = {})
    }

    private val start = 1_762_700_000_000L

    @Test fun running() = shot("4_running") {
        val run = Engine.start(morning, start).let { Engine.next(morning, it, start + 2 * Engine.MINUTE)!! }
        RunContent(
            routine = morning, run = run, now = run.stepEndsAt - 1 * Engine.MINUTE - 12_000,
            nowMinuteOfDay = 7 * 60 + 31, confirmingStop = false,
            onDone = {}, onAddMinute = {}, onPauseToggle = {}, onAskStop = {}, onStop = {}, onCancelStop = {},
        )
    }

    @Test fun runningBehind() = shot("4b_running_behind") {
        val run = Engine.start(morning, start)
        RunContent(
            routine = morning, run = run, now = start + 50_000,
            nowMinuteOfDay = 7 * 60 + 52, confirmingStop = false,
            onDone = {}, onAddMinute = {}, onPauseToggle = {}, onAskStop = {}, onStop = {}, onCancelStop = {},
        )
    }

    @Test fun timesUp() = shot("5_times_up") {
        val run = Engine.start(morning, start)
        RunContent(
            routine = morning, run = run, now = run.stepEndsAt + 42_000,
            nowMinuteOfDay = 7 * 60 + 40, confirmingStop = false,
            onDone = {}, onAddMinute = {}, onPauseToggle = {}, onAskStop = {}, onStop = {}, onCancelStop = {},
        )
    }

    @Test fun paused() = shot("5b_paused") {
        val run = Engine.next(bedtime, Engine.start(bedtime, start), start)!!
            .let { Engine.pause(it, start + 3 * Engine.MINUTE) }
        RunContent(
            routine = bedtime, run = run, now = start + 3 * Engine.MINUTE,
            nowMinuteOfDay = 22 * 60, confirmingStop = false,
            onDone = {}, onAddMinute = {}, onPauseToggle = {}, onAskStop = {}, onStop = {}, onCancelStop = {},
        )
    }

    @Test fun done() = shot("6_done") {
        DoneContent(routine = morning, tookMs = 31 * Engine.MINUTE, streak = 5, onHome = {}, still = 0.3f)
    }

    @Test fun premium() = shot("7_premium") {
        PremiumContent(
            prices = PremiumPrices(monthly = "$2.99", yearly = "$14.99", monthlyTrialDays = 0, yearlyTrialDays = 0),
            isPremium = false, note = null, onBuy = {}, onRestore = {}, onCode = {}, onBack = {},
        )
    }

    @Test fun premiumActive() = shot("7b_premium_active") {
        PremiumContent(prices = null, isPremium = true, note = null, onBuy = {}, onRestore = {}, onCode = {}, onBack = {})
    }

    @Test fun editWithReminder() = shot("3b_edit_reminder") {
        EditContent(
            draft = morning.copy(remindAt = 7 * 60, remindDays = setOf(1, 2, 3, 4, 5)),
            isNew = false, onChange = {}, onSave = {}, onDelete = {}, onBack = {}, isPremium = true,
        )
    }
}
