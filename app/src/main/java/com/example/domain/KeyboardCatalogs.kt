package com.example.domain

import com.example.data.local.ShortcutEntity

object AutoWordsEngine {
    private val commonWords = listOf(
        "Assalam-o-Alaikum", "Walaikum-Assalam", "Alhamdulillah", "InshaAllah", "MashaAllah",
        "JazakAllah", "Thanks!", "Thank you!", "Hello!", "Hey there!", "Good morning",
        "Good night", "How are you?", "I am fine", "On my way", "Wait a second",
        "Call me back", "Sent!", "Done!", "Confirmed", "Awesome!", "Super fast",
        "Please check", "Let me know", "Sure thing", "Right now", "See you soon",
        "JazzCash", "Payment", "Transaction", "Screenshot", "Typerboard", "Message",
        "Tomorrow", "Today", "Meeting", "Location", "Address", "Number", "Ready"
    )

    fun suggestWords(
        currentWord: String,
        shortcuts: List<ShortcutEntity>,
        autoWordsEnabled: Boolean,
        smartAutoTyping: Boolean
    ): List<String> {
        val token = currentWord.trim()
        if (token.isEmpty()) {
            return if (autoWordsEnabled) {
                listOf("Assalam-o-Alaikum", "Okay!", "On my way", "Thanks!", "Done!")
            } else {
                emptyList()
            }
        }

        val results = LinkedHashSet<String>()

        if (smartAutoTyping) {
            shortcuts.filter {
                it.trigger.startsWith(token, ignoreCase = true) ||
                    it.expansion.contains(token, ignoreCase = true)
            }.take(3).forEach { results.add(it.expansion) }
        }

        if (autoWordsEnabled) {
            commonWords.filter {
                it.startsWith(token, ignoreCase = true)
            }.take(5).forEach { results.add(it) }
        }

        return results.toList().take(5)
    }
}

data class EmojiCategory(
    val id: String,
    val title: String,
    val icon: String,
    val emojis: List<String>
)

object EmojiCatalog {
    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            title = "Smileys",
            icon = "😀",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
                "😊", "😇", "🙂", "😉", "😍", "🥰", "😘", "😎",
                "🤩", "🥳", "🤗", "🤔", "🫡", "😴", "🤯", "😭"
            )
        ),
        EmojiCategory(
            id = "gestures",
            title = "Hands & Hearts",
            icon = "❤️",
            emojis = listOf(
                "👍", "👎", "👏", "🙌", "🤝", "🙏", "✌️", "🤞",
                "👌", "🤙", "💪", "❤️", "🧡", "💛", "💚", "💙",
                "💜", "🖤", "🤍", "💖", "💯", "✨", "🔥", "⚡"
            )
        ),
        EmojiCategory(
            id = "fast",
            title = "Speed & Tech",
            icon = "⚡",
            emojis = listOf(
                "⚡", "🚀", "⌨️", "📱", "💻", "📲", "🔔", "📢",
                "✅", "☑️", "🎯", "🏆", "💎", "💡", "🛠️", "⚙️",
                "📩", "📤", "💬", "🗨️", "⏱️", "🎉", "🎊", "🌟"
            )
        ),
        EmojiCategory(
            id = "daily",
            title = "Daily & Fun",
            icon = "☕",
            emojis = listOf(
                "☕", "🍵", "🍕", "🍔", "🍟", "🍩", "🎂", "🍫",
                "🚗", "✈️", "🏠", "🕌", "🌙", "⭐", "☀️", "🌈",
                "🎵", "🎶", "🎮", "📸", "💸", "💳", "🧾", "📦"
            )
        )
    )
}
