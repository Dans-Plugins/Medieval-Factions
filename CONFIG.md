# Medieval Factions - Configuration Guide

This document provides detailed information about all configuration options available in Medieval Factions.

## Table of Contents
- [General Settings](#general-settings)
- [Storage Configuration](#storage-configuration)
  - [Database Storage](#database-storage)
  - [JSON Storage](#json-storage)
  - [Migrating Between Storage Types](#migrating-between-storage-types)
- [Player Power System](#player-power-system)
- [Wilderness Settings](#wilderness-settings)
- [PVP Settings](#pvp-settings)
- [Faction Settings](#faction-settings)
- [Faction Default Flags](#faction-default-flags)
- [Power Scoreboard](#power-scoreboard)
- [Chat Settings](#chat-settings)
- [Duels](#duels)
- [Dynmap Integration](#dynmap-integration)
- [Slimefun Integration](#slimefun-integration)
- [WorldGuard Integration](#worldguard-integration)
- [Gates](#gates)
- [Developer Options](#developer-options)
- [REST API](#rest-api)
- [DPC Community API](#dpc-community-api)
- [Usage Reporting](#usage-reporting)
- [Add-ons](#add-ons)
- [Update Check](#update-check)

## General Settings

### `version`
**Type:** String  
**Default:** `@version@` (auto-generated)  
**Description:** Plugin version number. This is automatically set during build and should not be modified manually.

### `language`
**Type:** String  
**Default:** `en-US`  
**Description:** Sets the default language for the plugin. The bundled language files are copied to `plugins/MedievalFactions/lang/` on first run and can be edited there; they are not overwritten on upgrade, so any message missing from an on-disk file is taken from the translation bundled in the plugin jar.  
**Available Values:** `en-US`, `en-GB`, `fr-FR`, `de-DE`, `pt-BR` (bundled); other locales work if a matching `lang_<locale>.properties` file is added to the `lang` folder.

## Storage Configuration

Medieval Factions supports two storage backends: **Database** (default) and **JSON**. You can choose which one to use based on your server's needs.

### `storage.type`
**Type:** String  
**Default:** `database`  
**Description:** Determines which storage backend to use for persisting faction data.  
**Available Values:**
- `database` - Uses a SQL database (embedded H2 by default, or a MariaDB/MySQL server)
- `json` - Uses JSON files stored on disk

**When to use JSON:**
- Simpler server setups without database requirements
- Easier data inspection and manual editing (be careful!)
- Better portability for backups
- Smaller servers with fewer players

**When to use Database:**
- Larger servers with many players and factions
- Better performance for complex queries
- Concurrent access from multiple servers (with a MariaDB/MySQL server)
- Professional production environments

### Database Storage

When `storage.type` is set to `database`, the following options apply:

### `database.url`
**Type:** String  
**Default:** `jdbc:h2:./medieval_factions_db;AUTO_SERVER=true;MODE=MYSQL;DATABASE_TO_UPPER=false`  
**Description:** JDBC connection URL for the database.  
**Examples:**
- H2 (default): `jdbc:h2:./medieval_factions_db;AUTO_SERVER=true;MODE=MYSQL;DATABASE_TO_UPPER=false`
- MariaDB or MySQL server: `jdbc:mariadb://localhost:3306/medievalfactions`

The plugin bundles two JDBC drivers: H2 and the MariaDB Connector/J. The MariaDB driver is
used for both MariaDB and MySQL servers, so the URL for either starts with `jdbc:mariadb://`
(that driver only accepts a `jdbc:mysql://` URL with `?permitMysqlScheme` appended). No PostgreSQL driver is bundled, so a
`jdbc:postgresql://` URL fails at startup.

The database is closed explicitly when the plugin disables. For an H2 URL that does not use
`AUTO_SERVER=true` the plugin also appends `;DB_CLOSE_ON_EXIT=FALSE` (unless the setting is
already present), so H2 registers no shutdown hook of its own — such a hook would run after
the server has unloaded the plugin, and fail. H2 does not allow that setting together with
`AUTO_SERVER=true`, so the default URL is left as it is.

`AUTO_SERVER=true` makes H2 start a small TCP server so that anything else can open the database
file while the server runs: add-on plugins that bundle their own H2 and share
`medieval_factions_db` (such as Currencies), and outside tools such as the H2 console (see
[DATABASE_QUERYING.md](DATABASE_QUERYING.md)). To do that, H2 resolves the host's own name. If that
name does not resolve (as on some containers and hosting panels, where it fails with H2 error
90028), the plugin opens the same database file without `AUTO_SERVER`, logs a warning, and
carries on. In that mode nothing else can open the file while the server runs, so an add-on that
shares it fails to connect. To restore sharing, make the host name resolve (for example by adding
it to `/etc/hosts`). If nothing else needs the file, removing `AUTO_SERVER=true` from the URL also
silences the warning.

### `database.dialect`
**Type:** String  
**Default:** `H2`  
**Description:** SQL dialect to use. Must match your database type.  
**Available Values:** `H2`, `MYSQL`, `MARIADB` (case-insensitive; `MySQL` and `MariaDB` are accepted spellings)

### `database.username`
**Type:** String  
**Default:** `sa`  
**Description:** Database username for authentication.

### `database.password`
**Type:** String  
**Default:** `` (empty)  
**Description:** Database password for authentication.  
**Security Note:** Consider using environment variables or secure storage for production passwords.

### Connection pool settings (`hikaricp.properties`)
**Type:** Optional file, `plugins/MedievalFactions/hikaricp.properties`  
**Default:** No file. The plugin does not create one, and without it the connection pool uses HikariCP's own defaults, as it always has.  
**Description:** Any [HikariCP setting](https://github.com/brettwooldridge/HikariCP#gear-configuration-knobs-baby) can be tuned by putting it in this file, one `name=value` per line. Settings for the JDBC driver itself take a `dataSource.` prefix. `database.url` in `config.yml` always takes precedence over `jdbcUrl` in the file, and `database.username` / `database.password` take precedence over `username` / `password` when they are set in `config.yml`. The file is read when the plugin enables and by `/mf migrate`. A setting HikariCP does not recognise stops the database from opening, with HikariCP's error in the server log, rather than being silently ignored.

```properties
maximumPoolSize=5
connectionTimeout=10000
maxLifetime=1800000
dataSource.cachePrepStmts=true
```

How the pool settings are put together when the database is opened:

```mermaid
flowchart TD
    A[Plugin enables or /mf migrate runs] --> B{hikaricp.properties<br/>in the data folder?}
    B -- no --> C[HikariCP defaults, as before]
    B -- yes --> D[Every setting in the file]
    D --> E{Unknown setting name?}
    E -- yes --> F[HikariCP error in the log;<br/>the database does not open]
    E -- no --> G[Apply config.yml over it]
    C --> G
    G --> H[jdbcUrl = database.url, always]
    H --> I{database.username / password<br/>set in config.yml?}
    I -- yes --> J[config.yml values win]
    I -- no --> K[Values from the file, if any, are kept]
    J --> L[Open the pool]
    K --> L
```

### JSON Storage

When `storage.type` is set to `json`, the following options apply:

### `storage.json.path`
**Type:** String  
**Default:** `./medieval_factions_data`  
**Description:** Directory path where JSON files will be stored. Can be relative or absolute.  
**Examples:**
- Relative path: `./medieval_factions_data`
- Absolute path: `/var/minecraft/data/medieval_factions`

**Important Notes:**
- Ensure the server has read/write permissions for this directory
- Regular backups are recommended for JSON storage
- `players.json` and `factions.json` are validated against a JSON schema before being written, so malformed data is rejected rather than persisted. The other entity files have no schema yet, and no file is schema-validated when read back
- Individual entity types are stored in separate JSON files (players.json, factions.json, etc.)
- If a file holds something that cannot be read back, it is copied aside as `<name>.corrupted.backup` and further writes to it are refused, so that its contents are not replaced by the empty data the failed read produced. That entity type behaves as though it holds nothing until the file is repaired or removed, and the failure is logged at `SEVERE`. Writes resume as soon as the file can be read again, without a restart

### Migrating Between Storage Types

Medieval Factions provides a migration command to transfer data between storage types. It's recommended to:

1. **Backup your data** before any migration
2. Run the migration command: `/mf migrate <type>`
   - `/mf migrate toJson` - Migrate from database to JSON
   - `/mf migrate toDatabase` - Migrate from JSON to database
3. Wait for the migration to complete (progress shown in command output)
4. Stop your server
5. Change `storage.type` to the desired backend (`json` or `database`)
6. Configure the target storage backend appropriately
7. Start your server

**Permission Required:** `mf.migrate` (for operators/admins)

The migration command initializes both storage backends, copies all data, and reports success or failure. It refuses to run if the target already contains data, and changes made by players while it runs may not be carried over — so run it with the server empty. Check the [Migration Guide](docs/MIGRATION_GUIDE.md) for detailed procedures and troubleshooting.

## Player Power System

The power system determines how much land a faction can claim and player impact in the world.

### `players.initialPower`
**Type:** Integer  
**Default:** `5`  
**Description:** The amount of power a player starts with when joining the server.  
**Range:** Any positive integer

### `players.maxPower`
**Type:** Integer  
**Default:** `20`  
**Description:** The maximum power a player can accumulate. Faction leaders use `players.leaderMaxPower` instead when it is set.  
**Range:** Any positive integer

### `players.leaderMaxPower`
**Type:** Number  
**Default:** Not set (commented out in `config.yml`)  
**Description:** A separate maximum power for faction leaders, the members holding their faction's `Owner` role (the role `/faction admin setleader` assigns; a faction can have several). When it is not set, leaders use `players.maxPower` like everyone else, so nothing changes until a server opts in. When it is set, it replaces `players.maxPower` for leaders everywhere a maximum applies: power gained over time, power gained on a kill, the highest value `/power set` accepts, the player max power shown by `/faction power` and the `%medievalfactions_faction_player_max_power%` and `%medievalfactions_faction_player_power_full%` placeholders, and the faction's maximum member power (which feeds its maximum power), which counts each leader at this value. Players in no faction always use `players.maxPower`. It may be higher or lower than `players.maxPower`.  
A player who stops being a leader (a role change, leaving the faction, or the faction being disbanded) keeps the power they had until the next scheduled power update (see `players.powerUpdateIntervalMinutes`); that update lowers anything above `players.maxPower` down to `players.maxPower`. Their power is lowered to the cap, never reset. The same happens to a leader above a `players.leaderMaxPower` that was lowered. Removing the setting again does not lower anyone: as when `players.maxPower` is lowered today, a player above the cap keeps that power, does not gain more, and decays to below it while offline.  
**Range:** Any number above 0; a value of 0 or less, or one that is not a number, counts as not set

### `players.minPower`
**Type:** Integer  
**Default:** `-5`  
**Description:** The minimum power a player can have.  
**Range:** Any negative integer or 0

### `players.hoursToReachMaxPower`
**Type:** Integer  
**Default:** `12`  
**Description:** Number of hours of playtime required to reach maximum power from initial power.  
**Range:** Any positive integer

### `players.hoursToReachMinPower`
**Type:** Integer  
**Default:** `72`  
**Description:** Number of hours an offline player takes to decay from the power they had at logout down to `players.minPower`. A faction's power is the sum of its members' power, so a faction whose members are all offline loses some power at every power update.  
**Range:** Any positive integer

### `players.powerUpdateIntervalMinutes`
**Type:** Integer  
**Default:** `15`  
**Description:** Minutes between scheduled power updates, the moment online players gain power and offline players lose it. Changing the interval changes how often power moves, not how fast: each update advances the gain and decay curves by the interval, so `hoursToReachMaxPower` and `hoursToReachMinPower` still hold. Takes effect after a server restart. A value of 0 or below falls back to 15.  
**Range:** Any positive integer

### `players.disablePowerGainOverTime`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, online players no longer gain power at each power update. Power still changes through deaths, kills (`powerLostOnDeath`, `powerGainedOnKill`) and `/power set`.  
**Values:** `true` or `false`

### `players.disablePowerDecayOverTime`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, offline players no longer lose power at each power update, so a faction whose members are all offline keeps its power.  
**Values:** `true` or `false`

**Fixed power.** To give every player a power value that only changes when an operator or another plugin sets it (for example a rank plugin that runs `power set <player> <amount>` from the console on each promotion), combine:

```yaml
players:
  disablePowerGainOverTime: true
  disablePowerDecayOverTime: true
  powerLostOnDeath: 0
  powerGainedOnKill: 0
```

### `players.powerLostOnDeath`
**Type:** Integer  
**Default:** `1`  
**Description:** Amount of power a player loses when they die.  
**Range:** Any positive integer or 0

### `players.powerGainedOnKill`
**Type:** Integer  
**Default:** `1`  
**Description:** Amount of power a player gains when they kill another player.  
**Range:** Any positive integer or 0

## Wilderness Settings

Controls behavior and alerts in unclaimed wilderness areas.

### `wilderness.color`
**Type:** String (hex color)  
**Default:** `#3e8e39`  
**Description:** The color used to represent wilderness on maps and in displays.  
**Format:** Hex color code (e.g., `#3e8e39`)

### `wilderness.interaction.prevent`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, prevents block interactions (buttons, levers, etc.) in wilderness. Only the block half of the interaction is refused when the held item cannot act on a block: eating, drinking, drawing a bow or a crossbow, throwing a snowball, an egg, an ender pearl, a trident or a potion, casting a fishing rod, raising a shield and using a spyglass or a goat horn all still work while looking at a block. Items that do act on the clicked block — a bucket, flint and steel, a hoe, an axe, a shovel, bone meal, an eye of ender, a firework rocket, a wind charge, or anything placeable — are refused outright, as are left-clicks and physical interactions.

### `wilderness.interaction.alert`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, sends an alert message when players interact with blocks in wilderness. No alert is sent for physical interactions (stepping on a pressure plate or tripwire, trampling farmland), which repeat every tick and would flood chat, nor when only the block half of the interaction was refused (see `wilderness.interaction.prevent`), because the player was using the held item rather than the block; the interaction is still prevented in both cases.

### `wilderness.place.prevent`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, prevents players from placing blocks in wilderness.

### `wilderness.place.alert`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, sends an alert when players place blocks in wilderness.

### `wilderness.break.prevent`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, prevents players from breaking blocks in wilderness.

### `wilderness.break.alert`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, sends an alert when players break blocks in wilderness.

## PVP Settings

Controls player vs player combat mechanics.

### `pvp.enabledForFactionlessPlayers`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, players without a faction can engage in PVP.

### `pvp.warRequiredForPlayersOfDifferentFactions`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, factions must be at war before their members can damage each other.

### `pvp.friendlyFire`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, faction members can damage each other in every faction. When `false`, each faction's `allowFriendlyFire` flag decides.

### `pvp.grantPowerToKillerIfVictimHasZeroPower`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, killing a player with zero or negative power still grants power to the killer.

### `pvp.enableWartimeBlockDestruction`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, members of a faction at war with a territory's owner can do anything there that the owner's members can: build, break blocks, set fire, and use blocks such as chests and doors (so also a gate's trigger). Factions not at war with the owner are unaffected.

## Faction Settings

### `factions.mobsSpawnInFactionTerritory`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `false`, prevents hostile mob spawning in faction territory (except for spawn reasons in allowedMobSpawnReasons).

### `factions.allowedMobSpawnReasons`
**Type:** List of Strings  
**Default:** See config.yml for full list  
**Description:** List of spawn reasons that are allowed even when `mobsSpawnInFactionTerritory` is false.  
**Common Values:**
- `BREEDING` - Allow breeding
- `SPAWNER` - Allow spawners
- `SPAWNER_EGG` - Allow spawn eggs
- `CUSTOM` - Allow custom spawns
- `NATURAL` - Allow natural spawns (not in default list)

### `factions.laddersPlaceableInEnemyFactionTerritory`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, players whose faction is at war with a territory's owner can place ladders in that territory (useful for sieges). It does not apply without a war: a faction that is not at war with the owner cannot place ladders there.

### `factions.wartimePlaceableBlocks`
**Type:** List of Strings  
**Default:** `[]` (empty)  
**Description:** List of block types (by Material name) that become placeable in enemy faction territory during war. Blocks listed here can be placed by an attacker whose faction is at war with the territory owner. The list also accepts the items behind the world-changing actions that are not block placements: `FLINT_AND_STEEL` and `FIRE_CHARGE` (setting fire), `BONE_MEAL`, boats, minecarts, `ARMOR_STAND`, `END_CRYSTAL`, `ITEM_FRAME`, `GLOW_ITEM_FRAME` and `PAINTING`. An attacker at war may use a listed item on enemy territory, with one exception: setting fire also places a `FIRE` block, which is checked as a block placement, so fire at war needs `FIRE` in the list as well as `FLINT_AND_STEEL`. With only `FLINT_AND_STEEL` listed, the attacker is told they cannot place blocks there. This was checked in game on Spigot 1.21.1 with the plugin-fixtures behaviour table (`wartimeFire` and `wartime` groups), on 7.0.0 and on the current development build; a fire charge is expected to need `FIRE` the same way, but that was not checked.  
**Example:**
```yaml
factions:
  wartimePlaceableBlocks:
    - SCAFFOLDING
    - TORCH
```

**Tags:** All three wartime lists also accept Minecraft block and item tags, written with a leading `#` and quoted in YAML, for example `'#minecraft:signs'` or `'#minecraft:doors'` (`'#signs'` is read as `#minecraft:signs`). A tag matches every material in it, including tags added by data packs, and an unknown tag matches nothing. Material names and tags can be mixed in one list:
```yaml
factions:
  wartimeInteractableBlocks:
    - '#minecraft:doors'
    - '#minecraft:buttons'
    - STONE_BUTTON
```

### `factions.wartimeBreakableBlocks`
**Type:** List of Strings  
**Default:** `[]` (empty)  
**Description:** List of block types (by Material name) that become breakable in enemy faction territory during war. Blocks listed here can be broken by an attacker whose faction is at war with the territory owner.  
**Example:**
```yaml
factions:
  wartimeBreakableBlocks:
    - SCAFFOLDING
```

### `factions.wartimeInteractableBlocks`
**Type:** List of Strings  
**Default:** `[]` (empty)  
**Description:** List of block types (by Material name) that become interactable in enemy faction territory during war. Blocks listed here can be interacted with (e.g., opened, pressed) by an attacker whose faction is at war with the territory owner.  
**Example:**
```yaml
factions:
  wartimeInteractableBlocks:
    - OAK_DOOR
    - IRON_DOOR
    - OAK_FENCE_GATE
    - STONE_BUTTON
```

### `factions.maxNameLength`
**Type:** Integer  
**Default:** `20`  
**Description:** Maximum length for faction names.  
**Range:** 1-255

### `factions.zeroPowerFactionsGetDisbanded`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, factions with zero or negative total power are automatically disbanded.

### `factions.leaderZeroPowerDisbandsFaction`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, a faction is disbanded when a member holding its `Owner` role (the role `/faction admin setleader` assigns, matched by name regardless of case) is brought to 0 power by a death. Only a death that takes the leader from above 0 to 0 counts: power lost while offline (`players.hoursToReachMinPower`), set with `/power set`, or already at 0 before the death never disbands a faction. With several `Owner` members, any one of them is enough. The disband goes through the same path as `/faction disband` (the `FactionDisbandEvent` is raised and can be cancelled by another plugin, claims and gates are released), the faction's members are notified, and the server log records which leader's death caused it. If `factions.zeroPowerFactionsGetDisbanded` already disbands the faction on that death, this setting adds nothing.

```mermaid
flowchart TD
    D[Player dies] --> L{Power lost on death?}
    L -- no --> X[Nothing]
    L -- yes --> Z{zeroPowerFactionsGetDisbanded<br/>and faction power <= 0?}
    Z -- yes --> DZ[Disband: faction at 0 power]
    Z -- no --> E{leaderZeroPowerDisbandsFaction?}
    E -- no --> X
    E -- yes --> O{"Victim has the Owner role,<br/>power was > 0 and is now <= 0?"}
    O -- no --> X
    O -- yes --> DL["Disband: FactionDisbandEvent,<br/>claims and gates released,<br/>members notified, logged"]
    P[Power cycle: offline decay] -.never checks.-> E
```

### `factions.minimumRivalryHours`
**Type:** Number  
**Default:** `0`  
**Description:** How many hours a rivalry named with `/f rival` must last before `/f unrival` can end it. `0` lets a rivalry be ended at any time.

### `factions.vassalPowerContributionMultiplier`
**Type:** Float  
**Default:** `0.75`  
**Description:** Multiplier for how much power vassals contribute to their liege.  
**Example:** With 0.75, a vassal with 100 power contributes 75 power to their liege.  
**Range:** 0.0 to 1.0

### `factions.nonMembersCanInteractWithDoors`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, non-faction members can open/close doors (including trapdoors and fence gates) in faction territory. It covers opening and closing only: using an item on a door, such as flint and steel while sneaking, is still refused.

### `factions.nonMembersCanInteractWithEntities`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, non-faction members can right-click entities in faction territory — minecarts (including chest and hopper minecarts), boats, item frames, armour stands, animals and the like. When `false`, those interactions are blocked for anyone without interaction rights in the claim, and the player is told why. Villager trading is not covered by this option: it is governed by the `protectVillagerTrade` faction flag instead. Wilderness is not covered either; see `wilderness.interaction.prevent`. Note that `true` is more permissive than releases before this option existed: armour stands were protected then, and setting this to `true` leaves them editable by non-members.

### `factions.allowHopperTransfersBetweenSameOwnerLocks`
**Type:** Boolean  
**Default:** `false`  
**Description:** Hoppers cannot move items into or out of a locked block. When `true`, a transfer is allowed if both blocks involved are locked and every lock on them belongs to the same player, so a player can lock a chest and the hoppers of their own sorter or storage system and still have items flow between them. A transfer between a locked block and an unlocked one (including a hopper minecart), or between blocks locked by different players, is still refused. Accessors added with `/accessors add` do not count: only the player who placed the lock does.

### `factions.allowBuildingEverywhere`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, anyone can place and break blocks anywhere: in every faction's territory, whatever its flags and relationships, and in the wilderness, whatever the `wilderness.place.prevent` and `wilderness.break.prevent` settings. It takes precedence over those options. Only placing and breaking blocks are opened up; everything else stays protected as configured, including opening chests and doors, buckets, setting fire, and right-clicking entities. Gate blocks still cannot be placed into or broken, and a locked block can still only be broken by its owner (or with `mf.force.unlock`), which unlocks it as usual.

```mermaid
flowchart TD
    A["Player places or breaks a block"] --> B{"Block is part of a gate?"}
    B -- yes --> R1["Refused"]
    B -- no --> C{"allowBuildingEverywhere?"}
    C -- no --> N["Normal territory and wilderness rules"]
    C -- yes --> D{"Breaking a block that<br/>another player has locked?"}
    D -- "yes, without mf.force.unlock" --> R2["Refused"]
    D -- no --> OK["Allowed (a lock of the breaker's own is removed)"]
```

### `factions.preventPortalGenerationInClaims`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, when a player travels through a nether portal and the game would generate the matching portal on the other side inside a faction's territory, the portal is not generated, unless the player could build in that territory anyway (a member, or someone the faction's flags or a war let build there) or is in bypass mode. The player is told whose territory stopped it. Existing portals are unaffected, and so are portals players light themselves. What the player experiences when the portal is refused (whether they are still moved to the other world) is decided by the server software, and has not been checked in game.

### `factions.maxClaimRadius`
**Type:** Integer  
**Default:** `3`  
**Description:** Maximum radius (in chunks) that can be claimed at once using `/f claim [radius]`.  
**Example:** A radius of 3 allows claiming a 7x7 chunk area (49 chunks total).

### `factions.limitLand`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, limits the amount of land a faction can claim based on their total power.

### `factions.claimPowerCost`
**Type:** Decimal  
**Default:** `1.0`  
**Description:** How much power each claimed chunk counts against the faction's power when `factions.limitLand` is `true`. A faction may claim another chunk only while the cost of all its claims, plus the new ones, does not exceed its power. At the default of `1.0` each chunk costs one power, which is how claiming worked before this option existed. A higher value makes land scarcer (at `2.0` a faction with 10 power can hold 5 chunks); a lower one makes it more plentiful. The same cost decides when an enemy faction holds more land than its power and so can be conquered during war. Negative values are treated as `0`, which makes claims free. Has no effect when `factions.limitLand` is `false`.  
**Note:** `/f power` and the Dynmap demesne line show a faction's claims against the number of chunks it could hold: the chunks it has, plus as many more as its unused power buys at the cost in the viewer's world (`/f power`) or the faction's home world (Dynmap; the world of its first claim if it has no home). The console uses `factions.claimPowerCost`. At the default cost of `1.0` that number is the faction's power rounded down, as before.

### `factions.claimPowerCostByWorld`
**Type:** Map of world name to Decimal  
**Default:** `{}` (empty; every world uses `factions.claimPowerCost`)  
**Description:** Overrides `factions.claimPowerCost` for individual worlds, for example to make land in the nether, where distances are shorter, cost more. A world not listed uses `factions.claimPowerCost`. To stop claiming in a world altogether, use `factions.blockedClaimWorlds` instead.  
**Example:**
```yaml
claimPowerCostByWorld:
  world_nether: 4.0
  world_the_end: 2.0
```

### `factions.contiguousClaims`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, requires all faction claims to be connected (adjacent) to existing claims.

### `factions.blockedClaimWorlds`
**Type:** List of Strings  
**Default:** `[]` (empty list)  
**Description:** List of world names where claiming is not allowed.  
**Example:** `["world_nether", "world_the_end"]`

### `factions.blockedClaimChunks`
**Type:** List of Strings  
**Default:** `[]` (empty list)  
**Description:** Chunks that can never be claimed, for example a server's spawn. Each entry is either a single chunk, `world:x:z`, or an inclusive rectangle of chunks, `world:x1:z1:x2:z2`. The numbers are chunk coordinates, not block coordinates (a block's chunk coordinate is its block coordinate divided by 16 and rounded down; the F3 debug screen shows it). `/f claim` (including a radius or `circle` claim), `/f claim fill` and auto-claiming all skip these chunks, and they cannot be conquered either. Chunks that were claimed before being listed stay claimed until they are unclaimed. Entries that do not match either form are ignored.  
**Example:** `["world:-2:-2:1:1", "world_nether:0:0"]` blocks the 4x4 chunks around the overworld origin and one chunk in the nether.

### `factions.maxClaimDistance`
**Type:** Integer  
**Default:** `-1` (no limit)  
**Description:** The furthest, in chunks, that a new claim may be from the faction's nearest existing claim in the same world. Distance is measured in a straight line between chunk coordinates (one chunk is 16 blocks). A claim of several chunks at once is allowed if any one of them is within the distance. A faction's first claim in a world is not limited. Applies to `/f claim`, conquering, and auto-claiming (auto-claiming is switched off when a chunk is too far). `-1` disables the limit.  
**Example:** `10` keeps every new claim within 160 blocks of the faction's existing land.

### `factions.preventConqueringSurroundedChunks`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, an enemy chunk that is surrounded on all four sides (north, south, east and west) by its owner's other claims cannot be conquered. Attackers have to take the chunks on the edge of the enemy's territory first and work inwards. The player is told why when every chunk they tried to take was refused for this reason.

#### How `/f claim` decides which chunks it takes

The claim options above are checked in this order for `/f claim` (any radius). `/f claim fill` follows the same steps without the contiguity and distance checks, and auto-claim applies the world, blocked-chunk, power, contiguity and distance checks to the chunk being walked into.

```mermaid
flowchart TD
    A["/f claim [radius]"] --> B{"World in<br/>blockedClaimWorlds?"}
    B -- yes --> R1["Refused: claims not allowed in this world"]
    B -- no --> C["Chunks in the radius"]
    C --> D["Drop chunks listed in blockedClaimChunks"]
    D --> E{"Chunk already<br/>claimed?"}
    E -- no --> K["Claimable"]
    E -- "yes, by an enemy" --> F{"preventConqueringSurroundedChunks<br/>and enclosed by its owner?"}
    F -- yes --> X["Skipped"]
    F -- no --> G{"At war, and the owner's power is no<br/>more than the claims it would keep?"}
    G -- yes --> K
    G -- no --> X
    K --> H{"Anything claimable?"}
    H -- no --> R2["Refused, saying why:<br/>surrounded, blocked, or nothing to claim"]
    H -- yes --> I{"limitLand and not<br/>enough power?"}
    I -- yes --> R3["Refused: demesne limit"]
    I -- no --> J{"contiguousClaims and<br/>not adjacent?"}
    J -- yes --> R4["Refused: not contiguous"]
    J -- no --> L{"Further than maxClaimDistance<br/>from the faction's claims?"}
    L -- yes --> R5["Refused: too far"]
    L -- no --> S["Chunks claimed"]
```

![Chat: a claim succeeds, a claim inside a blocked chunk is refused with "This chunk cannot be claimed.", and a claim six chunks away is refused with "New claims must be within 2 chunks of your faction's existing claims in this world."](docs/images/claims/claim-restrictions.png)

*`blockedClaimChunks: ["world:-16:-6:-15:-3"]` and `maxClaimDistance: 2`. A normal claim, then one inside the blocked rectangle, then one six chunks from the faction's land. Captured with scripted bot clients on a throwaway Spigot 1.21.1 test server running a pre-release build of Medieval Factions; the server's real chat output, drawn as Minecraft chat.*

### `factions.actionBarTerritoryIndicator`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, shows the name of the territory the player is standing in (a faction, or wilderness) in the action bar above the hotbar. The text is sent again every second for as long as the option is on, so it stays on screen and does not fade out; the `titleTerritory*` timings below do not apply to it. It is also sent when a player moves into territory held by a different faction, and when they join. The every-second refresh is set up at startup, so turning the option off takes effect after a restart.

### `factions.titleTerritoryIndicator`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, shows the territory's name (and the faction's description as a subtitle) as a title in the middle of the screen when a player moves into territory held by a different faction or into wilderness, and when they join. The title fades in, stays and fades out according to the three `titleTerritory*` timings below. A territory name that stays on screen without fading is the action bar indicator (`factions.actionBarTerritoryIndicator`), not this title.

### `factions.titleTerritoryFadeInLength`
**Type:** Integer  
**Default:** `5`  
**Description:** Duration (in ticks) for title fade-in animation.  
**Note:** 20 ticks = 1 second

### `factions.titleTerritoryDuration`
**Type:** Integer  
**Default:** `20`  
**Description:** Duration (in ticks) that the title remains on screen.  
**Note:** 20 ticks = 1 second

### `factions.titleTerritoryFadeOutLength`
**Type:** Integer  
**Default:** `5`  
**Description:** Duration (in ticks) for title fade-out animation.  
**Note:** 20 ticks = 1 second

### `factions.allowNeutrality`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, allows factions to set the `neutral` flag. War cannot be declared on a neutral faction, and a neutral faction cannot be invoked as an ally in a war. When `false`, the `neutral` flag is cleared on every faction that has it at the next startup.

### `factions.warDeclarationRequiresApproval`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, war declarations require moderator approval before taking effect. Players with the `mf.approve` permission can approve or deny pending war declarations using `/faction approve` and `/faction deny`. Players can optionally include a reason by appending `-- <reason>` after the faction name.

### `factions.truceDurationMinutes`
**Type:** Integer  
**Default:** `0`  
**Description:** Length of the truce, in minutes, that starts when two factions make peace (both sides have run `/faction makepeace`). During the truce neither faction can declare war on the other; `/faction declarewar` tells the player how many minutes are left. `0` or less turns truces off, which is the default, so existing servers see no change. Truce end times are kept in `truces.yml` in the plugin's data folder so that a restart does not end them. The truce is checked by `/faction declarewar`, by `/faction approve` for a pending war declaration (the request is kept, so it can be approved once the truce ends), and by `/faction invoke` when the ally being called in is under truce with the enemy. Operator commands that set relationships directly are not blocked.

![Chat: Founder declares war on Eastholm; Founder and Rival each run /f makepeace and the factions are at peace; Founder's second /f declarewar Eastholm is refused: You are in a truce with Eastholm and cannot declare war on them for another 30 minute(s)](docs/images/relations/truce.png)

*`truceDurationMinutes: 30`. Two factions go to war, both sides make peace, and a new declaration is refused with the minutes left. Each command is prefixed with the name of the bot that typed it. Captured with scripted bot clients on a throwaway Spigot 1.21.1 test server; the server's real chat output, drawn as Minecraft chat.*

### `factions.allyDeclarationRequiresApproval`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, alliance requests require moderator approval before taking effect. Players with the `mf.approve` permission can approve or deny pending alliance requests using `/faction approve` and `/faction deny`. Players can optionally include a reason by appending `-- <reason>` after the faction name.

### `factions.vassalizeDeclarationRequiresApproval`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, vassalization requests require moderator approval before taking effect. Players with the `mf.approve` permission can approve or deny pending vassalization requests using `/faction approve` and `/faction deny`. Players can optionally include a reason by appending `-- <reason>` after the faction name.

### `factions.factionlessFactionName`
**Type:** String  
**Default:** `Factionless`  
**Description:** Display name for players who are not in any faction.

### `factions.factionHomeTeleportDelay`
**Type:** Integer  
**Default:** `5`  
**Description:** Delay (in seconds) before teleporting to faction home.  
**Note:** Taking damage, teleporting by other means or logging out cancels the teleport. Walking does not.

### `factions.factionHomeTeleportCooldown`
**Type:** Integer  
**Default:** `0`  
**Description:** Seconds a player must wait after a completed `/faction home` teleport before using it again. `0` disables the cooldown. The cooldown is kept in memory, so a server restart clears it; logging out and back in does not.  
**Range:** Any non-negative integer

### `factions.respawnAtFactionHome`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, a player who dies respawns at their faction's home instead of the world spawn. Leaving the End is not affected. A bed or respawn anchor still takes priority, and players whose faction has no home (or whose home is in an unloaded world) respawn as usual.  
**Values:** `true` or `false`  
**Respawn-only homes:** the respawn does not check `mf.home` or the faction's `GO_HOME` role permission. To make dying the only way to reach the faction home, turn this on and take `mf.home` away from players in your permissions plugin, which blocks `/f home`. Use `mf.home` rather than `GO_HOME`, because each faction's owner controls its own role permissions.
**EssentialsX Spawn:** EssentialsX Spawn sets the respawn location too, and with its default `respawn-listener-priority: high` (in `plugins/Essentials/config.yml`) it does so after Medieval Factions, so players respawn at the EssentialsX spawn instead. Set `respawn-listener-priority` to `none` (or `lowest`) to let the faction home apply. When this option is on, Medieval Factions logs a warning at startup if EssentialsX Spawn is installed with any other value.

![Chat: /f sethome; /f home teleports to -183.5, 119, -55.5; a second /f home is refused with "You must wait 55 more seconds"; the player is moved away and killed, and the position read back after respawning is the faction home again](docs/images/faction-home/home-cooldown-respawn.png)

*`factionHomeTeleportCooldown: 60`, `factionHomeTeleportDelay: 1` and `respawnAtFactionHome: true`. The player's position is read back over the server console (`data get entity`) after the teleport, before the kill and after the respawn. Captured with a scripted bot client on a throwaway Spigot 1.21.1 test server; the server's real chat and console output, drawn as Minecraft chat. The build also had some still-open pull requests merged in, which do not touch faction homes.*

### `factions.clearHomeOnChunkLoss`
**Type:** Boolean
**Default:** `false`
**Description:** When `true`, a faction's home is removed as soon as the faction stops holding the chunk the home is in: the chunk is unclaimed (one chunk, by radius, by autounclaim or with `/f unclaimall`) or claimed by another faction, for example in a war. Members are told the home was removed, and offline members get the message as a notification. The faction can set a new home with `/f sethome` in land it still holds. When `false`, the home stays where it was set, even in land the faction no longer holds. Disbanding a faction is not affected.
**Values:** `true` or `false`
**Why turn it on:** with `factions.respawnAtFactionHome` on, a faction that has lost the land around its home can otherwise keep respawning inside territory another faction has taken.

### `factions.maxMembers`
**Type:** Integer  
**Default:** `-1`  
**Description:** Maximum number of members a faction can have.  
**Special Values:** `-1` = unlimited

### `factions.claimFillMaxChunks`
**Type:** Integer  
**Default:** `100`  
**Description:** Maximum number of chunks that can be filled with a single `/f claim fill` command.

### `factions.claimFillMaxDepth`
**Type:** Integer  
**Default:** `50`  
**Description:** Maximum recursion depth for the claim fill algorithm (prevents infinite loops).

### `factions.allowLeaderlessFactions`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, factions can exist without any members. When the last member leaves, the faction and its claims remain intact. Operators can create leaderless factions using `/faction admin create`.

## Faction Default Flags

These settings define the default values for faction flags when a new faction is created. Individual factions can override these with `/f flag set`.

### `factions.defaults.flags.alliesCanInteractWithLand`
**Type:** Boolean  
**Default:** `false`  
**Description:** Default setting for whether allied factions can interact with (build/break) in faction territory.

### `factions.defaults.flags.vassalageTreeCanInteractWithLand`
**Type:** Boolean  
**Default:** `false`  
**Description:** Default setting for whether members of a faction's vassals (its whole vassal tree) can interact with that faction's land.

### `factions.defaults.flags.liegeChainCanInteractWithLand`
**Type:** Boolean  
**Default:** `false`  
**Description:** Default setting for whether members of a faction's lieges (its whole liege chain) can interact with that faction's land.

### `factions.defaults.flags.neutral`
**Type:** Boolean  
**Default:** `false`  
**Description:** Default neutrality status for new factions.  
**Note:** Requires `factions.allowNeutrality` to be `true`.

### `factions.defaults.flags.color`
**Type:** String  
**Default:** `random`  
**Description:** Default color for new factions.  
**Values:** 
- `random` - Assigns a random color
- Hex color code (e.g., `#FF0000`)

### `factions.defaults.flags.allowFriendlyFire`
**Type:** Boolean  
**Default:** `false`  
**Description:** Default setting for whether faction members can damage each other. Has no effect while `pvp.friendlyFire` is `true`.

### `factions.defaults.flags.acceptBonusPower`
**Type:** Boolean  
**Default:** `true`  
**Description:** Default setting for whether the faction accepts bonus power from admins.

### `factions.defaults.flags.protectVillagerTrade`
**Type:** Boolean  
**Default:** `true`  
**Description:** Default setting for whether villager trading is protected in faction territory (non-members cannot trade).

### `factions.defaults.flags.enableMobProtection`
**Type:** Boolean  
**Default:** Not currently set in config.yml (uses hardcoded default of `false`)  
**Description:** Default setting for whether non-members are stopped from attacking non-hostile mobs (animals, villagers and the like) in faction territory. Hostile mobs are never protected. `MfFlags` reads this key, but the shipped `config.yml` does not list it, so unless it is added every faction starts with `false`.  
**Note:** Factions can still set this flag individually using `/f flag set enableMobProtection [true/false]`.

### `factions.defaults.flags.allowMobGriefing`
**Type:** Boolean  
**Default:** `true`  
**Description:** Default setting for whether mobs can change blocks in faction territory (endermen taking blocks, zombies breaking doors, ravagers and other mobs trampling crops and farmland, withers breaking blocks, sheep eating grass). Existing factions that never set the flag use this value. See `FACTION_FLAGS.md`.

### `factions.forcedFlags`
**Type:** List of flag names  
**Default:** `[]`  
**Description:** Flags that are fixed for every faction. A forced flag always reads as its value under `factions.defaults.flags`, whatever a faction set before, and `/faction flag set` refuses to change it, including for holders of `mf.force.flag`. The value each faction stored is left in place, so taking a flag off the list restores every faction's own setting. Names are case-insensitive; unknown names are ignored. `color` cannot be forced. Read at startup.  
**Example:**
```yaml
factions:
  defaults:
    flags:
      allowFriendlyFire: true
      neutral: false
  forcedFlags:
  - allowFriendlyFire
  - neutral
```

![Chat: /f flag set allowFriendlyFire true is refused with "The allowFriendlyFire flag is set by the server for every faction and cannot be changed."; /f flag list shows allowMobGriefing (Boolean): true](docs/images/flags/forced-flag.png)

*`forcedFlags: [allowFriendlyFire]`. Changing the forced flag is refused, and the new `allowMobGriefing` flag appears in `/f flag list` with its default. Captured with scripted bot clients on a throwaway Spigot 1.21.1 test server running a pre-release build of Medieval Factions; the server's real chat output, drawn as Minecraft chat.*

## Power Scoreboard

### `powerScoreboard.enabled`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, each online player sees a sidebar scoreboard with their own power and, if they are in a faction, the faction's power and max power. A player whose scoreboard has already been set by another plugin is left alone, so the sidebar never replaces a scoreboard Medieval Factions did not create. When the plugin is disabled, players showing the sidebar get the server's main scoreboard back. The setting is read at startup, so a change needs a restart.

| `language: en-US` | `language: de-DE` |
|---|---|
| ![Sidebar titled Power: Faction max power 20, Faction power 5, Your power 5](docs/images/power-scoreboard/sidebar-en.png) | ![Sidebar titled Macht: Max. Fraktionsmacht 20, Deine Macht 5, Fraktionsmacht 5](docs/images/power-scoreboard/sidebar-de.png) |

*The power sidebar of a faction's founder just after `/f create`, with `powerScoreboard.enabled: true`. Captured with a scripted bot client on a throwaway Spigot 1.21.1 test server running Medieval Factions 10.2.1-SNAPSHOT. The titles, lines and scores are the ones the server sent to the bot; the client sorts lines by score, highest first, so lines with equal scores can appear in either order.*

### `powerScoreboard.updateIntervalSeconds`
**Type:** Integer  
**Default:** `5`  
**Description:** How often, in seconds, the power scoreboard is refreshed. Values below `1` are treated as `1`. Only used when `powerScoreboard.enabled` is `true`.

## Chat Settings

### `chat.enableDefaultChatFormatting`
**Type:** Boolean  
**Default:** `true`  
**Description:** When `true`, enables Medieval Factions custom chat formatting.

### `chat.prefixWorlds`
**Type:** List of Strings  
**Default:** `[]` (empty list: everyone sees the prefix)  
**Description:** The worlds whose players see the faction prefix (`[FactionName]`, or the faction's prefix if it has one) that `chat.enableDefaultChatFormatting` adds to public chat. When the list is not empty, a player in any other world sees the same message without the prefix, in the format the message had before Medieval Factions added its prefix (the server's normal `<Player> message` unless another chat plugin changed it first). It is the reader's world that counts, not the speaker's. Useful on a multi-world server where factions only matter in some worlds. Faction, ally and vassal chat channels are not affected. Has no effect when `chat.enableDefaultChatFormatting` is `false`. A chat plugin that changes the message format after Medieval Factions has handled the message does not affect what players outside these worlds see.  
**Example:** `["Factions", "Factions_nether"]`

### `chat.faction.format`
**Type:** String  
**Default:** `&7[faction] [${factionColor}${faction}&7] [${role}] &f${displayName}: ${message}`  
**Description:** Format for faction-only chat messages.  
**Available Variables:**
- `${factionColor}` - Faction's color
- `${faction}` - Faction name
- `${role}` - Player's role
- `${rolePrefix}` - The prefix of the player's role, set with `/f role setprefix`, or nothing when the role has none
- `${displayName}` - Player's display name
- `${message}` - The chat message

**Role prefixes:** when the sender's role has a prefix (`/f role setprefix`), it is shown in front of `${displayName}` in all three channel formats, followed by a space, and the colour the format gives the name is restored after it. A format that contains `${rolePrefix}` puts the prefix there instead, and gets no second copy in front of the name. A role without a prefix, which is every role until one is set, leaves every message exactly as before. With `chat.enableDefaultChatFormatting` on, public chat shows the prefix between the faction tag and the name in the same way: `[Faction] [Knight] Alice: hello`.

```mermaid
flowchart TD
    M[Member sends a chat message] --> P{Role has a prefix?}
    P -- no --> U[Message formatted exactly as before]
    P -- yes --> C{Faction, ally or vassal channel?}
    C -- yes --> T{"Format contains ${rolePrefix}?"}
    T -- yes --> X["Prefix placed at ${rolePrefix}"]
    T -- no --> N["Prefix placed in front of ${displayName}"]
    C -- "no: public chat" --> D{chat.enableDefaultChatFormatting?}
    D -- yes --> F["[Faction] [Knight] Alice: message"]
    D -- no --> O[Message left to the server and other chat plugins]
```

### `chat.vassals.format`
**Type:** String  
**Default:** `&7[vassals] [${factionColor}${faction}&7] [${role}] &f${displayName}: ${message}`  
**Description:** Format for vassal chat messages (chat between liege and vassals).

### `chat.allies.format`
**Type:** String  
**Default:** `&7[allies] [${factionColor}${faction}&7] [${role}] &f${displayName}: ${message}`  
**Description:** Format for ally chat messages (chat between allied factions).

### PlaceholderAPI placeholders in chat formats
When PlaceholderAPI is installed, placeholders provided by any registered expansion (for example `%someplugin_some_placeholder%`) may be used in the chat formats above, alongside the `${...}` variables listed. They are resolved for the player sending the message. Only the configured format string itself is resolved — a `%...%` sequence typed into a chat message, or contained in a player's display name, is left as literal text, so players cannot expand placeholders through chat. Colour codes are translated afterwards, so a placeholder that returns `&`-codes is coloured as expected. When PlaceholderAPI is not installed, such text is left exactly as written.

## Duels

### `duels.duration`
**Type:** Duration (ISO-8601)  
**Default:** `PT2M`  
**Description:** Duration of duels before they are automatically concluded.  
**Format:** ISO-8601 duration format
- `PT2M` = 2 minutes
- `PT5M` = 5 minutes
- `PT1H` = 1 hour

### `duels.notificationDistance`
**Type:** Integer  
**Default:** `64`  
**Description:** Distance (in blocks) within which players are notified of nearby duels.

## Dynmap Integration

Dynmap integration allows faction claims to be displayed on a dynamic web map.

### `dynmap.enableDynmapIntegration`
**Type:** Boolean  
**Default:** `true`  
**Description:** Enables or disables Dynmap integration.  
**Note:** Requires Dynmap plugin to be installed.

### `dynmap.showRealms`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows realm information on the map.

### `dynmap.showDescription`
**Type:** Boolean  
**Default:** `true`  
**Description:** Shows faction descriptions in map popups.

### `dynmap.showMembers`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows faction member count in map popups.

### `dynmap.showLiege`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows faction's liege in map popups.

### `dynmap.showVassals`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows faction's vassals in map popups.

### `dynmap.showAllies`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows faction's allies in map popups.

### `dynmap.showAtWarWith`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows factions that this faction is at war with in map popups.

### `dynmap.showPower`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows faction power in map popups.

### `dynmap.showDemesne`
**Type:** Boolean  
**Default:** `false`  
**Description:** Shows demesne information in map popups.

### `dynmap.onlyRenderTerritoriesUponStartup`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true`, only renders territories once at startup instead of updating dynamically.

### `dynmap.debug`
**Type:** Boolean  
**Default:** `false`  
**Description:** Enables debug logging for Dynmap integration.

### `dynmap.fillClaims`
**Type:** Boolean  
**Default:** `true`  
**Description:** Whether to fill faction territories with color.  
**Values:**
- `true` - Fill entire territory with color (more visible)
- `false` - Only show border lines (better performance)

### `dynmap.fillOpacity`
**Type:** Float  
**Default:** `0.35`  
**Description:** Controls transparency of territory fill color.  
**Range:** 0.0 (invisible) to 1.0 (solid)

## Slimefun Integration

Slimefun checks with every protection plugin it knows before a player uses, breaks or places one of its blocks or items. With this option on, Medieval Factions registers itself with Slimefun as one of those plugins, so outsiders cannot use or break Slimefun machines in claimed land (#1750). It needs Slimefun installed and does nothing without it; Medieval Factions loads and runs normally when Slimefun is absent.

Slimefun's checks follow the rules Medieval Factions already applies to ordinary blocks; no new option decides who may do what:

```mermaid
flowchart TD
    A[Slimefun asks: may this player do this here?] --> B{slimefun.protection.enabled?}
    B -- false --> Y[Allowed: Medieval Factions does not object]
    B -- true --> C{Attack on a player?}
    C -- yes --> Y2[Allowed here; Medieval Factions' PvP rules<br/>decide when the damage happens]
    C -- no --> D{Location claimed?}
    D -- no, wilderness --> Y
    D -- yes --> M{Attack on a mob, and the claim's faction<br/>has enableMobProtection off?}
    M -- yes --> Y
    M -- no --> E{"Same claim rules as ordinary blocks:<br/>member, vassal/liege flags, alliesCanInteractWithLand,<br/>at war with pvp.enableWartimeBlockDestruction"}
    E -- allowed --> Y
    E -- not allowed --> F{Bypass on and mf.bypass?}
    F -- yes --> Y
    F -- no --> G{"Break: block in factions.wartimeBreakableBlocks?<br/>Use: door with factions.nonMembersCanInteractWithDoors,<br/>or block in factions.wartimeInteractableBlocks?"}
    G -- yes --> Y
    G -- no --> N[Refused by Slimefun]
```

### `slimefun.protection.enabled`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true` and Slimefun is installed, Medieval Factions registers a protection module with Slimefun. In claimed land, a player whom the claim rules above do not allow cannot use, break or place Slimefun blocks, or use Slimefun items on entities there. The wartime lists (`factions.wartimeBreakableBlocks`, `factions.wartimeInteractableBlocks`) and `factions.nonMembersCanInteractWithDoors` apply to Slimefun blocks by their block type, exactly as they do to ordinary blocks. Placing a Slimefun block is refused to outsiders even in wartime, because Slimefun does not say which block is being placed. Wilderness is not restricted. The option is read at startup, so a restart is needed after changing it. If it is on but Slimefun is not installed, a warning is logged at startup.

## WorldGuard Integration

These options keep factions from claiming land that WorldGuard already protects, such as spawn or a market (#1630). They need WorldGuard 7 installed and do nothing without it; Medieval Factions loads and runs normally when WorldGuard is absent. Existing claims are never changed: a chunk claimed before the option was turned on stays claimed.

When the option is on, every way of claiming checks each chunk: `/f claim` (with or without a radius), `/f claim square`, `/f claim rectangle`, `/f claim fill` and autoclaim (`/f claim auto`). A chunk counts as overlapping a region when any part of the region lies inside the chunk's full column, from the bottom of the world to the top. The world's `__global__` region is ignored.

```mermaid
flowchart TD
    A[Claim requested for a chunk] --> B{worldGuard.blockClaimsInRegions?}
    B -- false --> OK[Claim checks continue as before]
    B -- true --> C{WorldGuard installed?}
    C -- no --> OK
    C -- yes --> D{Any region overlaps the chunk column?<br/>__global__ ignored}
    D -- no --> OK
    D -- yes --> E{Every overlapping region exempt?<br/>listed in exemptRegions, or<br/>sets a flag in exemptFlags}
    E -- yes --> OK
    E -- no --> R[Chunk refused]
    R --> R1["/f claim, square, rectangle, fill: chunk skipped, player told;<br/>refused outright if every chunk is in a region"]
    R --> R2[Autoclaim: chunk silently skipped]
```

### `worldGuard.blockClaimsInRegions`
**Type:** Boolean  
**Default:** `false`  
**Description:** When `true` and WorldGuard is installed, new claims are refused in chunks that overlap a WorldGuard region. A radius or fill claim skips those chunks, claims the rest and tells the player how many were skipped. Autoclaim walks over them without claiming. If the option is on but WorldGuard is not installed, a warning is logged at startup and claiming is not restricted.

### `worldGuard.exemptRegions`
**Type:** List of Strings  
**Default:** `[]` (empty list)  
**Description:** IDs of WorldGuard regions that never block claims, matched without regard to case.  
**Example:** `["market", "farmland"]`

### `worldGuard.exemptFlags`
**Type:** List of Strings  
**Default:** `[]` (empty list)  
**Description:** A region that sets any of these WorldGuard flags never blocks claims. A state flag, such as `build`, only counts when it is set to `allow`; any other flag counts when it is set to any value. This lets regions that are open to building, or that carry a marker flag, stay claimable without listing each one.  
**Example:** `["build"]`

## Gates

Gates are structures that can be toggled open and closed by faction members.

### `gates.minHeight`
**Type:** Integer  
**Default:** `3`  
**Description:** Minimum height (in blocks) for a valid gate.

### `gates.maxBlocks`
**Type:** Integer  
**Default:** `64`  
**Description:** Maximum number of blocks that can make up a single gate.

### `gates.maxPerFaction`
**Type:** Integer  
**Default:** `5`  
**Description:** Maximum number of gates a single faction can create.

### `gates.maxRemoveDistance`
**Type:** Integer  
**Default:** `12`  
**Description:** Maximum distance (in blocks) from which a gate can be removed.

### `gates.restrictedBlocks`
**Type:** List of Strings (entries may be grouped into nested lists, which are flattened)  
**Default:** See config.yml for full list  
**Description:** List of block types that new gates cannot be made of (typically gravity-affected or fragile blocks). The list is checked only when a gate is created, for the gate's corner selections and every block in its area; the trigger block is not checked, so buttons, signs and tripwire hooks can still be triggers. Gates that already exist and are made of a listed block are loaded and kept as they are; one warning per gate (gate ID, faction ID, material) is logged at startup so that they can be rebuilt. No gate is changed or deleted because of this list.  
**Examples:** `SAND`, `GRAVEL`, `TORCH`, `LADDER`, etc.

## Developer Options

### `dev.enableDevCommands`
**Type:** Boolean  
**Default:** `false`  
**Description:** Enables developer commands for testing and debugging.  
**Note:** Should only be enabled in development environments.

---

## REST API

Settings for the plugin's embedded, read-only HTTP API, which exposes faction, player, relationship and claim data to other plugins and external tools (web dashboards, Discord bots, map renderers). Endpoints, response shapes and integration examples are documented in [API_USAGE.md](API_USAGE.md).
This API is **opt-in** and carries **no authentication**: access control is expected to come from the bind address and the host's firewall.

### `api.enabled`
**Type:** Boolean  
**Default:** `false`  
**Description:** Whether the plugin starts its HTTP server on enable. When `false`, no socket is opened and the other `api.*` settings are ignored. A server upgraded from a version without this section behaves as if it were `false` until the key is set.

### `api.host`
**Type:** String  
**Default:** `127.0.0.1`  
**Description:** The address the HTTP server binds to. The default accepts connections from the same machine only, which is the right setting for a local plugin, script or reverse proxy. Set `0.0.0.0` to listen on every interface — only do this behind a firewall or proxy, since the API itself does not authenticate callers.

### `api.port`
**Type:** Integer  
**Default:** `8080`  
**Description:** The TCP port the HTTP server listens on (`1`–`65535`). A value outside that range is logged as an error and the API is not started. Pick a port that nothing else on the host uses — `8080` is a common default for other services.

---

## DPC Community API

Settings for the DPC (Dans Plugins Community) API integration.
When enabled, the plugin periodically shares faction data with the DPC community website ([dansplugins.com](https://dansplugins.com)), allowing players and server owners to browse factions across the community.
This integration is **strictly opt-in**.

### `dpc-api.enabled`
**Type:** Boolean  
**Default:** `false`  
**Description:** Whether this server is opted in to sharing faction data with the DPC community. When `true`, the plugin will periodically push faction data to the DPC API.

### `dpc-api.url`
**Type:** String  
**Default:** `"https://api.dansplugins.com/api/v1/factions"`  
**Description:** The full endpoint URL of the DPC API. Note that the API is served from `api.dansplugins.com`, a different host from the `dansplugins.com` website — pointing this at the website returns the site's HTML 404 page rather than an API response. Include a port if the API runs on a non-standard port (e.g. `"https://api.dansplugins.com:8080/api/v1/factions"`).

### `dpc-api.key`
**Type:** String  
**Default:** `""`  
**Description:** The API key used to authenticate with the DPC API. To obtain a key, visit [dansplugins.com](https://dansplugins.com), create an account or sign in, then generate a key from your account page. Required for faction data to be submitted successfully.

### `dpc-api.server-id`
**Type:** String  
**Default:** `""`  
**Description:** A unique identifier for this server (e.g. `"my-survival-server"`). Used to identify your server in the DPC registry. Must be set before faction data can be synced. Allowed characters are letters, digits, dot, underscore, colon, and hyphen (`[A-Za-z0-9._:-]`); whitespace and other punctuation are rejected to prevent accidental near-duplicate registry partitions. Once you have started syncing under a given `server-id`, treat it as permanent — changing it strands all factions previously registered under the old id (they remain visible until manually removed).

### `dpc-api.login-reminder`
**Type:** Boolean  
**Default:** `true`  
**Description:** Whether to show a chat reminder to operators on login when the DPC API is not yet enabled. Set to `false` to suppress the reminder.

### `dpc-api.share-server-ip`
**Type:** Boolean  
**Default:** `false`  
**Description:** Whether to include the server IP address in the faction data sent to DPC. Enabling this allows your server to be advertised on the DPC website alongside your factions.

### `dpc-api.server-address`
**Type:** String  
**Default:** `""`  
**Description:** An explicit server address to include in the DPC API payload when `share-server-ip` is `true` (e.g. `"play.myserver.com:25565"`). If blank, the plugin auto-detects from the server binding (ip:port). Set this when your server is behind a proxy or when the bound IP doesn't match your public address.

### `dpc-api.discord-link`
**Type:** String  
**Default:** `""`  
**Description:** An optional Discord invite link to display on the DPC website alongside your faction data. Leave empty to omit. The link must start with `https://discord.gg/` or `https://discord.com/`; other formats are rejected at command time (and silently omitted from the sync payload if set directly in config.yml). Use `/mf dpc discord <link>` or `/mf dpc discord clear` to manage this value at runtime.

### `dpc-api.sync-interval-minutes`
**Type:** Integer  
**Default:** `10`  
**Description:** How often (in minutes) the plugin syncs faction data to the DPC API. Minimum value is 1 minute. Lower values mean more frequent updates but increase network traffic.

### DPC API troubleshooting

If a sync returns a non-2xx status, the plugin logs a `WARNING` with the
status code and a truncated response body to your server log. Common cases:

- **`401 Unauthorized`** — `dpc-api.key` is missing or wrong. Re-generate the
  key from your DPC account page (`https://dansplugins.com/account`).
- **`400 Bad Request`** — usually means `dpc-api.server-id` contains
  disallowed characters. Allowed characters are letters, digits, dot,
  underscore, colon, and hyphen.
- **`404 Not Found`** with an HTML body — `dpc-api.url` is pointing at the
  website rather than the API. The API host is `api.dansplugins.com`; the
  website answers every unknown `/api/...` path with its own 404 page.
- **`429` / `5xx`** — transient server-side issue; the next sync will retry.
  Failed requests never crash the plugin.

The DPC API server keeps a `last_synced_at` timestamp per faction and applies
several safety guards before marking missing-from-batch factions as
disbanded. If you see fewer disbands on the registry than expected (e.g. you
disbanded one of two factions and the other still appears active for a
cycle), that's the ratio guard at work — it's intentional and self-corrects
within one or two sync cycles. See the
[dpc-api README](https://github.com/Dans-Plugins/dansplugins-dot-com/blob/main/dpc-api/README.md#sync-safety-guards)
for the full server-side semantics.

---

## Usage Reporting

When the plugin is enabled, and each time one of its commands is used, a small event (plugin name, event name, plugin version and, for a command, its name) is sent to the author's trace server so it is known which plugins are actually in use. Each event also carries a random server ID (the `server-id` line in `plugins/trace/config.yml`) so servers can be counted; it identifies no person, account or IP address, and deleting the line gets a new one. Nothing else about players or the server is included: no player names, UUIDs, IPs, world names or server addresses. Sending happens off the main thread, never blocks a tick, and is dropped silently if the trace server cannot be reached.

This reporting is **on by default** and can be turned off. It is separate from the [DPC Community API](#dpc-community-api) integration, which shares faction data and is opt-in. The plugin says on every startup whether reporting is on, and why it is off. Two switches outside this file win over `usage-reporting.enabled`: `enabled: false` in `plugins/trace/config.yml` turns reporting off for every plugin on the server that reports to trace (the file is written by the first such plugin to start), and the environment variables `TRACE_USAGE_REPORTING=off` and `DO_NOT_TRACK=1` turn it off for the whole process. Details: https://danielstephenson.dev/usage-reporting.

### `usage-reporting.enabled`
**Type:** Boolean  
**Default:** `true`  
**Description:** Whether usage events are sent. Set to `false` to turn reporting off entirely. Other spellings of the block or the switch (`usage_reporting:`, `usageReporting:`, `enable: false`, `disabled: true`), or `usage-reporting: false`, also count as off.

### `usage-reporting.endpoint`
**Type:** String  
**Default:** `https://trace.danielstephenson.dev`  
**Description:** The trace server events are sent to. There is no reason to change this unless you run your own trace server.

### `usage-reporting.key`
**Type:** String  
**Default:** The plugin's own key, as shipped in `config.yml`  
**Description:** Identifies this plugin to the trace server, so reports are attributed to MedievalFactions and can be revoked as a group if they are ever abused. It is not a secret -- it ships in the bundled `config.yml` on every server that runs the plugin -- and it cannot do anything except report as this plugin. An empty key turns reporting off regardless of `usage-reporting.enabled`.

**Note:** A server upgraded from a version before this block existed still reports: the plugin reads the bundled defaults for any key its `config.yml` lacks, and copies them into the file on the next start.

---

## Add-ons

At startup, once every plugin has been enabled, Medieval Factions logs one console line naming the known add-ons and related plugins that are installed, for example `Add-ons detected: Currencies v3.0.0, Fiefs v0.12.1`, or `Add-ons detected: none; see /mf addons`. Operators can list all of them with [`/mf addons`](COMMANDS.md#faction-addons-or-mf-addons). The list ships inside the jar; nothing is downloaded.

### `addons.suggestions`
**Type:** Boolean  
**Default:** `true`  
**Description:** Set to `false` to turn off the startup line, and to make `/mf addons` list only the add-ons that are installed, without suggesting others. This setting does not affect the `installed_addons` bStats chart, which follows the usual bStats opt-out (`plugins/bStats/config.yml`).

---

## Update Check

Once per startup, off the main thread, the plugin makes one unauthenticated request to `https://api.github.com/repos/Dans-Plugins/Medieval-Factions/releases/latest`. If the latest published release is newer than the running version, one line goes to the console and to players with the `mf.updatenotice` permission (default: op) when they join, naming the new version, the release link and a short reason. Nothing about the server or its players is sent, and nothing is downloaded or installed. Failures (offline, timeout, rate limit) are silent and never delay startup. The environment variables `TRACE_USAGE_REPORTING=off` and `DO_NOT_TRACK=1` also turn the check off, and win over the setting below.

### `update-check.enabled`
**Type:** Boolean  
**Default:** `true`  
**Description:** Whether the plugin checks for a newer release on startup. Set to `false` to turn the check off. A server whose `config.yml` predates this key still checks: the plugin reads the bundled default and writes it into the file on the next start.

---

## Configuration Best Practices

1. **Backup First:** Always backup your config before making changes.
2. **Test Changes:** Test configuration changes on a development server before applying to production.
3. **Restart Required:** Most configuration changes require a server restart to take effect.
4. **YAML Syntax:** Ensure proper YAML syntax (indentation, quotes, etc.).
5. **Performance Impact:** Some settings (like Dynmap integration) may impact server performance.
6. **Balance:** Carefully balance power settings to ensure fair gameplay.

## Common Configuration Scenarios

### Peaceful Server
For a more peaceful, community-focused server:
```yaml
pvp.warRequiredForPlayersOfDifferentFactions: true
pvp.friendlyFire: false
pvp.enableWartimeBlockDestruction: false
factions.allowNeutrality: true
```

### Hardcore PVP Server
For intense PVP gameplay:
```yaml
pvp.warRequiredForPlayersOfDifferentFactions: false
pvp.enableWartimeBlockDestruction: true
players.powerLostOnDeath: 2
factions.zeroPowerFactionsGetDisbanded: true
```

### Performance Optimization
To improve server performance:
```yaml
dynmap.fillClaims: false
dynmap.onlyRenderTerritoriesUponStartup: true
factions.actionBarTerritoryIndicator: false
factions.titleTerritoryIndicator: true
```

### Realistic Medieval Setting
For a more realistic medieval experience:
```yaml
factions.laddersPlaceableInEnemyFactionTerritory: true
factions.vassalPowerContributionMultiplier: 0.75
pvp.warRequiredForPlayersOfDifferentFactions: true
factions.allowNeutrality: true
duels.duration: PT5M
```
