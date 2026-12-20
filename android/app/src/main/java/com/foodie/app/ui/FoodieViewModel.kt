package com.foodie.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.foodie.app.data.Card
import com.foodie.app.data.CardStore
import com.foodie.app.data.Preset
import com.foodie.app.data.decodeBackup
import com.foodie.app.data.encodeBackup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FoodieViewModel(
    app: Application,
    private val handle: SavedStateHandle,
) : AndroidViewModel(app) {
    private val store = CardStore(app)
    private val _cards = MutableStateFlow(sorted(store.load()))
    val cards: StateFlow<List<Card>> = _cards.asStateFlow()

    val selectedId: StateFlow<String?> = handle.getStateFlow<String?>(SELECTED, null)

    fun select(id: String?) {
        handle[SELECTED] = id
    }

    fun addPreset(p: Preset): Card =
        Card(newId(), p.name, p.url, rewardsUrl = p.rewardsUrl, warn = p.warn).also { save(it) }

    fun addCustom(
        name: String,
        url: String,
        rewardsUrl: String = "",
        member: String = "",
        points: String = "",
        goal: String = "",
        notes: String = "",
    ): Card =
        Card(newId(), name, url, rewardsUrl = rewardsUrl, member = member, points = points, goal = goal, notes = notes)
            .also { save(it) }

    /** Adds the card, or replaces the one with the same id. */
    fun save(card: Card) {
        update { list -> list.filter { it.id != card.id } + card }
    }

    fun remove(id: String) {
        update { list -> list.filter { it.id != id } }
        if (selectedId.value == id) select(null)
    }

    fun exportJson(): String = encodeBackup(_cards.value)

    /** Replaces all cards. Throws [IllegalArgumentException] on invalid input. */
    fun importJson(json: String) {
        val imported = decodeBackup(json)
        update { imported }
        if (selectedId.value != null && imported.none { it.id == selectedId.value }) select(null)
    }

    private fun update(transform: (List<Card>) -> List<Card>) {
        val next = sorted(transform(_cards.value))
        store.save(next)
        _cards.value = next
    }

    private fun sorted(list: List<Card>) = list.sortedBy { it.name.lowercase() }

    private fun newId(): String {
        val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
        return String(CharArray(8) { chars.random() })
    }

    private companion object {
        const val SELECTED = "selectedId"
    }
}
