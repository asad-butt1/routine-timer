package com.asad.routines.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.asad.routines.data.AccessCode
import com.asad.routines.data.Engine
import com.asad.routines.data.FREE_ROUTINE_LIMIT
import com.asad.routines.data.Routine
import com.asad.routines.data.RunState
import com.asad.routines.data.Templates
import com.asad.routines.service.Billing
import com.asad.routines.service.Reminders
import com.asad.routines.service.RoutinesWidget
import com.asad.routines.service.Runner
import com.asad.routines.storage.Store
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

private const val PRIVACY_URL = "https://github.com/asad-butt1/routine-timer/blob/main/PRIVACY.md"

private sealed interface Screen {
    data object Onboarding : Screen
    data object Home : Screen
    data object Pick : Screen
    /** [back] is where "back" returns to, e.g. a routine being edited. */
    data class Premium(val back: Screen? = null) : Screen
    data class Edit(val draft: Routine, val isNew: Boolean) : Screen
    data object Run : Screen
    data class Done(val routine: Routine, val tookMs: Long) : Screen
}

class MainActivity : ComponentActivity() {
    /** The latest intent from a reminder or the widget, until the app has acted on it. */
    private val pendingIntent = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Runner.restore(this)
        if (savedInstanceState == null) pendingIntent.value = intent
        setContent {
            RoutinesTheme {
                Box(Modifier.fillMaxSize().background(Palette.Cream)) {
                    App(pendingIntent.value, onIntentHandled = { pendingIntent.value = null })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntent.value = intent
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun App(incoming: Intent?, onIntentHandled: () -> Unit) {
    val context = LocalContext.current
    val store = remember { Store.get(context) }
    val premium by store.premiumState.collectAsState()
    val prices by Billing.prices.collectAsState()
    var premiumNote by remember { mutableStateOf<String?>(null) }

    // Read before the routines, because reading those creates the default one.
    val firstOpen = remember { !store.onboarded }
    var routines by remember { mutableStateOf(if (firstOpen) emptyList() else store.routines()) }
    var completions by remember { mutableStateOf(store.completions()) }
    var run by remember { mutableStateOf(store.run()) }
    var screen by remember {
        mutableStateOf<Screen>(
            when {
                firstOpen -> Screen.Onboarding
                run != null -> Screen.Run
                else -> Screen.Home
            }
        )
    }
    var alertProblem by remember { mutableStateOf(AlertProblem.None) }

    fun refreshAlerts() {
        alertProblem = when {
            Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED -> AlertProblem.Notifications
            !Runner.canAlertOnTime(context) -> AlertProblem.OnTime
            else -> AlertProblem.None
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshAlerts()
    }

    // Re-check permissions and the running routine whenever the app comes back to the front.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshAlerts()
                Billing.refresh(context)
                run = store.run()
                if (run != null && screen == Screen.Home) screen = Screen.Run
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    // Ask for notifications once. The intro asks by itself, unless it was skipped.
    val inIntro = screen == Screen.Onboarding
    LaunchedEffect(inIntro) {
        if (!inIntro && Build.VERSION.SDK_INT >= 33 && !store.askedNotifications) {
            store.askedNotifications = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun fixAlerts() {
        if (alertProblem == AlertProblem.Notifications) {
            if (Build.VERSION.SDK_INT >= 33) {
                // If they said no before, Android won't ask again, so open the app's settings instead.
                val activity = context as? ComponentActivity
                if (activity != null && !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                } else {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else if (Build.VERSION.SDK_INT >= 31) {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
            )
        }
    }

    fun goHome() {
        routines = store.routines()
        completions = store.completions()
        screen = Screen.Home
        RoutinesWidget.refresh(context)
    }

    fun openPremium(back: Screen? = null) {
        premiumNote = null
        screen = Screen.Premium(back)
    }

    // A tap on a reminder or the widget: start that routine (or show the one already running).
    LaunchedEffect(incoming) {
        val i = incoming ?: return@LaunchedEffect
        val startId = i.getStringExtra(Reminders.EXTRA_ROUTINE)
        when {
            startId != null -> {
                val current = store.run()
                val routine = store.routine(startId)
                if (current == null && routine != null && routine.steps.isNotEmpty()) {
                    run = Runner.start(context, routine)
                    screen = Screen.Run
                } else if (current != null) {
                    run = current
                    screen = Screen.Run
                }
            }
            i.getBooleanExtra(RoutinesWidget.EXTRA_OPEN_PREMIUM, false) -> openPremium()
        }
        onIntentHandled()
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = { screenChange() },
        // Typing in the editor changes the draft, not the screen, so it must not animate.
        contentKey = { it::class },
        label = "screen",
    ) { s ->
        val leaving = transition.targetState == EnterExitState.PostExit
        Box(Modifier.fillMaxSize().ignoreTouches(leaving)) {
            when (s) {
                Screen.Onboarding -> OnboardingScreen(
                    templates = Templates.all,
                    needsAlertPermission = alertProblem == AlertProblem.Notifications,
                    onSkip = {
                        store.onboarded = true
                        goHome()
                    },
                    onFinish = { template, turnOnAlerts ->
                        store.startWith(template)
                        store.onboarded = true
                        // They have answered now. The home screen still offers alerts if they said no.
                        store.askedNotifications = true
                        goHome()
                        if (turnOnAlerts && Build.VERSION.SDK_INT >= 33) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )

                Screen.Home -> {
                    val today = LocalDate.now().toEpochDay()
                    val atLimit = !premium && routines.size >= FREE_ROUTINE_LIMIT
                    HomeContent(
                        greeting = greeting(LocalTime.now().hour),
                        routines = routines,
                        doneToday = completions.filter { it.day == today }.map { it.routineId }.toSet(),
                        streak = Engine.streak(completions, today),
                        atFreeLimit = atLimit,
                        alertProblem = alertProblem,
                        onFixAlerts = ::fixAlerts,
                        onStart = { r ->
                            run = Runner.start(context, r)
                            screen = Screen.Run
                        },
                        onEdit = { r -> screen = Screen.Edit(r, isNew = false) },
                        onAdd = { if (atLimit) openPremium() else screen = Screen.Pick },
                        isPremium = premium,
                        onPremium = { openPremium() },
                        onPrivacy = {
                            // runCatching: a phone without any browser can't open the page.
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
                        },
                    )
                }

                Screen.Pick -> {
                    BackHandler { goHome() }
                    PickTemplateContent(
                        templates = Templates.all,
                        onPick = { t -> screen = Screen.Edit(store.copyOf(t), isNew = true) },
                        onBlank = { screen = Screen.Edit(store.copyOf(Templates.blank), isNew = true) },
                        onBack = ::goHome,
                    )
                }

                is Screen.Premium -> {
                    val back: () -> Unit = {
                        val b = s.back
                        if (b != null) screen = b else goHome()
                    }
                    BackHandler { back() }
                    PremiumContent(
                        prices = prices,
                        isPremium = premium,
                        note = premiumNote,
                        onBuy = { yearly ->
                            val activity = context as? Activity
                            if (activity == null || !Billing.buy(activity, yearly)) {
                                premiumNote = "Premium isn't available right now. Check your internet and try again."
                                Billing.refresh(context)
                            }
                        },
                        onRestore = {
                            premiumNote = null
                            Billing.restore(context) { found ->
                                premiumNote = when (found) {
                                    true -> "Premium restored. Enjoy!"
                                    false -> "No Premium found on this Google account."
                                    null -> "Couldn't reach Google Play. Try again in a moment."
                                }
                            }
                        },
                        onCode = { code ->
                            if (AccessCode.isValid(code)) {
                                store.unlockWithCode()
                                Reminders.scheduleAll(context)
                                RoutinesWidget.refresh(context)
                                premiumNote = "Code accepted. Premium is open."
                            } else {
                                premiumNote = "That code didn't work. Check it and try again."
                            }
                        },
                        onBack = back,
                    )
                }

                is Screen.Edit -> {
                    BackHandler { goHome() }
                    EditContent(
                        draft = s.draft,
                        isNew = s.isNew,
                        onChange = { screen = s.copy(draft = it) },
                        onSave = {
                            val saved = s.draft.copy(name = s.draft.name.trim(), steps = s.draft.steps.map { it.copy(title = it.title.trim()) })
                            store.save(saved)
                            Reminders.schedule(context, saved)
                            goHome()
                        },
                        onDelete = {
                            Reminders.cancel(context, s.draft.id)
                            if (run?.routineId == s.draft.id) Runner.stop(context)
                            store.delete(s.draft.id)
                            run = store.run()
                            goHome()
                        },
                        onBack = ::goHome,
                        isPremium = premium,
                        onNeedPremium = { openPremium(back = s) },
                    )
                }

                Screen.Run -> {
                    // While this screen fades out the run is already over, so keep showing the last one.
                    val last = remember { arrayOf(run) }
                    if (run != null) last[0] = run
                    val stillHere = screen == Screen.Run
                    val current = if (stillHere) run else last[0]
                    val routine = current?.let { store.routine(it.routineId) }
                    if (current == null || routine == null || current.stepIndex > routine.steps.lastIndex) {
                        if (stillHere) LaunchedEffect(Unit) { Runner.stop(context); run = null; goHome() }
                    } else {
                        RunScreen(
                            routine = routine,
                            run = current,
                            onRunChange = { run = it },
                            onFinished = { tookMs ->
                                run = null
                                completions = store.completions()
                                screen = Screen.Done(routine, tookMs)
                            },
                            onStopped = { run = null; goHome() },
                        )
                    }
                }

                is Screen.Done -> {
                    BackHandler { goHome() }
                    // After the 3rd finished routine, ask Google Play to show its review box (once ever;
                    // Play may still skip it).
                    LaunchedEffect(Unit) {
                        if (!store.reviewAsked && store.completions().size >= 3) {
                            (context as? Activity)?.let { activity ->
                                delay(1500)
                                store.reviewAsked = true
                                ReviewPrompt.show(activity)
                            }
                        }
                    }
                    DoneContent(
                        routine = s.routine,
                        tookMs = s.tookMs,
                        streak = Engine.streak(completions, LocalDate.now().toEpochDay()),
                        onHome = ::goHome,
                    )
                }
            }
        }
    }
}

/** Wires the running screen to the clock, the alarms and the "keep screen on" setting. */
@Composable
private fun RunScreen(
    routine: Routine,
    run: RunState,
    onRunChange: (RunState) -> Unit,
    onFinished: (Long) -> Unit,
    onStopped: () -> Unit,
) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmingStop by remember { mutableStateOf(false) }

    // Tick a few times a second so the timer moves smoothly.
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }

    // Keep the screen on while a routine runs, so the timer stays visible.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // If on-time alarms aren't allowed, beep here when time's up (the alarm might come late).
    val over = Engine.isOverTime(run, now) && !run.isPaused
    LaunchedEffect(over, run.stepIndex) {
        if (over && !Runner.canAlertOnTime(context)) {
            runCatching {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
                delay(800)
                tone.release()
            }
        }
    }

    val time = LocalTime.now()
    RunContent(
        routine = routine,
        run = run,
        now = now,
        nowMinuteOfDay = time.hour * 60 + time.minute,
        confirmingStop = confirmingStop,
        onDone = {
            val next = Runner.done(context, routine, run)
            if (next == null) onFinished(System.currentTimeMillis() - run.startedAt) else onRunChange(next)
        },
        onAddMinute = { onRunChange(Runner.addMinute(context, routine, run)) },
        onPauseToggle = {
            onRunChange(if (run.isPaused) Runner.resume(context, routine, run) else Runner.pause(context, routine, run))
        },
        onAskStop = { confirmingStop = true },
        onStop = { confirmingStop = false; Runner.stop(context); onStopped() },
        onCancelStop = { confirmingStop = false },
    )
}

private fun greeting(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Hello"
}
