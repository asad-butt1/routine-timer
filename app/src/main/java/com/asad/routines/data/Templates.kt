package com.asad.routines.data

/** Ready-made routines people can start from. They can change everything afterwards. */
object Templates {

    private var counter = 0
    private fun s(title: String, emoji: String, minutes: Int) =
        Step(id = "t${counter++}", title = title, emoji = emoji, minutes = minutes)

    val all: List<Routine> = listOf(
        Routine(
            id = "template-morning", name = "Morning", emoji = "☀️",
            steps = listOf(
                s("Get out of bed", "🛏️", 2),
                s("Brush teeth", "🪥", 3),
                s("Wash face", "💧", 2),
                s("Get dressed", "👕", 5),
                s("Breakfast", "🥣", 15),
                s("Pack your bag", "🎒", 3),
            ),
        ),
        Routine(
            id = "template-bedtime", name = "Bedtime", emoji = "🌙",
            steps = listOf(
                s("Put phone on charge", "🔌", 1),
                s("Shower", "🚿", 10),
                s("Brush teeth", "🪥", 3),
                s("Lay out tomorrow's clothes", "👕", 3),
                s("Read or relax", "📖", 15),
            ),
        ),
        Routine(
            id = "template-leave", name = "Leaving the house", emoji = "🚪",
            steps = listOf(
                s("Shoes on", "👟", 2),
                s("Keys, wallet, phone", "🔑", 1),
                s("Water bottle", "🥤", 1),
                s("Lights and fan off", "💡", 1),
                s("Lock the door", "🔒", 1),
            ),
        ),
        Routine(
            id = "template-study", name = "Start studying", emoji = "📚",
            steps = listOf(
                s("Clear your desk", "🧹", 3),
                s("Phone in another room", "📵", 1),
                s("Open your books", "📖", 1),
                s("Focus block", "🎯", 25),
                s("Short break", "☕", 5),
            ),
        ),
        Routine(
            id = "template-after-school", name = "After school", emoji = "🏠",
            steps = listOf(
                s("Bag away, shoes off", "🎒", 2),
                s("Wash hands", "🧼", 2),
                s("Snack", "🍎", 10),
                s("Homework", "✏️", 30),
            ),
        ),
    )

    val blank = Routine(id = "template-blank", name = "", emoji = "⭐", steps = emptyList())

    /** Emoji choices for routines and steps. */
    val emojis = listOf(
        "☀️", "🌙", "🚪", "📚", "🏠", "⭐", "🛏️", "🪥", "💧", "🚿", "👕", "👟", "🥣", "🍎", "☕", "🥤",
        "🎒", "🔑", "💊", "🧼", "🧹", "📖", "✏️", "🎯", "💻", "📵", "🔌", "💡", "🔒", "🐶", "🏃", "🧘",
    )
}
