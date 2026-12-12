package com.italiatv.app.player

/** Decide cosa fare dopo un errore: riprovare, passare al flusso successivo o arrendersi. */
class RetryPolicy(private val streamCount: Int, private val attemptsPerStream: Int = 2) {
    var stream = 0
        private set
    private var failures = 0

    /** True se c'e' ancora un tentativo da fare (sullo stesso flusso o sul prossimo). */
    fun next(): Boolean {
        failures++
        if (failures < attemptsPerStream) return true
        failures = 0
        if (stream + 1 >= streamCount) return false
        stream++
        return true
    }

    /** La riproduzione e' partita: il flusso attuale torna ad avere tutti i tentativi. */
    fun succeeded() { failures = 0 }

    fun reset() { stream = 0; failures = 0 }
}
