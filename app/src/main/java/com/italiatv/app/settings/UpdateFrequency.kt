package com.italiatv.app.settings

/** Scelte per l'aggiornamento automatico, in ore (0 = solo manuale). */
object UpdateFrequency {
    private val choices = listOf(6, 12, 24, 0)

    fun next(hours: Int) = choices[(choices.indexOf(hours) + 1) % choices.size]

    fun label(hours: Int) = if (hours == 0) "solo manuale" else "ogni $hours ore"
}
