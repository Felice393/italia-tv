package com.italiatv.app.player

/**
 * Decide cosa fare dopo un errore. Un flusso che non e' mai partito ha un solo tentativo,
 * uno che stava funzionando ne ha due (riconnessione).
 */
class RetryPolicy(private val streamCount: Int) {
    var stream = 0
        private set
    private var failures = 0
    private var played = false

    /** True se c'e' ancora un tentativo da fare. hopeless: inutile riprovare lo stesso flusso. */
    fun next(hopeless: Boolean = false): Boolean {
        failures++
        if (played && !hopeless && failures < 2) return true
        failures = 0
        played = false
        if (stream + 1 >= streamCount) return false
        stream++
        return true
    }

    fun succeeded() { failures = 0; played = true }

    fun reset() { stream = 0; failures = 0; played = false }
}
