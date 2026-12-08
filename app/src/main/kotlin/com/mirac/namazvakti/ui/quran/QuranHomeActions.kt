package com.mirac.namazvakti.ui.quran

/** Callbacks from the Qur'an tab; writes happen in the caller. */
interface QuranHomeActions {
    fun openReader(hatimId: Long?, page: Int)
    fun openHistory()
    fun openSurahs()
    fun addHatim(name: String, color: Int, label: String)
    fun editHatim(id: Long, name: String, color: Int, label: String)
    fun setCompleted(id: Long, completed: Boolean)
    fun deleteHatim(id: Long)
}
