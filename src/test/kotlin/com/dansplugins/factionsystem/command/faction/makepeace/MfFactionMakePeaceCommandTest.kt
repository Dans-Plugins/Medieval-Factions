package com.dansplugins.factionsystem.command.faction.makepeace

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
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType.ALLY
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType.AT_WAR
import com.dansplugins.factionsystem.relationship.MfTruceService
import com.dansplugins.factionsystem.service.Services
import dev.forkhandles.result4k.Failure
import dev.forkhandles.result4k.Success
import org.bukkit.ChatColor.GREEN
import org.bukkit.ChatColor.RED
import org.bukkit.Server
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitScheduler
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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

/** Characterizes `/faction makepeace <faction>` for a player acting on their own faction's behalf. */
class MfFactionMakePeaceCommandTest {

    private val senderId = MfPlayerId(UUID.randomUUID().toString())
    private val makePeace = MfFactionPermission("MAKE_PEACE", "Make peace", false)
    private val truceService = MfTruceService({ 60L }, null)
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
        `when`(plugin.truceService).thenReturn(truceService)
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
        `when`(permissions.makePeace).thenReturn(makePeace)

        val services = mock(Services::class.java)
        `when`(plugin.services).thenReturn(services)
        factionService = mock(MfFactionService::class.java)
        `when`(services.factionService).thenReturn(factionService)
        val playerService = mock(MfPlayerService::class.java)
        `when`(services.playerService).thenReturn(playerService)
        relationshipService = mock(MfFactionRelationshipService::class.java)
        `when`(services.factionRelationshipService).thenReturn(relationshipService)

        player = mock(Player::class.java)
        `when`(player.name).thenReturn("Steve")
        `when`(player.hasPermission("mf.makepeace")).thenReturn(true)
        `when`(playerService.getPlayer(player)).thenReturn(MfPlayer(senderId))

        north = faction("North")
        south = faction("South")
        role = mock(MfFactionRole::class.java)
        `when`(role.hasPermission(north, makePeace)).thenReturn(true)
        `when`(north.getRole(senderId)).thenReturn(role)
        `when`(factionService.getFaction(senderId)).thenReturn(north)
    }

    @Test
    fun makePeace_whileTheOtherSideIsStillAtWar_onlyRequestsPeace() {
        val (forward) = relate(north, south, AT_WAR)
        relate(south, north, AT_WAR)

        run("South")

        assertEquals(listOf(forward.id), deleted)
        verify(player).sendMessage("${GREEN}CommandFactionMakePeaceRequested")
        verify(north).sendMessage(
            "FactionPeaceRequestSentNotificationTitle|Steve|South",
            "FactionPeaceRequestSentNotificationBody|Steve|South"
        )
        verify(south).sendMessage(
            "FactionPeaceRequestReceivedNotificationTitle|Steve|North",
            "FactionPeaceRequestReceivedNotificationBody|Steve|North"
        )
        assertNoTruce()
    }

    @Test
    fun makePeace_afterTheOtherSideRequestedIt_endsTheWarAndStartsATruce() {
        val (forward) = relate(north, south, AT_WAR)

        run("South")

        assertEquals(listOf(forward.id), deleted)
        verify(player).sendMessage("${GREEN}CommandFactionMakePeaceNowAtPeace")
        verify(north).sendMessage("FactionPeaceMadeNotificationTitle|South", "FactionPeaceMadeNotificationBody|South")
        verify(south).sendMessage("FactionPeaceMadeNotificationTitle|North", "FactionPeaceMadeNotificationBody|North")
        assertEquals(60L, truceService.getRemainingTruceMinutes(north.id, south.id))
    }

    @Test
    fun makePeace_onlyDeletesWarRelationships() {
        val (_, war) = relate(north, south, ALLY, AT_WAR)

        run("South")

        assertEquals(listOf(war.id), deleted)
    }

    @Test
    fun makePeace_joinsMultiWordFactionNames() {
        val holdfast = faction("Iron Holdfast")
        relate(north, holdfast, AT_WAR)

        run("Iron", "Holdfast")

        assertEquals(1, deleted.size)
        verify(player).sendMessage("${GREEN}CommandFactionMakePeaceNowAtPeace")
    }

    @Test
    fun makePeace_stopsWhenTheDeleteFails() {
        val (forward) = relate(north, south, AT_WAR)
        val forwardId = forward.id
        val failure = Failure(ServiceFailure(GENERAL, "relationship", RuntimeException("database is down")))
        // doReturn, not `when`: re-stubbing through `when` would call the recording answer from `relate()`.
        doReturn(failure).`when`(relationshipService).delete(forwardId)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceFailedToDeleteRelationship")
        verify(player, never()).sendMessage("${GREEN}CommandFactionMakePeaceNowAtPeace")
        assertNobodyNotified()
        assertNoTruce()
    }

    @Test
    fun makePeace_isRefusedWhenPeaceWasAlreadyRequested() {
        relate(south, north, AT_WAR)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceAlreadyRequestedPeace")
        assertNothingChanged()
    }

    @Test
    fun makePeace_isRefusedWhenNotAtWar() {
        relate(north, south, ALLY)
        relate(south, north, ALLY)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceNotAtWar")
        assertNothingChanged()
    }

    @Test
    fun makePeace_isRefusedForTheSendersOwnFaction() {
        run("North")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceCannotMakePeaceWithSelf")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun makePeace_isRefusedForAnUnknownFaction() {
        run("Nowhere")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceInvalidTarget")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun makePeace_needsTheMakePeaceRolePermission() {
        `when`(role.hasPermission(north, makePeace)).thenReturn(false)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceNoFactionPermission")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun makePeace_isRefusedWhenTheSenderHasNoRole() {
        `when`(north.getRole(senderId)).thenReturn(null)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceNoFactionPermission")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun makePeace_isRefusedOutsideAFaction() {
        `when`(factionService.getFaction(senderId)).thenReturn(null)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceMustBeInAFaction")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun makePeace_needsTheBukkitPermission() {
        `when`(player.hasPermission("mf.makepeace")).thenReturn(false)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionMakePeaceNoPermission")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun makePeace_withoutArgumentsShowsUsage() {
        run()

        verify(player).sendMessage("${RED}CommandFactionMakePeaceUsage")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun makePeace_isRefusedForTheConsole() {
        val console = mock(CommandSender::class.java)
        `when`(console.hasPermission("mf.makepeace")).thenReturn(true)

        MfFactionMakePeaceCommand(plugin).onCommand(console, mock(Command::class.java), "label", arrayOf("South"))

        verify(console).sendMessage("${RED}CommandFactionMakePeaceNotAPlayer")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun tabComplete_suggestsFactionsByCaseInsensitivePrefix() {
        val factions = listOf(north, south)
        `when`(factionService.factions).thenReturn(factions)
        val command = MfFactionMakePeaceCommand(plugin)

        assertEquals(listOf("South"), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf("so")))
        assertEquals(listOf("North", "South"), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf()))
        assertEquals(emptyList<String>(), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf("South", "x")))
    }

    private fun run(vararg args: String) {
        MfFactionMakePeaceCommand(plugin).onCommand(player, mock(Command::class.java), "label", arrayOf(*args))
    }

    /** Stores one relationship of each of [types] from [from] to [to] and records any that are deleted. */
    private fun relate(from: MfFaction, to: MfFaction, vararg types: MfFactionRelationshipType): List<MfFactionRelationship> {
        // Built before stubbing: reading the faction mocks inside `when(...)` would interrupt the stubbing.
        val fromId = from.id
        val toId = to.id
        val relationships = types.map { MfFactionRelationship(factionId = fromId, targetId = toId, type = it) }
        `when`(relationshipService.getRelationships(fromId, toId)).thenReturn(relationships)
        relationships.map { it.id }.forEach { id ->
            `when`(relationshipService.delete(id)).thenAnswer {
                deleted.add(id)
                Success(Unit)
            }
        }
        return relationships
    }

    private fun assertNothingChanged() {
        assertEquals(emptyList<MfFactionRelationshipId>(), deleted)
        assertNobodyNotified()
        assertNoTruce()
    }

    private fun assertNobodyNotified() {
        verify(north, never()).sendMessage(anyString(), anyString())
        verify(south, never()).sendMessage(anyString(), anyString())
    }

    private fun assertNoTruce() = assertNull(truceService.getRemainingTruceMinutes(north.id, south.id))

    private fun faction(name: String): MfFaction {
        val faction = mock(MfFaction::class.java)
        val id = MfFactionId.generate()
        `when`(faction.id).thenReturn(id)
        `when`(faction.name).thenReturn(name)
        `when`(factionService.getFaction(name)).thenReturn(faction)
        `when`(factionService.getFaction(id)).thenReturn(faction)
        return faction
    }
}
