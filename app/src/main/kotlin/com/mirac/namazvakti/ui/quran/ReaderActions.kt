package com.mirac.namazvakti.ui.quran

import com.mirac.namazvakti.quran.QuranPrefs
import com.mirac.namazvakti.quran.ReadingSession

class ReaderActions(
    val back: () -> Unit,
    val pageSettled: (page: Int) -> Unit,
    val bookmark: (hatimId: Long, page: Int, ayah: Int) -> Unit,
    /** No hatim exists yet: create a default one and bookmark there. */
    val createAndBookmark: (page: Int, ayah: Int) -> Unit,
    val session: (ReadingSession) -> Unit,
    val prefs: ((QuranPrefs) -> QuranPrefs) -> Unit,
)
