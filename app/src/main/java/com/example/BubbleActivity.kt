package com.example

/**
 * Dedicated embedded Activity for Android Notification Bubbles (API 30+).
 * Reuses MainActivity's full Compose UI & navigation so the user can navigate
 * back from a chat to the character list or settings inside the bubble window
 * without dismissing the bubble, while skipping the cold-launch splash screen
 * and startup dialogs.
 */
class BubbleActivity : MainActivity() {
    override val isBubbleMode: Boolean = true
}
