package com.example.callblocker.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BlockDecisionTest {

    private fun block(mode: BlockMode, listed: Boolean = false, contact: Boolean? = null) =
        BlockDecision.shouldBlock(mode, listed) { contact }

    @Test
    fun `lista negra bloqueia em qualquer modo`() {
        BlockMode.values().forEach { assertTrue(block(it, listed = true, contact = true)) }
    }

    @Test
    fun `modo desativado deixa passar e modo total bloqueia`() {
        assertFalse(block(BlockMode.NONE, contact = false))
        assertTrue(block(BlockMode.ALL, contact = true))
    }

    @Test
    fun `desconhecidos bloqueia so quem nao esta na agenda`() {
        assertTrue(block(BlockMode.UNKNOWN_ONLY, contact = false))
        assertFalse(block(BlockMode.UNKNOWN_ONLY, contact = true))
    }

    @Test
    fun `sem acesso a agenda a chamada passa`() {
        assertFalse(block(BlockMode.UNKNOWN_ONLY, contact = null))
    }

    @Test
    fun `agenda so e consultada quando precisa`() {
        for (mode in listOf(BlockMode.NONE, BlockMode.ALL)) {
            BlockDecision.shouldBlock(mode, false) { fail("não devia consultar"); null }
        }
    }
}
