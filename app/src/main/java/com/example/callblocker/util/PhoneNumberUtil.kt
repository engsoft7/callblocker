package com.example.callblocker.util

/**
 * Comparação de números de telefone tolerante a formatação.
 *
 * O bloqueio antes exigia igualdade exata da string, então um número salvo na
 * lista negra como "(11) 98888-7777" não barrava uma chamada que chegava como
 * "+5511988887777". Aqui normalizamos para apenas dígitos e comparamos pelo
 * trecho significativo final, o que absorve prefixo de país, código de operadora
 * e separadores visuais.
 */
object PhoneNumberUtil {

    /** Menor quantidade de dígitos finais que ainda identifica um assinante. */
    private const val MIN_SIGNIFICANT_DIGITS = 8

    /** Mantém apenas os dígitos; descarta +, espaços, hífens, parênteses e prefixo "00". */
    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var digits = raw.filter { it.isDigit() }
        if (digits.startsWith("00")) digits = digits.drop(2)
        return digits
    }

    /**
     * Tira o que muda conforme o jeito de discar no Brasil: +55, o zero do interurbano
     * e o código da operadora. "+55 11 98888-7777", "011 98888-7777" e
     * "0 15 11 98888-7777" viram "11988887777".
     */
    private fun national(digits: String): String {
        if (digits.startsWith("55") && digits.length in 12..13) return digits.drop(2)
        if (!digits.startsWith("0")) return digits
        val semZero = digits.trimStart('0')
        return if (semZero.length in 12..13) semZero.drop(2) else semZero
    }

    /** Verdadeiro quando os dois números representam o mesmo assinante. */
    fun matches(a: String?, b: String?): Boolean {
        val na = national(normalize(a))
        val nb = national(normalize(b))
        if (na.isEmpty() || nb.isEmpty()) return false
        if (na == nb) return true
        val shorter = if (na.length <= nb.length) na else nb
        val longer = if (na.length <= nb.length) nb else na
        return shorter.length >= MIN_SIGNIFICANT_DIGITS && longer.endsWith(shorter)
    }

    /** Verdadeiro quando [number] casa com qualquer entrada da lista. */
    fun matchesAny(blacklist: List<String>, number: String?): Boolean {
        if (normalize(number).isEmpty()) return false
        return blacklist.any { matches(it, number) }
    }
}
