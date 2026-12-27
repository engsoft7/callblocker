package com.example.callblocker.util

/** Decide se uma chamada recebida deve ser bloqueada. */
object BlockDecision {

    /**
     * [isInContacts] devolve null quando não dá para saber (sem permissão ou erro na
     * agenda). Nesse caso a chamada passa: bloquear a família inteira por falta de uma
     * permissão é pior do que deixar tocar um desconhecido.
     */
    fun shouldBlock(mode: BlockMode, isBlacklisted: Boolean, isInContacts: () -> Boolean?): Boolean =
        isBlacklisted || when (mode) {
            BlockMode.ALL -> true
            BlockMode.UNKNOWN_ONLY -> isInContacts() == false
            BlockMode.NONE -> false
        }
}
