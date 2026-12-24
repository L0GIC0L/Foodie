package com.foodie.app.ui

import com.foodie.app.data.Card
import com.foodie.app.data.encodeBackup

/** Made-up points and member numbers for a few of the presets, as a backup file holds them. */
val sampleBackup = encodeBackup(
    listOf(
        Card("a", "Chipotle", "https://www.chipotle.com/order", "https://www.chipotle.com/rewards", member = "100200300", points = "1200", goal = "1500", notes = "Free guac on Tuesdays"),
        Card("b", "Dairy Queen", "https://www.dairyqueen.com", warn = "Rewards are mostly in their app."),
        Card("c", "Panera Bread", "https://www.panerabread.com", points = "250"),
        Card("d", "Starbucks", "https://app.starbucks.com", "https://www.starbucks.com/rewards", points = "310", goal = "300"),
        Card("e", "Wendy's", "https://order.wendys.com", "https://www.wendys.com/rewards", points = "90", goal = "400"),
    ),
)
