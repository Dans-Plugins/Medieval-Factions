package com.dansplugins.factionsystem.command.faction.role

import com.dansplugins.factionsystem.MedievalFactions
import com.dansplugins.factionsystem.faction.MfFaction
import com.dansplugins.factionsystem.faction.MfFactionMember
import com.dansplugins.factionsystem.faction.MfFactionService
import com.dansplugins.factionsystem.faction.flag.MfFlagValues
import com.dansplugins.factionsystem.faction.permission.MfFactionPermissions
import com.dansplugins.factionsystem.faction.role.MfFactionRole
import com.dansplugins.factionsystem.faction.role.MfFactionRoleId
import com.dansplugins.factionsystem.faction.role.MfFactionRoles
import com.dansplugins.factionsystem.lang.Language
import com.dansplugins.factionsystem.player.MfPlayer
import com.dansplugins.factionsystem.player.MfPlayerId
import com.dansplugins.factionsystem.player.MfPlayerService
import com.dansplugins.factionsystem.service.Services
import dev.forkhandles.result4k.Success
import org.bukkit.OfflinePlayer
import org.bukkit.Server
import org.bukkit.command.Command
import org.bukkit.entity.Player
import org.bukkit.scheduler.BukkitScheduler
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.util.UUID
import java.util.logging.Logger
import kotlin.test.assertEquals

/**
 * `/faction role set <player> <role>` under the default roles, for a faction created by this version (role
 * management saved as denied) and for one loaded from a 7.0.0-or-older save (role management saved as allowed).
 * Changing a member's role needs SET_MEMBER_ROLE for the role they hold now as well as for the new one, so the
 * Member role cannot touch anyone and the Officer role cannot move the owner.
 */
class MfFactionRoleSetCommandTest {
    private lateinit var plugin: MedievalFactions
    private lateinit var permissions: MfFactionPermissions
    private lateinit var factionService: MfFactionService
    private lateinit var playerService: MfPlayerService
    private lateinit var server: Server
    private var saved: MfFaction? = null

    private val memberId = MfFactionRoleId("member")
    private val officerId = MfFactionRoleId("officer")
    private val ownerId = MfFactionRoleId("owner")

    private val ownerPlayer = MfPlayer(MfPlayerId(UUID.randomUUID().toString()))
    private val officerPlayer = MfPlayer(MfPlayerId(UUID.randomUUID().toString()))
    private val memberPlayer = MfPlayer(MfPlayerId(UUID.randomUUID().toString()))
    private val otherMemberPlayer = MfPlayer(MfPlayerId(UUID.randomUUID().toString()))

    @BeforeEach
    fun setUp() {
        saved = null
        plugin = mock(MedievalFactions::class.java)
        `when`(plugin.logger).thenReturn(mock(Logger::class.java))
        val language = mock(Language::class.java) { invocation -> invocation.arguments.firstOrNull() as? String ?: "" }
        `when`(plugin.language).thenReturn(language)
        permissions = MfFactionPermissions(plugin)
        `when`(plugin.factionPermissions).thenReturn(permissions)

        server = mock(Server::class.java)
        `when`(plugin.server).thenReturn(server)
        val scheduler = mock(BukkitScheduler::class.java)
        `when`(server.scheduler).thenReturn(scheduler)
        `when`(scheduler.runTaskAsynchronously(eq(plugin), any(Runnable::class.java))).thenAnswer { invocation ->
            (invocation.arguments[1] as Runnable).run()
            null
        }

        val services = mock(Services::class.java)
        `when`(plugin.services).thenReturn(services)
        factionService = mock(MfFactionService::class.java)
        `when`(services.factionService).thenReturn(factionService)
        playerService = mock(MfPlayerService::class.java)
        `when`(services.playerService).thenReturn(playerService)
    }

    // The role-scoped grants of MfFactionRoles.defaults: the Officer manages the Member role, the Owner every role.
    private fun roles(): MfFactionRoles {
        val member = MfFactionRole(plugin, id = memberId, name = "Member")
        val officer = MfFactionRole(
            plugin,
            id = officerId,
            name = "Officer",
            permissionsByName = mapOf(
                "VIEW_ROLE(member)" to true,
                "MODIFY_ROLE(member)" to true,
                "DELETE_ROLE(member)" to true,
                "SET_MEMBER_ROLE(member)" to true
            )
        )
        val owner = MfFactionRole(
            plugin,
            id = ownerId,
            name = "Owner",
            permissionsByName = listOf(memberId, officerId, ownerId).flatMap { id ->
                listOf("VIEW_ROLE", "MODIFY_ROLE", "SET_MEMBER_ROLE", "DELETE_ROLE").map { "$it(${id.value})" to true }
            }.toMap()
        )
        return MfFactionRoles(memberId, listOf(owner, officer, member))
    }

    /** `default_permissions` as saved at creation: 7.0.0 and older saved role management as allowed. */
    private fun savedDefaults(roleManagementAllowed: Boolean) = listOf(memberId, officerId, ownerId).flatMap { id ->
        listOf(
            "VIEW_ROLE(${id.value})" to true,
            "MODIFY_ROLE(${id.value})" to roleManagementAllowed,
            "SET_MEMBER_ROLE(${id.value})" to roleManagementAllowed,
            "DELETE_ROLE(${id.value})" to roleManagementAllowed
        )
    }.toMap()

    private fun faction(roleManagementSavedAllowed: Boolean): MfFaction {
        val roles = roles()
        return MfFaction(
            plugin,
            name = "Keep",
            flags = MfFlagValues(plugin, emptyMap()),
            members = listOf(
                MfFactionMember(ownerPlayer.id, roles.getRole(ownerId)!!),
                MfFactionMember(officerPlayer.id, roles.getRole(officerId)!!),
                MfFactionMember(memberPlayer.id, roles.getRole(memberId)!!),
                MfFactionMember(otherMemberPlayer.id, roles.getRole(memberId)!!)
            ),
            roles = roles,
            defaultPermissionsByName = savedDefaults(roleManagementSavedAllowed)
        )
    }

    private fun stage(faction: MfFaction, sender: MfPlayer, targetName: String, target: MfPlayer): Player {
        val player = mock(Player::class.java)
        `when`(player.hasPermission("mf.role.set")).thenReturn(true)
        `when`(playerService.getPlayer(player)).thenReturn(sender)
        val offlineTarget = mock(OfflinePlayer::class.java)
        `when`(offlineTarget.isOnline).thenReturn(true)
        `when`(offlineTarget.name).thenReturn(targetName)
        `when`(server.getOfflinePlayer(targetName)).thenReturn(offlineTarget)
        `when`(playerService.getPlayer(offlineTarget)).thenReturn(target)
        `when`(factionService.getFaction(target.id)).thenReturn(faction)
        `when`(factionService.save(anyFaction())).thenAnswer { invocation ->
            saved = invocation.arguments[0] as MfFaction
            Success(saved)
        }
        return player
    }

    private fun run(player: Player, vararg args: String) =
        MfFactionRoleSetCommand(plugin).onCommand(player, mock(Command::class.java), "set", arrayOf(*args))

    private fun <T> anyFaction(): T {
        ArgumentMatchers.any<MfFaction>()
        @Suppress("UNCHECKED_CAST")
        return null as T
    }

    private fun savedFaction(): MfFaction = saved ?: throw AssertionError("the faction was not saved")

    private fun assertRefused(player: Player) {
        verify(factionService, never()).save(anyFaction())
        verify(player).sendMessage(ArgumentMatchers.contains("CommandFactionRoleSetNoFactionPermission"))
    }

    @Test
    fun aMemberCannotDemoteTheOwner() {
        listOf(false, true).forEach { savedAllowed ->
            setUp()
            val player = stage(faction(savedAllowed), memberPlayer, "Owner", ownerPlayer)
            run(player, "Owner", "Member")
            assertRefused(player)
        }
    }

    @Test
    fun aMemberCannotPromoteThemselvesOrOthers() {
        listOf(false, true).forEach { savedAllowed ->
            setUp()
            val player = stage(faction(savedAllowed), memberPlayer, "Other", otherMemberPlayer)
            run(player, "Other", "Owner")
            assertRefused(player)
        }
    }

    @Test
    fun anOfficerCannotDemoteTheOwner() {
        listOf(false, true).forEach { savedAllowed ->
            setUp()
            val player = stage(faction(savedAllowed), officerPlayer, "Owner", ownerPlayer)
            run(player, "Owner", "Member")
            assertRefused(player)
        }
    }

    @Test
    fun anOfficerCannotPromoteAMemberToOwner() {
        val player = stage(faction(false), officerPlayer, "Other", otherMemberPlayer)
        run(player, "Other", "Owner")
        assertRefused(player)
    }

    @Test
    fun theOwnerCanStillChangeRoles() {
        val player = stage(faction(false), ownerPlayer, "Officer", officerPlayer)
        run(player, "Officer", "Member")
        assertEquals(memberId, savedFaction().getRole(officerPlayer.id)!!.id)
    }

    @Test
    fun theOwnerCanStillPromoteAMember() {
        val player = stage(faction(true), ownerPlayer, "Member", memberPlayer)
        run(player, "Member", "Officer")
        assertEquals(officerId, savedFaction().getRole(memberPlayer.id)!!.id)
    }
}
