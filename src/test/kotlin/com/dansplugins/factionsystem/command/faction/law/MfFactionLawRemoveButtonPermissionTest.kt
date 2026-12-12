package com.dansplugins.factionsystem.command.faction.law

import org.bukkit.command.CommandSender
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/** The remove button must match what `/faction law remove` requires: both nodes. */
class MfFactionLawRemoveButtonPermissionTest {

    private fun sender(vararg nodes: String): CommandSender {
        val sender = mock(CommandSender::class.java)
        nodes.forEach { `when`(sender.hasPermission(it)).thenReturn(true) }
        return sender
    }

    @Test
    fun `button is shown with both nodes`() {
        assertTrue(canRemoveLaws(sender("mf.law.remove", "mf.removelaw")))
    }

    @Test
    fun `button is hidden with only mf-law-remove`() {
        assertFalse(canRemoveLaws(sender("mf.law.remove")))
    }

    @Test
    fun `button is hidden with only mf-removelaw`() {
        assertFalse(canRemoveLaws(sender("mf.removelaw")))
    }

    @Test
    fun `button is hidden with neither node`() {
        assertFalse(canRemoveLaws(sender()))
    }
}
