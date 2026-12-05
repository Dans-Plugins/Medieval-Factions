package com.dansplugins.factionsystem.faction

import com.dansplugins.factionsystem.MedievalFactions
import com.dansplugins.factionsystem.faction.permission.MfFactionPermissions
import com.dansplugins.factionsystem.faction.role.MfFactionRoleId
import com.dansplugins.factionsystem.jooq.Tables.MF_FACTION
import com.dansplugins.factionsystem.lang.Language
import com.dansplugins.factionsystem.player.MfPlayerId
import com.dansplugins.factionsystem.storage.json.JsonMfFactionRepository
import com.dansplugins.factionsystem.storage.json.JsonStorageManager
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.bukkit.Bukkit
import org.bukkit.plugin.PluginManager
import org.flywaydb.core.Flyway
import org.h2.jdbcx.JdbcDataSource
import org.jooq.JSON
import org.jooq.SQLDialect
import org.jooq.conf.Settings
import org.jooq.impl.DSL
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import java.io.File
import java.nio.file.Path
import java.util.UUID
import java.util.logging.Logger
import javax.sql.DataSource

/**
 * A faction saved by 7.0.0 (role management saved as allowed in its default permissions) is loaded by this version
 * from both storage backends. The default Member role must not manage roles; every explicit role setting, every other
 * saved default, the members and the roles must load exactly as saved; and a save may change only the three
 * role-management defaults, which it writes back as false.
 */
class RoleManagementUpgradeTest {

    @TempDir
    lateinit var tempDir: Path

    private val factionId = UUID.randomUUID().toString()
    private val ownerRoleId = UUID.randomUUID().toString()
    private val officerRoleId = UUID.randomUUID().toString()
    private val memberRoleId = UUID.randomUUID().toString()
    private val stewardRoleId = UUID.randomUUID().toString()
    private val roleIds = listOf(ownerRoleId, officerRoleId, memberRoleId, stewardRoleId)
    private val ownerId = UUID.randomUUID().toString()
    private val memberId = UUID.randomUUID().toString()
    private val stewardId = UUID.randomUUID().toString()

    private val roleManagement = listOf("SET_MEMBER_ROLE", "MODIFY_ROLE", "DELETE_ROLE")

    private fun plugin(): MedievalFactions {
        val plugin = mock(MedievalFactions::class.java)
        `when`(plugin.logger).thenReturn(Logger.getLogger("RoleManagementUpgradeTest"))
        `when`(plugin.dataFolder).thenReturn(tempDir.toFile())
        `when`(plugin.getResource("schemas/factions.json"))
            .thenAnswer { File("src/main/resources/schemas/factions.json").inputStream() }
        val language = mock(Language::class.java) { invocation -> invocation.arguments.firstOrNull() as? String ?: "" }
        `when`(plugin.language).thenReturn(language)
        val permissions = MfFactionPermissions(plugin)
        `when`(plugin.factionPermissions).thenReturn(permissions)
        return plugin
    }

    // Each role's own settings, as 7.0.0 saved them. The Steward role was granted SET_MEMBER_ROLE(member) explicitly.
    private val rolePermissions: Map<String, Map<String, Boolean>> = mapOf(
        ownerRoleId to roleIds.flatMap { id -> (roleManagement + "VIEW_ROLE").map { "$it($id)" to true } }.toMap() + ("CLAIM" to true),
        officerRoleId to (roleManagement + "VIEW_ROLE").associate { "$it($memberRoleId)" to true },
        memberRoleId to emptyMap(),
        stewardRoleId to mapOf("SET_MEMBER_ROLE($memberRoleId)" to true, "MODIFY_ROLE($memberRoleId)" to false)
    )
    private val roleNames = mapOf(ownerRoleId to "Owner", officerRoleId to "Officer", memberRoleId to "Member", stewardRoleId to "Steward")

    // The faction-wide defaults 7.0.0 saved at creation: role management allowed for every role.
    private val savedDefaults: Map<String, Boolean> =
        roleIds.flatMap { id -> (roleManagement + "VIEW_ROLE").map { "$it($id)" to true } }.toMap() +
            mapOf("CLAIM" to false, "INVITE" to true)

    private val expectedAfterSave: Map<String, Boolean> =
        savedDefaults.mapValues { (key, value) -> if (roleManagement.any { key.startsWith("$it(") }) false else value }

    private fun assertLoadedAsSaved(faction: MfFaction, plugin: MedievalFactions) {
        val permissions = plugin.factionPermissions
        val member = faction.getRole(MfPlayerId(memberId))!!
        val steward = faction.getRole(MfPlayerId(stewardId))!!
        val owner = faction.getRole(MfPlayerId(ownerId))!!
        roleIds.map(::MfFactionRoleId).forEach { id ->
            assertFalse(member.hasPermission(faction, permissions.setMemberRole(id)), "Member SET_MEMBER_ROLE(${id.value})")
            assertFalse(member.hasPermission(faction, permissions.modifyRole(id)), "Member MODIFY_ROLE(${id.value})")
            assertFalse(member.hasPermission(faction, permissions.deleteRole(id)), "Member DELETE_ROLE(${id.value})")
            assertTrue(member.hasPermission(faction, permissions.viewRole(id)), "Member VIEW_ROLE(${id.value})")
            assertTrue(owner.hasPermission(faction, permissions.setMemberRole(id)), "Owner SET_MEMBER_ROLE(${id.value})")
            assertTrue(owner.hasPermission(faction, permissions.deleteRole(id)), "Owner DELETE_ROLE(${id.value})")
        }
        // Explicit settings win over the faction-wide defaults, in both directions.
        assertTrue(steward.hasPermission(faction, permissions.setMemberRole(MfFactionRoleId(memberRoleId))))
        assertFalse(steward.hasPermission(faction, permissions.modifyRole(MfFactionRoleId(memberRoleId))))
        assertFalse(steward.hasPermission(faction, permissions.setMemberRole(MfFactionRoleId(ownerRoleId))))
        // Everything else loads as saved.
        assertEquals(savedDefaults, faction.defaultPermissionsByName)
        assertEquals(roleNames, faction.roles.associate { it.id.value to it.name })
        assertEquals(rolePermissions, faction.roles.associate { it.id.value to it.permissionsByName })
        assertEquals(
            mapOf(ownerId to ownerRoleId, memberId to memberRoleId, stewardId to stewardRoleId),
            faction.members.associate { it.playerId.value to it.role.id.value }
        )
        assertEquals(memberRoleId, faction.roles.defaultRoleId.value)
    }

    @Test
    fun `a factions json saved by 7_0_0 loads with role management denied to the Member role`() {
        val plugin = plugin()
        val gson = Gson()
        val roles = roleIds.map { mapOf("id" to it, "name" to roleNames[it], "permissionsByName" to rolePermissions[it]) }
        val file = File(tempDir.toFile(), "factions.json")
        file.writeText(
            gson.toJson(
                mapOf(
                    "factions" to listOf(
                        mapOf(
                            "id" to factionId, "version" to 4, "name" to "Old", "description" to "kept",
                            "members" to listOf(
                                mapOf("playerId" to ownerId, "roleId" to ownerRoleId),
                                mapOf("playerId" to memberId, "roleId" to memberRoleId),
                                mapOf("playerId" to stewardId, "roleId" to stewardRoleId)
                            ),
                            "invites" to emptyList<Any>(), "flags" to emptyMap<String, Any>(), "bonusPower" to 0.0,
                            "autoclaim" to false,
                            "roles" to mapOf("defaultRoleId" to memberRoleId, "roles" to roles),
                            "defaultPermissionsByName" to savedDefaults,
                            "applications" to emptyList<Any>()
                        )
                    )
                )
            )
        )
        val repository = JsonMfFactionRepository(plugin, JsonStorageManager(plugin, tempDir.toString()), gson)

        val loaded = repository.getFaction(MfFactionId(factionId))!!
        assertLoadedAsSaved(loaded, plugin)

        repository.upsert(loaded)
        val written = JsonParser.parseString(file.readText()).asJsonObject["factions"].asJsonArray.single().asJsonObject
        val writtenDefaults = written["defaultPermissionsByName"].asJsonObject.entrySet().associate { it.key to it.value.asBoolean }
        assertEquals(expectedAfterSave, writtenDefaults)
        val writtenRoles = written["roles"].asJsonObject["roles"].asJsonArray.associate { role ->
            role.asJsonObject["id"].asString to role.asJsonObject["permissionsByName"].asJsonObject.entrySet().associate { it.key to it.value.asBoolean }
        }
        assertEquals(rolePermissions, writtenRoles)
        assertEquals("kept", written["description"].asString)
        assertEquals(3, written["members"].asJsonArray.size())

        val reloaded = JsonMfFactionRepository(plugin, JsonStorageManager(plugin, tempDir.toString()), gson).getFaction(MfFactionId(factionId))!!
        assertEquals(expectedAfterSave, reloaded.defaultPermissionsByName)
        assertEquals(rolePermissions, reloaded.roles.associate { it.id.value to it.permissionsByName })
    }

    @Test
    fun `a database faction row saved by 7_0_0 loads with role management denied to the Member role`() {
        val plugin = plugin()
        val gson = Gson()
        val dataSource = JdbcDataSource().apply {
            setURL("jdbc:h2:mem:mf_${UUID.randomUUID()};MODE=MYSQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1")
        }
        // The schema 7.0.0 shipped with (V1-V8), a row in the shape it wrote, then this version's migrations.
        migrate(dataSource, target = "8")
        val rolesJson = gson.toJson(roleIds.map { mapOf("id" to it, "name" to roleNames[it], "permissions" to rolePermissions[it]) })
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                "insert into `mf_player`(`id`, `version`, `power`, `bypass_enabled`, `power_at_logout`) values (?, 1, 5, false, 5)"
            ).use { statement ->
                listOf(ownerId, memberId, stewardId).forEach { statement.setString(1, it); statement.executeUpdate() }
            }
        }
        // The JSON columns are written the way the repository writes them, through jOOQ's JSON binding.
        DSL.using(dataSource, SQLDialect.H2, Settings().withRenderSchema(false))
            .insertInto(MF_FACTION)
            .set(MF_FACTION.ID, factionId)
            .set(MF_FACTION.VERSION, 4)
            .set(MF_FACTION.NAME, "Old")
            .set(MF_FACTION.DESCRIPTION, "kept")
            .set(MF_FACTION.FLAGS, JSON.valueOf("{}"))
            .set(MF_FACTION.BONUS_POWER, 0.0)
            .set(MF_FACTION.AUTOCLAIM, false)
            .set(MF_FACTION.ROLES, JSON.valueOf(rolesJson))
            .set(MF_FACTION.DEFAULT_ROLE_ID, memberRoleId)
            .set(MF_FACTION.DEFAULT_PERMISSIONS, JSON.valueOf(gson.toJson(savedDefaults)))
            .execute()
        dataSource.connection.use { connection ->
            connection.prepareStatement("insert into `mf_faction_member`(`faction_id`, `player_id`, `role_id`) values (?, ?, ?)").use { statement ->
                listOf(ownerId to ownerRoleId, memberId to memberRoleId, stewardId to stewardRoleId).forEach { (player, role) ->
                    statement.setString(1, factionId)
                    statement.setString(2, player)
                    statement.setString(3, role)
                    statement.executeUpdate()
                }
            }
        }
        migrate(dataSource, target = null)

        val pluginManager = mock(PluginManager::class.java)
        `when`(pluginManager.getPlugin("MedievalFactions")).thenReturn(plugin)
        mockStatic(Bukkit::class.java).use { bukkit ->
            bukkit.`when`<PluginManager> { Bukkit.getPluginManager() }.thenReturn(pluginManager)
            val dsl = DSL.using(dataSource, SQLDialect.H2, Settings().withRenderSchema(false))
            val repository = JooqMfFactionRepository(plugin, dsl, gson)

            val loaded = repository.getFaction(MfFactionId(factionId))!!
            assertLoadedAsSaved(loaded, plugin)

            repository.upsert(loaded)
            val reloaded = repository.getFaction(MfFactionId(factionId))!!
            assertEquals(expectedAfterSave, reloaded.defaultPermissionsByName)
            assertEquals(rolePermissions, reloaded.roles.associate { it.id.value to it.permissionsByName })
            assertEquals(roleNames, reloaded.roles.associate { it.id.value to it.name })
            assertEquals("kept", reloaded.description)
            assertEquals(3, reloaded.members.size)
        }
    }

    private fun migrate(dataSource: DataSource, target: String?) {
        Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:com/dansplugins/factionsystem/db/migration")
            .table("mf_schema_history")
            .baselineOnMigrate(true)
            .baselineVersion("0")
            .validateOnMigrate(false)
            .apply { if (target != null) target(target) }
            .load()
            .migrate()
    }
}
