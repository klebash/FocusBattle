package com.focusbattle.app.data

import android.content.Context
import com.focusbattle.app.model.FocusBattleState
import com.google.gson.Gson

class FocusStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(): FocusBattleState {
        val raw = prefs.getString(KEY_STATE, null) ?: return FocusBattleState()
        return runCatching {
            gson.fromJson(raw, FocusBattleState::class.java) ?: FocusBattleState()
        }.getOrDefault(FocusBattleState())
    }

    fun save(state: FocusBattleState) {
        prefs.edit().putString(KEY_STATE, gson.toJson(state)).apply()
    }

    companion object {
        private const val PREFS_NAME = "focus_battle_prefs"
        private const val KEY_STATE = "app_state_json"
    }
}
