package com.dansplugins.factionsystem.command.faction.breakalliance

import com.dansplugins.factionsystem.MedievalFactions
import com.dansplugins.factionsystem.faction.MfFaction
import com.dansplugins.factionsystem.faction.MfFactionId
import com.dansplugins.factionsystem.faction.MfFactionService
import com.dansplugins.factionsystem.faction.permission.MfFactionPermission
import com.dansplugins.factionsystem.faction.permission.MfFactionPermissions
import com.dansplugins.factionsystem.faction.role.MfFactionRole
import com.dansplugins.factionsystem.failure.ServiceFailure
import com.dansplugins.factionsystem.failure.ServiceFailureType.GENERAL
import com.dansplugins.factionsystem.lang.Language
import com.dansplugins.factionsystem.player.MfPlayer
import com.dansplugins.factionsystem.player.MfPlayerId
import com.dansplugins.factionsystem.player.MfPlayerService
import com.dansplugins.factionsystem.relationship.MfFactionRelationship
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipId
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipService
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType.ALLY
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType.AT_WAR
import com.dansplugins.factionsystem.service.Services
import dev.forkhandles.result4k.Failure
import dev.forkhandles.result4k.Success
import org.bukkit.ChatColor.RED
import org.bukkit.Server
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitScheduler
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import java.util.UUID
import java.util.logging.Logger

/** Characterizes `/faction breakalliance <faction>` for a player acting on their own faction's behalf. */
class MfFactionBreakAllianceCommandTest {

    private val senderId = MfPlayerId(UUID.randomUUID().toString())
    private val breakAlliance = MfFactionPermission("BREAK_ALLIANCE", "Break alliance", false)
    private val deleted = mutableListOf<MfFactionRelationshipId>()

    private lateinit var plugin: MedievalFactions
    private lateinit var scheduler: BukkitScheduler
    private lateinit var player: Player
    private lateinit var factionService: MfFactionService
    private lateinit var relationshipService: MfFactionRelationshipService
    private lateinit var role: MfFactionRole
    private lateinit var north: MfFaction
    private lateinit var south: MfFaction

    @BeforeEach
    fun setUp() {
        plugin = mock(MedievalFactions::class.java)
        `when`(plugin.logger).thenReturn(mock(Logger::class.java))
        val language = mock(Language::class.java) { invocation -> invocation.arguments.joinToString("|") }
        `when`(plugin.language).thenReturn(language)
        val server = mock(Server::class.java)
        `when`(plugin.server).thenReturn(server)
        scheduler = mock(BukkitScheduler::class.java)
        `when`(server.scheduler).thenReturn(scheduler)
        `when`(scheduler.runTaskAsynchronously(eq(plugin), any(Runnable::class.java))).thenAnswer { invocation ->
            (invocation.arguments[1] as Runnable).run()
            null
        }
        `when`(scheduler.runTask(eq(plugin), any(Runnable::class.java))).thenAnswer { invocation ->
            (invocation.arguments[1] as Runnable).run()
            null
        }
        val permissions = mock(MfFactionPermissions::class.java)
        `when`(plugin.factionPermissions).thenReturn(permissions)
        `when`(permissions.breakAlliance).thenReturn(breakAlliance)

        val services = mock(Services::class.java)
        `when`(plugin.services).thenReturn(services)
        factionService = mock(MfFactionService::class.java)
        `when`(services.factionService).thenReturn(factionService)
        val playerService = mock(MfPlayerService::class.java)
        `when`(services.playerService).thenReturn(playerService)
        relationshipService = mock(MfFactionRelationshipService::class.java)
        `when`(services.factionRelationshipService).thenReturn(relationshipService)

        player = mock(Player::class.java)
        `when`(player.hasPermission("mf.breakalliance")).thenReturn(true)
        `when`(playerService.getPlayer(player)).thenReturn(MfPlayer(senderId))

        north = faction("North")
        south = faction("South")
        role = mock(MfFactionRole::class.java)
        `when`(role.hasPermission(north, breakAlliance)).thenReturn(true)
        `when`(north.getRole(senderId)).thenReturn(role)
        `when`(factionService.getFaction(senderId)).thenReturn(north)
    }

    @Test
    fun breakAlliance_deletesBothDirectionsOfTheAllianceAndNotifiesBothFactions() {
        val (forward, reverse) = allied()

        run("South")

        assertEquals(listOf(forward.id, reverse.id), deleted)
        verify(player).sendMessage("${RED}CommandFactionBreakAllianceSuccess|South")
        verify(north).sendMessage("FactionAllianceBrokenNotificationTitle|South", "FactionAllianceBrokenNotificationBody|South")
        verify(south).sendMessage("FactionAllianceBrokenNotificationTitle|North", "FactionAllianceBrokenNotificationBody|North")
    }

    @Test
    fun breakAlliance_onlyDeletesAllyRelationshipsBetweenThePair() {
        val (forward, reverse) = allied()
        val northId = north.id
        val southId = south.id
        val war = MfFactionRelationship(factionId = northId, targetId = southId, type = AT_WAR)
        `when`(relationshipService.getRelationships(northId, southId)).thenReturn(listOf(forward, war))

        run("South")

        assertEquals(listOf(forward.id, reverse.id), deleted)
    }

    @Test
    fun breakAlliance_joinsMultiWordFactionNames() {
        val holdfast = faction("Iron Holdfast")
        allied(target = holdfast)

        run("Iron", "Holdfast")

        assertEquals(2, deleted.size)
        verify(player).sendMessage("${RED}CommandFactionBreakAllianceSuccess|Iron Holdfast")
    }

    @Test
    fun breakAlliance_reportsSuccessEvenWhenADeleteFails_issue2255() {
        val (forward, reverse) = allied()
        // doReturn, not `when`: re-stubbing through `when` would call the recording answer from `allied()`.
        val failure = failure()
        val forwardId = forward.id
        doReturn(failure).`when`(relationshipService).delete(forwardId)

        run("South")

        // Current behaviour, tracked as a bug in #2255: the failed delete is reported, but the command carries on,
        // deletes the reverse relationship, reports success and notifies both factions. The fix should invert these.
        assertEquals(listOf(reverse.id), deleted)
        verify(player).sendMessage("${RED}CommandFactionBreakAllianceFailedToDeleteRelationship")
        verify(player).sendMessage("${RED}CommandFactionBreakAllianceSuccess|South")
        verify(north).sendMessage("FactionAllianceBrokenNotificationTitle|South", "FactionAllianceBrokenNotificationBody|South")
        verify(south).sendMessage("FactionAllianceBrokenNotificationTitle|North", "FactionAllianceBrokenNotificationBody|North")
    }

    @Test
    fun breakAlliance_isRefusedWhenOnlyOneSideHasTheAlliance() {
        val northId = north.id
        val southId = south.id
        val oneWay = MfFactionRelationship(factionId = northId, targetId = southId, type = ALLY)
        `when`(relationshipService.getRelationships(northId, southId)).thenReturn(listOf(oneWay))
        `when`(relationshipService.getRelationships(southId, northId)).thenReturn(emptyList())

        run("South")

        assertEquals(emptyList<MfFactionRelationshipId>(), deleted)
        verify(player).sendMessage("${RED}CommandFactionBreakAllianceNotAnAlly")
        verify(north, never()).sendMessage(anyString(), anyString())
    }

    @Test
    fun breakAlliance_isRefusedForAnUnknownFaction() {
        run("Nowhere")

        verify(player).sendMessage("${RED}CommandFactionBreakAllianceInvalidTarget")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun breakAlliance_needsTheBreakAllianceRolePermission() {
        allied()
        `when`(role.hasPermission(north, breakAlliance)).thenReturn(false)

        run("South")

        assertEquals(emptyList<MfFactionRelationshipId>(), deleted)
        verify(player).sendMessage("${RED}CommandFactionBreakAllianceNoFactionPermission")
    }

    @Test
    fun breakAlliance_isRefusedWhenTheSenderHasNoRole() {
        `when`(north.getRole(senderId)).thenReturn(null)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionBreakAllianceNoFactionPermission")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun breakAlliance_isRefusedOutsideAFaction() {
        `when`(factionService.getFaction(senderId)).thenReturn(null)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionBreakAllianceMustBeInAFaction")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun breakAlliance_needsTheBukkitPermission() {
        `when`(player.hasPermission("mf.breakalliance")).thenReturn(false)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionBreakAllianceNoPermission")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun breakAlliance_withoutArgumentsShowsUsage() {
        run()

        verify(player).sendMessage("${RED}CommandFactionBreakAllianceUsage")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun breakAlliance_isRefusedForTheConsole() {
        val console = mock(CommandSender::class.java)
        `when`(console.hasPermission("mf.breakalliance")).thenReturn(true)

        MfFactionBreakAllianceCommand(plugin).onCommand(console, mock(Command::class.java), "label", arrayOf("South"))

        verify(console).sendMessage("${RED}CommandFactionBreakAllianceNotAPlayer")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun tabComplete_suggestsFactionsByCaseInsensitivePrefix() {
        val factions = listOf(north, south)
        `when`(factionService.factions).thenReturn(factions)
        val command = MfFactionBreakAllianceCommand(plugin)

        assertEquals(listOf("South"), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf("so")))
        assertEquals(listOf("North", "South"), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf()))
        assertEquals(emptyList<String>(), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf("South", "x")))
    }

    private fun run(vararg args: String) {
        MfFactionBreakAllianceCommand(plugin).onCommand(player, mock(Command::class.java), "label", arrayOf(*args))
    }

    /** Stores a two-way alliance between North and [target] and records every relationship deleted. */
    private fun allied(target: MfFaction = south): Pair<MfFactionRelationship, MfFactionRelationship> {
        // Built before stubbing: reading the faction mocks inside `when(...)` would interrupt the stubbing.
        val northId = north.id
        val targetId = target.id
        val forward = MfFactionRelationship(factionId = northId, targetId = targetId, type = ALLY)
        val reverse = MfFactionRelationship(factionId = targetId, targetId = northId, type = ALLY)
        `when`(relationshipService.getRelationships(northId, targetId)).thenReturn(listOf(forward))
        `when`(relationshipService.getRelationships(targetId, northId)).thenReturn(listOf(reverse))
        stubDelete(forward.id)
        stubDelete(reverse.id)
        return forward to reverse
    }

    private fun stubDelete(id: MfFactionRelationshipId) {
        `when`(relationshipService.delete(id)).thenAnswer {
            deleted.add(id)
            Success(Unit)
        }
    }

    private fun faction(name: String): MfFaction {
        val faction = mock(MfFaction::class.java)
        val id = MfFactionId.generate()
        `when`(faction.id).thenReturn(id)
        `when`(faction.name).thenReturn(name)
        `when`(factionService.getFaction(name)).thenReturn(faction)
        `when`(factionService.getFaction(id)).thenReturn(faction)
        return faction
    }

    private fun failure() = Failure(ServiceFailure(GENERAL, "relationship", RuntimeException("database is down")))
}
