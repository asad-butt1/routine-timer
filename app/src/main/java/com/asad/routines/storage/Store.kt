package com.asad.routines.storage

import android.content.Context
import com.asad.routines.data.ALL_DAYS
import com.asad.routines.data.Completion
import com.asad.routines.data.Routine
import com.asad.routines.data.RunState
import com.asad.routines.data.Step
import com.asad.routines.data.Templates
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/** Saves routines, history and the running routine on the phone. Nothing leaves the device. */
class Store private constructor(private val prefs: SharedPreferences) {

    companion object {
        @Volatile private var instance: Store? = null
        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(
                context.applicationContext.getSharedPreferences("routines", Context.MODE_PRIVATE)
            ).also { instance = it }
        }

        fun newId(): String = UUID.randomUUID().toString()
    }

    // ---- Routines ----

    fun routines(): List<Routine> {
        if (!prefs.contains("routines")) {
            // First launch: start with a morning routine so the app isn't empty.
            val first = copyOf(Templates.all.first())
            saveRoutines(listOf(first))
            return listOf(first)
        }
        val arr = JSONArray(prefs.getString("routines", "[]"))
        return (0 until arr.length()).map { routineFrom(arr.getJSONObject(it)) }
    }

    /** The routine picked in the intro becomes the first one, instead of the default. */
    fun startWith(template: Routine) = saveRoutines(listOf(copyOf(template)))

    fun routine(id: String): Routine? = routines().firstOrNull { it.id == id }

    /** Adds the routine, or replaces the one with the same id. */
    fun save(routine: Routine) {
        val list = routines().toMutableList()
        val i = list.indexOfFirst { it.id == routine.id }
        if (i >= 0) list[i] = routine else list.add(routine)
        saveRoutines(list)
    }

    fun delete(id: String) {
        saveRoutines(routines().filterNot { it.id == id })
        if (run()?.routineId == id) setRun(null)
    }

    /** A fresh copy of a template, with its own ids. */
    fun copyOf(template: Routine): Routine =
        template.copy(id = newId(), steps = template.steps.map { it.copy(id = newId()) })

    private fun saveRoutines(list: List<Routine>) {
        val arr = JSONArray()
        list.forEach { arr.put(routineJson(it)) }
        prefs.edit().putString("routines", arr.toString()).apply()
    }

    // ---- Running routine ----

    fun run(): RunState? {
        val raw = prefs.getString("run", null) ?: return null
        val o = JSONObject(raw)
        return RunState(
            routineId = o.getString("routineId"),
            stepIndex = o.getInt("stepIndex"),
            startedAt = o.getLong("startedAt"),
            stepEndsAt = o.getLong("stepEndsAt"),
            pausedLeftMs = if (o.has("pausedLeftMs")) o.getLong("pausedLeftMs") else null,
        )
    }

    fun setRun(run: RunState?) {
        if (run == null) {
            prefs.edit().remove("run").apply()
            return
        }
        val o = JSONObject()
            .put("routineId", run.routineId)
            .put("stepIndex", run.stepIndex)
            .put("startedAt", run.startedAt)
            .put("stepEndsAt", run.stepEndsAt)
        run.pausedLeftMs?.let { o.put("pausedLeftMs", it) }
        prefs.edit().putString("run", o.toString()).apply()
    }

    // ---- History ----

    fun completions(): List<Completion> {
        val arr = JSONArray(prefs.getString("completions", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Completion(o.getString("routineId"), o.getLong("day"), o.getLong("at"), o.getLong("tookMs"))
        }
    }

    fun addCompletion(c: Completion) {
        // Keep the last 400 so the saved data stays small.
        val list = (completions() + c).takeLast(400)
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("routineId", it.routineId).put("day", it.day)
                    .put("at", it.at).put("tookMs", it.tookMs)
            )
        }
        prefs.edit().putString("completions", arr.toString()).apply()
    }

    // ---- Settings ----

    private val _premium = MutableStateFlow(prefs.getBoolean("premium", false) || prefs.getBoolean("codeAccess", false))

    /** Whether Premium is active: confirmed by Google Play, or opened with an access code. */
    val premiumState: StateFlow<Boolean> = _premium

    var premium: Boolean
        get() = _premium.value
        set(v) {
            _premium.value = v || prefs.getBoolean("codeAccess", false)
            prefs.edit().putBoolean("premium", v).apply()
        }

    /** Opens Premium after a valid access code. Google Play checks don't undo it. */
    fun unlockWithCode() {
        prefs.edit().putBoolean("codeAccess", true).apply()
        _premium.value = true
    }

    var reviewAsked: Boolean
        get() = prefs.getBoolean("reviewAsked", false)
        set(v) = prefs.edit().putBoolean("reviewAsked", v).apply()

    /** Whether the intro has been seen. People who already used an earlier version don't get it. */
    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false) || prefs.contains("routines")
        set(v) = prefs.edit().putBoolean("onboarded", v).apply()

    var askedNotifications: Boolean
        get() = prefs.getBoolean("askedNotifications", false)
        set(v) = prefs.edit().putBoolean("askedNotifications", v).apply()

    // ---- JSON ----

    private fun routineJson(r: Routine): JSONObject {
        val steps = JSONArray()
        r.steps.forEach {
            steps.put(
                JSONObject().put("id", it.id).put("title", it.title)
                    .put("emoji", it.emoji).put("minutes", it.minutes)
            )
        }
        val o = JSONObject().put("id", r.id).put("name", r.name).put("emoji", r.emoji).put("steps", steps)
        r.finishBy?.let { o.put("finishBy", it) }
        r.remindAt?.let { o.put("remindAt", it) }
        o.put("remindDays", JSONArray(r.remindDays.sorted()))
        return o
    }

    private fun routineFrom(o: JSONObject): Routine {
        val arr = o.getJSONArray("steps")
        val steps = (0 until arr.length()).map {
            val s = arr.getJSONObject(it)
            Step(s.getString("id"), s.getString("title"), s.getString("emoji"), s.getInt("minutes"))
        }
        return Routine(
            id = o.getString("id"),
            name = o.getString("name"),
            emoji = o.getString("emoji"),
            steps = steps,
            finishBy = if (o.has("finishBy")) o.getInt("finishBy") else null,
            remindAt = if (o.has("remindAt")) o.getInt("remindAt") else null,
            remindDays = o.optJSONArray("remindDays")?.let { d -> (0 until d.length()).map { d.getInt(it) }.toSet() }
                ?: ALL_DAYS,
        )
    }
}
