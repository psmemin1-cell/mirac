package com.mirac.namazvakti.quran

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Hatims, the reading log and reader preferences, in their own DataStore file so the prayer
 * settings (which re-arm alarms on every change) are never touched by reading activity.
 */
class QuranStore(private val store: DataStore<Preferences>) {

    val data: Flow<QuranData> = store.data.map(::decode).distinctUntilChanged()

    suspend fun addHatim(name: String, color: Int, label: String, now: Long): Long {
        var id = now
        store.edit { p ->
            val list = hatims(p)
            while (list.any { it.id == id }) id++
            p[HATIMS] = encodeHatims(list + Hatim(id, name.trim(), color, label.trim(), createdAt = now))
            p[LAST_HATIM] = id
        }
        return id
    }

    suspend fun updateHatim(id: Long, transform: (Hatim) -> Hatim) {
        store.edit { p -> p[HATIMS] = encodeHatims(hatims(p).map { if (it.id == id) transform(it) else it }) }
    }

    suspend fun deleteHatim(id: Long) {
        store.edit { p ->
            p[HATIMS] = encodeHatims(hatims(p).filterNot { it.id == id })
            // The reading log stays; those sessions just lose their hatim.
            p[SESSIONS] = encodeSessions(sessions(p).map { if (it.hatimId == id) it.copy(hatimId = null) else it })
            if (p[LAST_HATIM] == id) p.remove(LAST_HATIM)
        }
    }

    /** Marks [hatimId]'s stopping point; [ayah] 0 means the whole page. */
    suspend fun setBookmark(hatimId: Long, page: Int, ayah: Int, now: Long) =
        updateHatim(hatimId) { it.copy(page = page.coerceIn(1, QuranText.PAGES), ayah = ayah, updatedAt = now) }

    /**
     * Appends a session. A session that starts within [MERGE_GAP_MS] of the previous one for the
     * same hatim extends it instead, so leaving the app briefly doesn't split one reading in two.
     */
    suspend fun addSession(session: ReadingSession) {
        store.edit { p ->
            val list = sessions(p).toMutableList()
            val last = list.lastOrNull()
            if (last != null && last.hatimId == session.hatimId && session.start - last.end in 0..MERGE_GAP_MS) {
                list[list.lastIndex] = last.copy(
                    end = session.end,
                    seconds = last.seconds + session.seconds,
                    fromPage = minOf(last.fromPage, session.fromPage),
                    toPage = session.toPage,
                    pages = last.pages + session.pages,
                )
            } else {
                list += session
            }
            p[SESSIONS] = encodeSessions(list)
        }
    }

    suspend fun deleteSession(start: Long) {
        store.edit { p -> p[SESSIONS] = encodeSessions(sessions(p).filterNot { it.start == start }) }
    }

    suspend fun updatePrefs(transform: (QuranPrefs) -> QuranPrefs) {
        store.edit { p ->
            val n = transform(prefs(p))
            p[TAB] = n.tab
            p[MEAL] = n.showMeal
            p[TEXT_SIZE] = n.textSize
            p[LAST_PAGE] = n.lastPage
            p[THEME] = n.theme.key
            p[FONT] = n.font.key
            p[SPACING] = n.spacing.key
            p[FIT_PAGE] = n.fitPage
            if (n.lastHatimId == null) p.remove(LAST_HATIM) else p[LAST_HATIM] = n.lastHatimId
        }
    }

    private fun decode(p: Preferences) = QuranData(hatims(p), sessions(p), prefs(p))

    private fun prefs(p: Preferences) = QuranPrefs(
        tab = p[TAB] ?: 0,
        showMeal = p[MEAL] ?: false,
        textSize = (p[TEXT_SIZE] ?: QuranPrefs.DEFAULT_TEXT_SIZE)
            .coerceIn(QuranPrefs.MIN_TEXT_SIZE, QuranPrefs.MAX_TEXT_SIZE),
        lastPage = p[LAST_PAGE] ?: 1,
        lastHatimId = p[LAST_HATIM],
        theme = ReaderTheme.of(p[THEME]),
        font = QuranFontChoice.of(p[FONT]),
        spacing = LineSpacing.of(p[SPACING]),
        fitPage = p[FIT_PAGE] ?: true,
    )

    private fun hatims(p: Preferences): List<Hatim> = parseArray(p[HATIMS]) { o ->
        Hatim(
            id = o.getLong("id"),
            name = o.getString("name"),
            color = o.optInt("color"),
            label = o.optString("label"),
            page = o.optInt("page", 1),
            ayah = o.optInt("ayah"),
            createdAt = o.getLong("created"),
            updatedAt = o.optLong("updated", o.getLong("created")),
            completedAt = if (o.has("completed")) o.getLong("completed") else null,
        )
    }

    private fun sessions(p: Preferences): List<ReadingSession> = parseArray(p[SESSIONS]) { o ->
        ReadingSession(
            start = o.getLong("s"),
            end = o.getLong("e"),
            seconds = o.getInt("d"),
            hatimId = if (o.has("h")) o.getLong("h") else null,
            fromPage = o.getInt("f"),
            toPage = o.getInt("t"),
            pages = o.getInt("p"),
        )
    }

    private fun encodeHatims(list: List<Hatim>) = JSONArray().apply {
        list.forEach { h ->
            put(
                JSONObject()
                    .put("id", h.id).put("name", h.name).put("color", h.color).put("label", h.label)
                    .put("page", h.page).put("ayah", h.ayah).put("created", h.createdAt).put("updated", h.updatedAt)
                    .apply { h.completedAt?.let { put("completed", it) } },
            )
        }
    }.toString()

    private fun encodeSessions(list: List<ReadingSession>) = JSONArray().apply {
        list.forEach { s ->
            put(
                JSONObject()
                    .put("s", s.start).put("e", s.end).put("d", s.seconds)
                    .put("f", s.fromPage).put("t", s.toPage).put("p", s.pages)
                    .apply { s.hatimId?.let { put("h", it) } },
            )
        }
    }.toString()

    private inline fun <T> parseArray(json: String?, item: (JSONObject) -> T): List<T> {
        if (json.isNullOrEmpty()) return emptyList()
        val a = JSONArray(json)
        return (0 until a.length()).map { item(a.getJSONObject(it)) }
    }

    companion object {
        const val MERGE_GAP_MS = 3 * 60_000L
        private val HATIMS = stringPreferencesKey("hatims")
        private val SESSIONS = stringPreferencesKey("sessions")
        private val TAB = intPreferencesKey("tab")
        private val MEAL = booleanPreferencesKey("show_meal")
        private val TEXT_SIZE = intPreferencesKey("text_size")
        private val LAST_PAGE = intPreferencesKey("last_page")
        private val LAST_HATIM = longPreferencesKey("last_hatim")
        private val THEME = stringPreferencesKey("reader_theme")
        private val FONT = stringPreferencesKey("reader_font")
        private val SPACING = stringPreferencesKey("reader_spacing")
        private val FIT_PAGE = booleanPreferencesKey("reader_fit_page")
    }
}
