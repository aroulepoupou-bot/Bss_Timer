package com.example.bsstimer.ai.reasoning

import com.example.bsstimer.ai.intent.UserIntent

enum class ToolAction(val actionId: String, val buttonLabel: String) {
    NONE("", ""),
    WAXING_TOOL("beequip_optimizer", "Open Waxing Tool"),
    GEAR_GOALS("gear_goals", "Open Gear Goals (Craft Tree)"),
    BOND_CALCULATOR("bond_calculator", "Open Bond Calculator")
}

/** Maps recognized intents only to navigation actions already supported by the app. */
object ReasoningEngine {
    fun recommendedActionFor(intent: UserIntent): ToolAction = when (intent) {
        UserIntent.WAXING_QUESTION -> ToolAction.WAXING_TOOL
        UserIntent.GET_ITEM_CRAFT -> ToolAction.GEAR_GOALS
        UserIntent.BOND_CALCULATION -> ToolAction.BOND_CALCULATOR
        else -> ToolAction.NONE
    }
}
