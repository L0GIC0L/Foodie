package com.foodie.app.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.foodie.app.data.Card
import com.foodie.app.data.CardSort
import com.foodie.app.data.CardStore
import com.foodie.app.data.LookStore
import com.foodie.app.data.Preset
import com.foodie.app.data.UiPrefs
import com.foodie.app.data.BackupLog
import com.foodie.app.data.BackupLogStore
import com.foodie.app.data.decodeBackup
import com.foodie.app.data.encodeBackup
import com.foodie.app.data.hasLastDay
import com.foodie.app.data.ensureUniqueIds
import com.foodie.app.data.inOrder
import com.foodie.app.data.randomCardId
import com.foodie.app.reminders.ExpiryReminder
import com.foodie.app.widget.Codes
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

class FoodieViewModel(
    app: Application,
    private val handle: SavedStateHandle,
) : AndroidViewModel(app) {
    private val store = CardStore(app)
    private val listPrefs = app.getSharedPreferences("list", Context.MODE_PRIVATE)
    private val lookStore = LookStore(app.getSharedPreferences("look", Context.MODE_PRIVATE))
    private val _look = MutableStateFlow(lookStore.load())

    /** The look and motion chosen in Settings. */
    val look: StateFlow<UiPrefs> = _look.asStateFlow()

    fun changeLook(change: UiPrefs.() -> UiPrefs) = lookStore.save(_look.updateAndGet { it.change() })

    private val _sort = MutableStateFlow(CardSort.entries.firstOrNull { it.name == listPrefs.getString(SORT, null) } ?: CardSort.NAME)

    /** The order of the list. */
    val sort: StateFlow<CardSort> = _sort.asStateFlow()

    fun sortBy(sort: CardSort) {
        _sort.value = sort
        listPrefs.edit { putString(SORT, sort.name) }
    }

    private val _cards = MutableStateFlow(inOrder(store.load()))
    val cards: StateFlow<List<Card>> = _cards.asStateFlow()

    init {
        // After a move to another phone the cards are there, but nothing looks after them yet.
        if (_cards.value.any { it.hasLastDay }) ExpiryReminder.set(app, _cards.value)
        publishCodes()
    }

    /** The shortcuts and the widget follow the cards. */
    private fun publishCodes() {
        viewModelScope.launch(Dispatchers.Default) { Codes.publish(getApplication(), _cards.value) }
    }

    private val _askedCode = MutableStateFlow<String?>(null)

    /** The restaurant whose member code was asked for from outside the app, until it is on show. */
    val askedCode: StateFlow<String?> = _askedCode.asStateFlow()

    fun askCode(id: String?) {
        _askedCode.value = id
    }

    val selectedId: StateFlow<String?> = handle.getStateFlow<String?>(SELECTED, null)

    fun select(id: String?) {
        handle[SELECTED] = id
    }

    fun addPreset(p: Preset): Card =
        Card(newId(), p.name, p.url, rewardsUrl = p.rewardsUrl, warn = p.warn).also { save(it) }

    /** Adds a new restaurant with all that [draft] holds, under an id of its own. */
    fun addCustom(draft: Card): Card = draft.copy(id = newId()).also { save(it) }

    /** Changes the card with [id], as it is now. */
    fun change(id: String, change: Card.() -> Card) {
        _cards.value.firstOrNull { it.id == id }?.let { save(it.change()) }
    }

    /** Adds the card, or replaces the one with the same id. */
    fun save(card: Card) {
        update { list -> list.filter { it.id != card.id } + card }
    }

    fun remove(id: String) {
        update { list -> list.filter { it.id != id } }
        if (selectedId.value == id) select(null)
    }

    private val logStore = BackupLogStore(app.getSharedPreferences("backup", Context.MODE_PRIVATE))
    private val _backupLog = MutableStateFlow(logStore.load(LocalDate.now()))

    /** The last backup, as far as this phone knows. */
    val backupLog: StateFlow<BackupLog> = _backupLog.asStateFlow()

    private fun note(log: BackupLog) {
        _backupLog.value = log
        logStore.save(log)
    }

    /** Notes that [cards] are in a file since [day]. */
    fun backedUp(cards: List<Card>, day: LocalDate = LocalDate.now()) = note(BackupLog(day, BackupLog.contentOf(cards)))

    fun backUpLater() = note(_backupLog.value.later(LocalDate.now()))

    fun exportJson(): String = encodeBackup(_cards.value)

    /** Replaces all cards. Throws [IllegalArgumentException] on invalid input. */
    fun importJson(json: String) {
        val imported = ensureUniqueIds(decodeBackup(json))
        update { imported }
        backedUp(imported)
        if (selectedId.value != null && imported.none { it.id == selectedId.value }) select(null)
    }

    private fun update(transform: (List<Card>) -> List<Card>) {
        val next = inOrder(transform(_cards.value))
        val watched = _cards.value.any { it.hasLastDay }
        store.save(next)
        _cards.value = next
        if (next.any { it.hasLastDay } != watched) ExpiryReminder.set(getApplication(), next)
        publishCodes()
    }

    private fun newId(): String {
        val taken = _cards.value.map { it.id }.toSet()
        var id = randomCardId()
        while (id in taken) id = randomCardId()
        return id
    }

    private companion object {
        const val SELECTED = "selectedId"
        const val SORT = "sort"
    }
}
