package com.dansplugins.factionsystem.command.faction.ally

import com.dansplugins.factionsystem.MedievalFactions
import com.dansplugins.factionsystem.approval.MfApprovalRequestService
import com.dansplugins.factionsystem.approval.MfApprovalRequestType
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
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipService
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType.ALLY
import com.dansplugins.factionsystem.relationship.MfFactionRelationshipType.AT_WAR
import com.dansplugins.factionsystem.service.Services
import dev.forkhandles.result4k.Failure
import dev.forkhandles.result4k.Success
import org.bukkit.ChatColor.GRAY
import org.bukkit.ChatColor.GREEN
import org.bukkit.ChatColor.RED
import org.bukkit.ChatColor.YELLOW
import org.bukkit.Server
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitScheduler
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.RETURNS_DEFAULTS
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import java.util.UUID
import java.util.logging.Logger

/** Characterizes `/faction ally <faction>` for a player acting on their own faction's behalf. */
class MfFactionAllyCommandTest {

    private val senderId = MfPlayerId(UUID.randomUUID().toString())
    private val requestAlliance = MfFactionPermission("REQUEST_ALLIANCE", "Request alliance", false)
    private val approvalService = MfApprovalRequestService()
    private val config = YamlConfiguration()
    private val saved = mutableListOf<MfFactionRelationship>()
    private var saveFails = false

    private lateinit var plugin: MedievalFactions
    private lateinit var server: Server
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
        `when`(plugin.config).thenReturn(config)
        val language = mock(Language::class.java) { invocation -> invocation.arguments.joinToString("|") }
        `when`(plugin.language).thenReturn(language)
        server = mock(Server::class.java)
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
        `when`(permissions.requestAlliance).thenReturn(requestAlliance)

        val services = mock(Services::class.java)
        `when`(plugin.services).thenReturn(services)
        factionService = mock(MfFactionService::class.java)
        `when`(services.factionService).thenReturn(factionService)
        val playerService = mock(MfPlayerService::class.java)
        `when`(services.playerService).thenReturn(playerService)
        `when`(services.approvalRequestService).thenReturn(approvalService)
        // A default answer, because a matcher such as any() passes null to save's non-null Kotlin parameter.
        relationshipService = mock(MfFactionRelationshipService::class.java) { invocation ->
            if (invocation.method.name == "save") {
                save(invocation.arguments[0] as MfFactionRelationship)
            } else {
                RETURNS_DEFAULTS.answer(invocation)
            }
        }
        `when`(services.factionRelationshipService).thenReturn(relationshipService)

        player = mock(Player::class.java)
        `when`(player.name).thenReturn("Steve")
        `when`(player.hasPermission("mf.ally")).thenReturn(true)
        `when`(playerService.getPlayer(player)).thenReturn(MfPlayer(senderId))

        north = faction("North")
        south = faction("South")
        role = mock(MfFactionRole::class.java)
        `when`(role.hasPermission(north, requestAlliance)).thenReturn(true)
        `when`(north.getRole(senderId)).thenReturn(role)
        `when`(factionService.getFaction(senderId)).thenReturn(north)
    }

    @Test
    fun ally_withNoRequestFromTheOtherSide_onlyRequestsTheAlliance() {
        run("South")

        assertAllianceSaved(north, south)
        verify(player).sendMessage("${GREEN}CommandFactionAllyRequested|South")
        verify(north).sendMessage(
            "FactionAllyRequestSentNotificationTitle|Steve|South",
            "FactionAllyRequestSentNotificationBody|Steve|South"
        )
        verify(south).sendMessage(
            "FactionAllyRequestReceivedNotificationTitle|Steve|North",
            "FactionAllyRequestReceivedNotificationBody|Steve|North"
        )
    }

    @Test
    fun ally_afterTheOtherSideRequestedIt_completesTheAlliance() {
        relate(south, north, ALLY)

        run("South")

        assertAllianceSaved(north, south)
        verify(player).sendMessage("${GREEN}CommandFactionAllySuccess|South")
        verify(north).sendMessage("FactionAllyNotificationTitle|South", "FactionAllyNotificationBody|South")
        verify(south).sendMessage("FactionAllyNotificationTitle|North", "FactionAllyNotificationBody|North")
    }

    @Test
    fun ally_joinsMultiWordFactionNames() {
        val holdfast = faction("Iron Holdfast")

        run("Iron", "Holdfast")

        assertAllianceSaved(north, holdfast)
    }

    @Test
    fun ally_stopsWhenTheSaveFails() {
        saveFails = true

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyFailedToSaveRelationship")
        verify(player, never()).sendMessage("${GREEN}CommandFactionAllyRequested|South")
        assertNobodyNotified()
    }

    @Test
    fun ally_isRefusedWhenAlreadyAllied() {
        relate(north, south, ALLY)
        relate(south, north, ALLY)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyAlreadyAlly")
        assertNothingChanged()
    }

    @Test
    fun ally_isRefusedWhenAlreadyRequested() {
        relate(north, south, ALLY)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyAlreadyRequested")
        assertNothingChanged()
    }

    @Test
    fun ally_isRefusedWhileTheSendersFactionIsAtWarWithTheTarget() {
        relate(north, south, AT_WAR)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyAtWar")
        assertNothingChanged()
    }

    @Test
    fun ally_isRefusedWhileTheTargetIsStillAtWarWithTheSendersFaction() {
        relate(south, north, AT_WAR)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyAtWar")
        assertNothingChanged()
    }

    @Test
    fun ally_withApprovalRequired_holdsTheRequestAndTellsOnlyModerators() {
        requireApproval()
        val moderator = mock(Player::class.java)
        `when`(moderator.hasPermission("mf.approve")).thenReturn(true)
        val bystander = mock(Player::class.java)
        online(moderator, bystander)

        run("South", "--", "shared", "border")

        val request = approvalService.getAllRequests().single()
        assertEquals(north.id, request.factionId)
        assertEquals(south.id, request.targetId)
        assertEquals(MfApprovalRequestType.ALLY, request.type)
        assertEquals(senderId, request.requesterId)
        assertEquals("shared border", request.reason)
        verify(player).sendMessage("${GREEN}CommandFactionAllyPendingApproval|South")
        verify(moderator).sendMessage("${YELLOW}ApprovalRequestNotification|North|ApprovalRequestTypeAlly|South|${request.id.value}")
        verify(moderator).sendMessage("${GRAY}ApprovalRequestReason|shared border")
        verify(bystander, never()).sendMessage(anyString())
        assertNothingChanged()
    }

    @Test
    fun ally_withApprovalRequired_acceptsARequestWithoutAReason() {
        requireApproval()
        online()

        run("South", "--")

        assertNull(approvalService.getAllRequests().single().reason)
    }

    @Test
    fun ally_withApprovalRequired_isRefusedWhileARequestIsPending() {
        requireApproval()
        online()
        run("South")
        val pending = approvalService.getAllRequests()

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyAlreadyPending")
        assertEquals(pending, approvalService.getAllRequests())
    }

    @Test
    fun ally_withoutApprovalRequired_treatsTheReasonSeparatorAsPartOfTheName() {
        run("South", "--", "shared", "border")

        verify(player).sendMessage("${RED}CommandFactionAllyInvalidTarget")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun ally_isRefusedForTheSendersOwnFaction() {
        run("North")

        verify(player).sendMessage("${RED}CommandFactionAllyCannotAllyWithSelf")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun ally_isRefusedForAnUnknownFaction() {
        run("Nowhere")

        verify(player).sendMessage("${RED}CommandFactionAllyInvalidTarget")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun ally_needsTheRequestAllianceRolePermission() {
        `when`(role.hasPermission(north, requestAlliance)).thenReturn(false)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyNoFactionPermission")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun ally_isRefusedWhenTheSenderHasNoRole() {
        `when`(north.getRole(senderId)).thenReturn(null)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyNoFactionPermission")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun ally_isRefusedOutsideAFaction() {
        `when`(factionService.getFaction(senderId)).thenReturn(null)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyMustBeInAFaction")
        verifyNoInteractions(relationshipService)
    }

    @Test
    fun ally_needsTheBukkitPermission() {
        `when`(player.hasPermission("mf.ally")).thenReturn(false)

        run("South")

        verify(player).sendMessage("${RED}CommandFactionAllyNoPermission")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun ally_withoutArgumentsShowsUsage() {
        run()

        verify(player).sendMessage("${RED}CommandFactionAllyUsage")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun ally_isRefusedForTheConsole() {
        val console = mock(CommandSender::class.java)
        `when`(console.hasPermission("mf.ally")).thenReturn(true)

        MfFactionAllyCommand(plugin).onCommand(console, mock(Command::class.java), "label", arrayOf("South"))

        verify(console).sendMessage("${RED}CommandFactionAllyNotAPlayer")
        verifyNoInteractions(scheduler)
    }

    @Test
    fun tabComplete_suggestsFactionsByCaseInsensitivePrefix() {
        val factions = listOf(north, south)
        `when`(factionService.factions).thenReturn(factions)
        val command = MfFactionAllyCommand(plugin)

        assertEquals(listOf("South"), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf("so")))
        assertEquals(listOf("North", "South"), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf()))
        assertEquals(emptyList<String>(), command.onTabComplete(player, mock(Command::class.java), "label", arrayOf("South", "x")))
    }

    private fun run(vararg args: String) {
        MfFactionAllyCommand(plugin).onCommand(player, mock(Command::class.java), "label", arrayOf(*args))
    }

    private fun requireApproval() = config.set("factions.allyDeclarationRequiresApproval", true)

    private fun online(vararg players: Player) {
        `when`(server.onlinePlayers).thenAnswer { players.toList() }
    }

    private fun save(relationship: MfFactionRelationship) = if (saveFails) {
        Failure(ServiceFailure(GENERAL, "relationship", RuntimeException("database is down")))
    } else {
        saved.add(relationship)
        Success(relationship)
    }

    private fun relate(from: MfFaction, to: MfFaction, type: MfFactionRelationshipType) {
        // Built before stubbing: reading the faction mocks inside `when(...)` would interrupt the stubbing.
        val fromId = from.id
        val toId = to.id
        val relationship = MfFactionRelationship(factionId = fromId, targetId = toId, type = type)
        `when`(relationshipService.getRelationships(fromId, toId)).thenReturn(listOf(relationship))
    }

    private fun assertAllianceSaved(from: MfFaction, to: MfFaction) {
        val relationship = saved.single()
        assertEquals(from.id, relationship.factionId)
        assertEquals(to.id, relationship.targetId)
        assertEquals(ALLY, relationship.type)
    }

    private fun assertNothingChanged() {
        assertEquals(emptyList<MfFactionRelationship>(), saved)
        assertNobodyNotified()
    }

    private fun assertNobodyNotified() {
        verify(north, never()).sendMessage(anyString(), anyString())
        verify(south, never()).sendMessage(anyString(), anyString())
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
}
