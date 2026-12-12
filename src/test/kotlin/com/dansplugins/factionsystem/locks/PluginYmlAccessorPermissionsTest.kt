package com.dansplugins.factionsystem.locks

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.yaml.snakeyaml.Yaml

/** Every accessor permission node the lock commands check must be declared in plugin.yml. */
class PluginYmlAccessorPermissionsTest {

    @Test
    fun `accessor permission nodes are declared with default true`() {
        val stream = javaClass.classLoader.getResourceAsStream("plugin.yml")
        assertNotNull(stream)
        val root = Yaml().load<Map<String, Any>>(stream)

        @Suppress("UNCHECKED_CAST")
        val permissions = root["permissions"] as Map<String, Map<String, Any>>
        listOf(
            "mf.accessors.list",
            "mf.accessors.add",
            "mf.grantaccess",
            "mf.accessors.remove",
            "mf.revokeaccess"
        ).forEach { node ->
            assertNotNull(permissions[node], "$node is not declared in plugin.yml")
            assertEquals(true, permissions[node]?.get("default"), "$node default")
        }
        // mf.checkaccess is op by default so servers that deny only mf.accessors.list keep that denial.
        assertNotNull(permissions["mf.checkaccess"], "mf.checkaccess is not declared in plugin.yml")
        assertEquals("op", permissions["mf.checkaccess"]?.get("default"), "mf.checkaccess default")
    }
}
