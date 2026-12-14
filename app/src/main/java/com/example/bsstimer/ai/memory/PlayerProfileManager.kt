package com.example.bsstimer.ai.memory

import android.content.Context

data class PlayerProfile(
    val beeCount: Int = 25,
    val hiveColor: String = "Mixed (Early Game)",
    val spiritPetalCount: Int = 0,
    val currentGoal: String = "Quests & Petal Belt"
)

class PlayerProfileManager(context: Context) {
    private val prefs = context.getSharedPreferences("bss_player_profile", Context.MODE_PRIVATE)

    fun getProfile(): PlayerProfile {
        return PlayerProfile(
            beeCount = prefs.getInt("beeCount", 25),
            hiveColor = prefs.getString("hiveColor", "Mixed (Early Game)") ?: "Mixed (Early Game)",
            spiritPetalCount = prefs.getInt("spiritPetalCount", 0),
            currentGoal = prefs.getString("currentGoal", "Quests & Petal Belt") ?: "Quests & Petal Belt"
        )
    }

    fun updateProfile(profile: PlayerProfile) {
        prefs.edit()
            .putInt("beeCount", profile.beeCount)
            .putString("hiveColor", profile.hiveColor)
            .putInt("spiritPetalCount", profile.spiritPetalCount)
            .putString("currentGoal", profile.currentGoal)
            .apply()
    }

    fun getProfilePromptSummary(): String {
        val p = getProfile()
        return "PLAYER PROFILE: ${p.beeCount} bees | Hive Color: ${p.hiveColor} | Spirit Petals: ${p.spiritPetalCount} | Goal: ${p.currentGoal}"
    }
}
