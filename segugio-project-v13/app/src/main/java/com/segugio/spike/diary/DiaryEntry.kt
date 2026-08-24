package com.segugio.spike.diary

/** Una voce del diario del Segugio, in linguaggio semplice (vedi brief, sezione "diario attività"). */
data class DiaryEntry(
    val timestampMillis: Long,
    val text: String,
    val tone: Tone
) {
    enum class Tone { CALM, INFO, ALERT }
}
