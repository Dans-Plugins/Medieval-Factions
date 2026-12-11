# Medieval Factions - Commands Reference

This document provides a comprehensive list of all commands available in the Medieval Factions plugin.

## Table of Contents
- [Command Aliases](#command-aliases)
- [General Commands](#general-commands)
- [Faction Management](#faction-management)
- [Territory & Claims](#territory--claims)
- [Diplomacy & Warfare](#diplomacy--warfare)
- [Vassalage System](#vassalage-system)
- [Roles & Permissions](#roles--permissions)
- [Laws](#laws)
- [Gates](#gates)
- [Locks & Access Control](#locks--access-control)
- [Duels](#duels)
- [Power System](#power-system)
- [Chat System](#chat-system)
- [Applications](#applications)
- [Moderator Approval](#moderator-approval)
- [Admin Commands](#admin-commands)
- [DPC Community API](#dpc-community-api)
- [Permission Groups](#permission-groups)

## Command Aliases

The main faction command can be accessed using any of the following aliases:
- `/faction`
- `/medievalfactions`
- `/mf`
- `/f`
- `/fraktion` (German)

Some `/f` subcommands also have shorter or alternative names:
- `/f ba` - same as `/f breakalliance`
- `/f dw` - same as `/f declarewar`
- `/f mp` - same as `/f makepeace`
- `/f vassalise` and `/f declinevassalisation` - British spellings of `/f vassalize` and `/f declinevassalization`
- `/f flags` - same as `/f flag`
- `/f rename [name]` - same as `/f set name [name]`
- `/f dev` - developer commands, only available when `dev.enableDevCommands` is `true` in `config.yml` (default: `false`)

## General Commands

### `/faction help` or `/f help`
**Permission:** `mf.help` (default: true)  
**Description:** Displays a list of helpful commands and usage information.  
**Usage:** `/f help`

### `/faction info [player|faction]` or `/f info [player|faction]`
**Permission:** `mf.info` (default: true)  
**Description:** Displays information about your faction.  
**Usage:** `/f info`  
**Notes:** With `mf.info.other` (default: true), an argument can be given to view another player's faction or a faction by name instead of your own; this also allows console usage.

### `/faction who [player]` or `/f who [player]`
**Permission:** `mf.who` (default: true)  
**Description:** Displays which faction a player belongs to. If no player is specified, shows your own faction.  
**Usage:** 
- `/f who` - View your own faction
- `/f who PlayerName` - View another player's faction

### `/faction list` or `/f list`
**Permission:** `mf.list` (default: true)  
**Description:** Lists all factions on the server.  
**Usage:** `/f list`

### `/faction members` or `/f members`
**Permission:** `mf.members` (default: true)  
**Description:** Displays all members of a faction.  
**Usage:** `/f members`

## Faction Management

### `/faction create [name]` or `/f create [name]`
**Permission:** `mf.create` (default: true)  
**Description:** Creates a new faction with the specified name.  
**Usage:** `/f create MyFaction`  
**Notes:** Faction names are limited to 20 characters by default (configurable).

### `/faction disband [faction]` or `/f disband [faction]`
**Permission:** `mf.disband` (default: true)  
**Description:** Disbands your faction. This action is irreversible.  
**Usage:** `/f disband`  
**Notes:** You must be the faction leader to disband the faction, and it must be down to a single member. All claimed land will be unclaimed. With `mf.disband.others` (default: op), a faction name can be given to disband any faction regardless of its member count (admin command).

### `/faction join [faction]` or `/f join [faction]`
**Permission:** `mf.join` (default: true)  
**Description:** Joins a faction that you have been invited to.  
**Usage:** `/f join FactionName`  
**Notes:** With `mf.force.join` (default: op), you can join a faction you were never invited to. Running `/f join FactionName` without an invite shows a clickable confirmation prompt instead of the "not invited" error; appending `-f` (`/f join FactionName -f`) skips the prompt and joins immediately.

### `/faction leave` or `/f leave`
**Permission:** `mf.leave` (default: true)  
**Description:** Leaves your current faction.  
**Usage:** `/f leave`

### `/faction invite [player]` or `/f invite [player]`
**Permission:** `mf.invite` (default: true)  
**Description:** Invites a player to join your faction.  
**Usage:** `/f invite PlayerName`

### `/faction kick [player]` or `/f kick [player]`
**Permission:** `mf.kick` (default: true)  
**Description:** Kicks a player from your faction.  
**Usage:** `/f kick PlayerName`  
**Notes:** With `mf.force.kick` (default: op), a faction name can be given before the player (`/f kick FactionName PlayerName`) to kick a member from any faction, including one you are not in. When a faction is named this way, the target faction's own kick role permission is not checked — the force permission replaces it, as with `mf.force.flag`. The base `mf.kick` node is still required, and a player whose role no remaining member is able to manage (typically the faction owner) still cannot be kicked.

### `/faction set [name|description|prefix] [value]` or `/f set [name|description|prefix] [value]`
**Permissions:** 
- `mf.rename` (default: true) - for name
- `mf.desc` (default: true) - for description
- `mf.prefix` (default: true) - for prefix

**Description:** Sets various faction properties.  
**Usage:**
- `/f set name NewName` - Changes faction name
- `/f set description "Our faction description"` - Sets faction description
- `/f set prefix [TAG]` - Sets faction prefix

**Notes:** Without `mf.force.rename`, everything after `name` is the new name of your own faction, so `/f set name New Name` renames it to "New Name".

With `mf.force.rename` (default: op), a faction name or ID can be given before the new name (`/f set name FactionName NewName`) to rename any faction, including one you are not in. When a faction is named this way, the target faction's own change-name role permission is not checked — the force permission replaces it, as with `mf.force.flag`. The base `mf.rename` node is still required. For holders of `mf.force.rename`, the arguments are read by their shape alone, never by whether a faction happens to exist:
- One argument renames your own faction. To give your own faction a name with spaces, quote it: `/f set name "New Name"`.
- Two or more arguments are always a target faction followed by the new name: `/f set name FactionName New Name`. Quote a multi-word faction name (`/f set name "Old Name" NewName`), or give its ID.
- A target that matches no faction is refused with a hint; it never falls back to renaming your own faction (as with `/f kick` and `/f unclaimall`). For example, `/f set name Xlnd NewName` with no faction called "Xlnd" changes nothing.

With `mf.force.desc` (default: op), `/f set description FactionName -- New description` sets the description of any faction (by name or ID; quote a multi-word name), without checking that faction's change-description role permission. The `--` is what marks the faction: a description without it, such as `/f set description Rivals beware`, still sets your own faction's description, even when it starts with a faction's name. A name before `--` that matches no faction is refused. The base `mf.desc` node is still required.

### `/faction flag [list|set]` or `/f flag [list|set]`
**Permissions:** 
- `mf.flag.list` (default: true)
- `mf.flag.set` (default: true)

**Description:** Manages faction flags (settings).  
**Usage:**
- `/f flag list` - Lists all available flags and their current values
- `/f flag set [flag] [value]` - Sets a flag value

**Example:** `/f flag set color #FF0000`

**Notes:** With `mf.force.flag` (default: op), a faction name or ID can be given as the first argument to list or set flags on a faction other than your own (`/f flag list FactionName [page]`, `/f flag set FactionName [flag] [value]`). Like `mf.force.kick`, `mf.force.rename`, `mf.force.claim` and `mf.force.unclaim`, this bypasses the target faction's role permissions; the base `mf.flag.list` / `mf.flag.set` node is still required. The permission also enables faction-name tab completion for both subcommands.

See [FACTION_FLAGS.md](FACTION_FLAGS.md) for a complete list of available flags.

## Territory & Claims

### `/faction claim [radius]` or `/f claim [radius]`
**Permission:** `mf.claim` or `mf.claim.circle` (default: true)  
**Description:** Claims the chunk you are standing in, or claims in a circular radius if specified.  
**Usage:**
- `/f claim` - Claims the current chunk
- `/f claim 2` - Claims chunks in a circular 2-chunk radius
- `/f claim circle 2` - Same as above; `circle` is an explicit alias for the default radius-claiming behavior

**Notes:** 
- Each chunk claimed requires power. Your faction must have enough power to claim land. By default a chunk costs one power; servers can change this, per world too, with `factions.claimPowerCost` and `factions.claimPowerCostByWorld` (see [CONFIG.md](CONFIG.md)).
- Maximum claim radius is configurable (default: 3).
- The claimed area is a circle (chunks within the given radius of your current chunk), not a square.
- Servers can restrict where claims go: chunks listed in `factions.blockedClaimChunks` are skipped, `factions.maxClaimDistance` keeps new claims near the faction's existing land, and `factions.preventConqueringSurroundedChunks` stops an enemy chunk enclosed by its owner's claims from being conquered until a neighbouring chunk is taken (see [CONFIG.md](CONFIG.md)).
- With `mf.force.claim` (default: op), a faction name or ID can be given before the radius (`/f claim FactionName [radius]`, or `/f claim circle FactionName [radius]`) to claim land on behalf of any faction, including one you are not in. The target faction's own claim role permission is not checked; its power limit, contiguity and contested-chunk rules still apply. A lone number is always read as a radius. Quote a multi-word faction name (`/f claim "My Faction" 2`). `/f claim auto` and `/f claim fill` do not take a faction.

### `/faction claim square <size>` / `/faction claim rectangle <sizeX> <sizeZ>`
**Permission:** `mf.claim.square` / `mf.claim.rectangle`, or `mf.claim` (default: true)  
**Description:** Claims a square or rectangle of chunks centred on the chunk you are standing in. Sizes are side lengths in chunks.  
**Usage:**
- `/f claim square 3` - Claims the 3x3 chunks around you
- `/f claim rectangle 5 2` - Claims 5 chunks east-west by 2 chunks north-south

**Notes:**
- Each side may be from 1 up to `factions.maxClaimRadius` x 2 + 1 chunks (7 at the default radius of 3), so a square can reach as far as the widest `/f claim [radius]` circle.
- On a side of even length the extra row or column is on the east (positive X) or south (positive Z) side of your chunk.
- Power, contiguity and contested-chunk rules are the same as for `/f claim [radius]`, and with `mf.force.claim` a faction name can be given before the size (`/f claim square FactionName 3`).

![Top-down render: a 3x3 square of claimed chunks on the left and a 5x2 rectangle on the right, touching](docs/images/claims/claim-shapes.jpg)

![Chat: /f claim square 3 claims 9 chunks, /f claim rectangle 5 2 claims 10 chunks, and /f claim square 99 is refused with "must be between 1 and 7 chunks along each side"](docs/images/claims/claim-shapes-chat.png)

*One faction ran `/f claim square 3` and a second ran `/f claim rectangle 5 2` from the chunk next to it (north is up). The square is centred on the sender; the 5x2 rectangle has its extra row on the south side. The render is the test world and the plugin's stored claims after the run, drawn with Strata. Captured with scripted bot clients on a throwaway Spigot 1.21.1 test server running a pre-release build of Medieval Factions; the server's real chat output, drawn as Minecraft chat.*

### `/faction claim auto` or `/f claim auto`
**Permission:** `mf.claim.auto` or `mf.autoclaim` (default: true)  
**Description:** Toggles automatic claiming. When enabled, chunks are automatically claimed as you walk through them.  
**Usage:** `/f claim auto`

### `/faction claim fill` or `/f claim fill`
**Permission:** `mf.claim.fill` or `mf.claimfill` (default: true)  
**Description:** Fills in unclaimed chunks that are surrounded by your faction's claims.  
**Usage:** `/f claim fill`  
**Notes:** 
- Maximum chunks that can be filled: 100 (default, configurable)
- Maximum depth of recursive filling: 50 (default, configurable)

### `/faction unclaim [radius]` or `/f unclaim [radius]`
**Permission:** `mf.unclaim` (default: true)  
**Description:** Unclaims the chunk you are standing in, or unclaims in a radius if specified.  
**Usage:**
- `/f unclaim` - Unclaims the current chunk
- `/f unclaim 2` - Unclaims chunks in a 2-chunk radius

**Notes:** With `mf.force.unclaim` (default: op), a faction name or ID can be given before the radius (`/f unclaim FactionName [radius]`) to unclaim that faction's land around you, whether or not you are a member. Only chunks held by the named faction are removed — even with bypass mode on — and the target faction's own unclaim role permission is not checked. A lone number is always read as a radius. Quote a multi-word faction name. A faction named `auto` must be given by its ID, because `/f unclaim auto` toggles automatic unclaiming.

### `/faction unclaim auto` or `/f unclaim auto`
**Permission:** `mf.unclaim.auto` or `mf.autounclaim` (default: true)  
**Description:** Toggles automatic unclaiming. When enabled, chunks claimed by your faction are automatically unclaimed as you walk through them.  
**Usage:** `/f unclaim auto`  
**Notes:** 
- Requires the `TOGGLE_AUTOUNCLAIM` faction role permission to toggle. The Owner role is granted it; a role with no setting of its own for it follows its `TOGGLE_AUTOCLAIM` setting.
- While enabled, a chunk is only unclaimed for a member whose role has the `UNCLAIM` faction permission and who holds `mf.unclaim`.

### `/faction area` or `/f area`
**Permission:** `mf.area` (default: true)  
**Description:** Locked areas: named cuboids inside your faction's territory in which only the players and roles you list may place, break or use blocks (#1393).  
**Usage:**
- `/f area pos1` and `/f area pos2` - Mark the block you are standing on as a corner
- `/f area create [name]` - Create a locked area between the two corners. Every chunk it touches must be claimed by your faction. Names are 1 to 32 letters, digits, `-` or `_`.
- `/f area delete [name]` - Delete an area
- `/f area list` - List your faction's areas, their corners and who has access
- `/f area add [name] [player]` / `/f area add [name] role [role]` - Let a player, or every member holding a role, build and use blocks in the area
- `/f area remove [name] [player]` / `/f area remove [name] role [role]` - Take that access away

**Notes:**
- Everything except `list` needs the `MANAGE_LOCKED_AREAS` faction role permission. The Owner role of a new faction is granted it; a role with no setting of its own for it follows its `CLAIM` setting, so owners of existing factions can use it without their roles being changed.
- An area only adds to territory protection: players who may not build in the claim at all are still refused. Inside the area, members whose role has `MANAGE_LOCKED_AREAS`, and players with `/f bypass` on, are never refused.
- An area protects only land its faction still holds; unclaimed or lost chunks inside it are not protected. Locked blocks keep their own access lists: an accessor of a locked chest inside an area can still open it.
- Corners are exact block positions (they do not snap to chunks), and the area covers only the Y levels between them.
- A faction can have any number of areas, each with its own players and roles. Where areas overlap, a player must be allowed by every area containing the block.
- More answers are in the [FAQ](FAQ.md#locked-areas).

### `/faction unclaimall` or `/f unclaimall`
**Permission:** `mf.unclaimall` (default: true)  
**Description:** Unclaims all land owned by your faction.  
**Usage:** `/f unclaimall`, then `/f unclaimall confirm` (or click **[Confirm]**)  
**Admin usage:** with `mf.force.unclaim` (default: op), `/f unclaimall FactionName` unclaims all land owned by the named faction (name or ID), without disbanding it and without checking that faction's role permissions. A name that matches no faction is refused; it never falls back to your own faction.  
**Notes:** This action requires confirmation and cannot be undone. Run without `confirm`, the command removes nothing: it reports how many chunks the faction holds and offers a **[Confirm]** button, which re-runs it with `confirm` appended (for the admin form, the button names the faction by ID). Adding `confirm` as the last argument yourself (`/f unclaimall confirm`, `/f unclaimall FactionName confirm`) unclaims immediately.

### `/faction claim show` or `/f claim show`
**Permission:** `mf.claim.show` or `mf.showclaim` (default: true)  
**Description:** Marks the borders of claims within 4 chunks of you with wool for 15 seconds: lime for your own faction's land, red for any other faction's. The markers replace the top block of each border column, are visible only to you, and change nothing in the world; the real blocks reappear when the time is up.  
**Usage:** `/f claim show`  
**Notes:** Borders between two chunks held by the same faction are not marked, so each faction's territory is outlined as a whole.

![Side by side: left, the stored claims (a 3x3 square and a 5x2 rectangle); right, lime wool around the viewer's own faction and red wool around the other faction](docs/images/claims/claim-show-pair.jpg)

![Chat: /f claim show replies "Claim borders within 4 chunks are marked with wool for 15 seconds: lime for your faction, red for others. Only you can see them."](docs/images/claims/claim-show-chat.png)

*Left: the stored claims. Right: the wool markers the player's client was actually sent, read from the bot's own view of the world and drawn into a copy of it with Strata (in game only that player sees them, and no world block changes). Gaps in the lines are where the top block is foliage. Captured with scripted bot clients on a throwaway Spigot 1.21.1 test server running a pre-release build of Medieval Factions; the server's real chat output, drawn as Minecraft chat.*

### `/faction claim check` or `/f claim check`
**Permission:** `mf.claim.check` or `mf.checkclaim` (default: true)  
**Description:** Displays information about who owns the chunk you are standing in.  
**Usage:** `/f claim check`  
**Notes:** There is no top-level `/f checkclaim` command; `mf.checkclaim` is only an alternative permission node for `/f claim check`.

### `/faction map [normal|diplomatic]` or `/f map [normal|diplomatic]`
**Permission:** `mf.map` (default: true)  
**Description:** Displays a text-based map of nearby claims.  
**Usage:**
- `/f map` - Shows normal map view
- `/f map normal` - Shows normal map view
- `/f map diplomatic` - Shows diplomatic map view with relationships

### `/faction sethome` or `/f sethome`
**Permission:** `mf.sethome` (default: true)  
**Description:** Sets your faction's home location to your current position.  
**Usage:** `/f sethome`  
**Notes:** The home must be set in your faction's claimed territory.

**Admin usage:** with `mf.force.sethome` (default: op), `/f sethome FactionName` (name or ID; quote a multi-word name) sets the named faction's home at your location without checking its set-home role permission. The location must still be in that faction's territory. A name that matches no faction is refused.

### `/faction home` or `/f home`
**Permission:** `mf.home` (default: true)  
**Description:** Teleports you to your faction's home location.  
**Usage:** `/f home`  
**Notes:** There is a configurable teleport delay (default: 5 seconds). With `factions.respawnAtFactionHome` on, players who die also respawn at the faction home. That respawn does not check `mf.home`, so taking `mf.home` away makes dying the only way home (see the [FAQ](FAQ.md#can-dying-be-the-only-way-to-reach-the-faction-home)).

## Diplomacy & Warfare

**Forced diplomacy (admins):** each diplomacy command below has a force node — `mf.force.declarewar`, `mf.force.makepeace`, `mf.force.ally`, `mf.force.breakalliance`, `mf.force.vassalize` and `mf.force.grantindependence` (all default: op). With it, naming two factions acts for both of them at once: `/f declarewar FactionA FactionB`, `/f vassalize Liege Vassal`, and so on. Quote multi-word names (`/f ally "Red Kingdom" Blue`) or give a faction ID.

- No role permission, consent from the other faction or moderator approval is needed: an alliance, peace or vassalage takes effect immediately, and a half-finished one (a pending alliance request, a one-sided war) is completed.
- The rules that keep relationships consistent still apply: no war between allies or between liege and vassal (or with a pending vassalization request between them), no war on a neutral faction, no alliance while at war, no vassal with two lieges and no vassalage cycles. Break the alliance, make peace or grant independence first.
- Both factions get the usual notifications, the sender gets a summary, and the change is written to the server log.
- Arguments the normal command already accepts keep their normal meaning: when the whole text names a faction (`/f declarewar Red Kingdom` with a faction called "Red Kingdom"), you act for your own faction as before. The base node (`mf.declarewar`, `mf.ally`, ...) is still required.

```mermaid
flowchart TD
    A["/f declarewar A B<br/>(sender has mf.force.declarewar)"] --> B{"Does the whole text<br/>name one faction?"}
    B -- yes --> N["Normal command:<br/>your own faction acts"]
    B -- no --> C{"A and B both<br/>resolve to factions?"}
    C -- no --> R["Refused: no such faction"]
    C -- yes --> D{"Relationship rules<br/>(ally, vassal, neutral)"}
    D -- broken --> R2["Refused with the reason"]
    D -- ok --> W["A ⇄ B at war, both notified,<br/>logged to console"]
```

### `/faction ally [faction]` or `/f ally [faction]`
**Permission:** `mf.ally` (default: true)  
**Description:** Sends an alliance request to another faction or accepts an incoming alliance request. If `factions.allyDeclarationRequiresApproval` is enabled in config, the request will be held for moderator approval. When approval is required, you can optionally include a reason: `/f ally OtherFaction -- reason for alliance`.  
**Usage:** `/f ally OtherFaction`

### `/faction breakalliance [faction]` or `/f breakalliance [faction]`
**Permission:** `mf.breakalliance` (default: true)  
**Description:** Breaks an existing alliance with another faction.  
**Usage:** `/f breakalliance OtherFaction`

### `/faction rival [faction]` or `/f rival [faction]`
**Permission:** `mf.rival` (default: true)  
**Description:** Names another faction as one of your faction's rivals. A rivalry is one-sided (the other faction does not have to agree) and is for show: it is listed under "Rivals" in `/f info` and the other faction is told, but it does not change war, protection, power or any other rule. It needs the same faction role permission as declaring war (`DECLARE_WAR`). An ally cannot be named as a rival.  
**Usage:** `/f rival OtherFaction`

### `/faction unrival [faction]` or `/f unrival [faction]`
**Permission:** `mf.rival` (default: true)  
**Description:** Ends a rivalry your faction named. With `factions.minimumRivalryHours` above `0`, a rivalry can only be ended once it is that old.  
**Usage:** `/f unrival OtherFaction`

```mermaid
stateDiagram-v2
    [*] --> NoRivalry
    NoRivalry --> Rival: /f rival B (A not allied with B)
    Rival --> Rival: /f unrival B before minimumRivalryHours
    Rival --> NoRivalry: /f unrival B
    Rival --> [*]: A or B disbanded
```

Rivals are stored apart from alliances, wars and vassalage (table `mf_faction_rival`, or `rivals.json` with JSON storage), so they do not appear in `/f relationship view`, the REST API's `/api/relationships`, PlaceholderAPI relationship placeholders or the DPC sync.

### `/faction declarewar [faction]` or `/f declarewar [faction]`
**Permission:** `mf.declarewar` (default: true)  
**Description:** Declares war on another faction. If `factions.warDeclarationRequiresApproval` is enabled in config, the declaration will be held for moderator approval. When approval is required, you can optionally include a reason: `/f declarewar EnemyFaction -- reason for war`. If `factions.truceDurationMinutes` is above `0`, war cannot be declared on a faction you made peace with until the truce ends.  
**Usage:** `/f declarewar EnemyFaction`  
**Notes:** A rivalry (`/f rival`) is not needed first; rivalries have no effect on war.

### `/faction makepeace [faction]` or `/f makepeace [faction]`
**Permission:** `mf.makepeace` (default: true)  
**Description:** Sends a peace request to a faction you are at war with.  
**Usage:** `/f makepeace EnemyFaction`

### `/faction invoke [ally] [enemy]` or `/f invoke [ally] [enemy]`
**Permission:** `mf.invoke` (default: true)  
**Description:** Invokes an allied faction to join you in war against an enemy.  
**Usage:** `/f invoke AlliedFaction EnemyFaction`

### `/faction relationship view [faction1] [faction2]` or `/f relationship view [faction1] [faction2]`
**Permission:** `mf.relationship.view` (default: op)  
**Description:** Views the relationship between two factions.  
**Usage:** `/f relationship view Faction1 Faction2`

### `/faction relationship add [faction1] [faction2] [type]` or `/f relationship add [faction1] [faction2] [type]`
**Permission:** `mf.relationship.add` (default: op)  
**Description:** Forcefully adds a relationship between two factions (admin command).  
**Usage:** `/f relationship add Faction1 Faction2 ally`  
**Relationship Types:** `ally`, `war`, etc.

### `/faction relationship remove [faction1] [faction2] [type]` or `/f relationship remove [faction1] [faction2] [type]`
**Permission:** `mf.relationship.remove` (default: op)  
**Description:** Forcefully removes a relationship between two factions (admin command).  
**Usage:** `/f relationship remove Faction1 Faction2 ally`

## Vassalage System

### `/faction vassalage [subcommand]` or `/f vassalage [subcommand]`
**Description:** Gathers the vassalage commands under one name. Each subcommand except `rescind` runs the existing command listed beside it, with that command's permission, role permission and behaviour, and the existing commands below keep working unchanged.

| Subcommand | Same as | Permission |
| --- | --- | --- |
| `/f vassalage offer [faction]` | `/f vassalize [faction]` | `mf.vassalize` |
| `/f vassalage accept [faction]` | `/f swearfealty [faction]` | `mf.swearfealty` |
| `/f vassalage decline [faction]` | `/f declinevassalization [faction]` | `mf.declinevassalization` |
| `/f vassalage revolt` | `/f declareindependence` | `mf.declareindependence` |
| `/f vassalage release [vassal]` | `/f grantindependence [vassal]` | `mf.grantindependence` |
| `/f vassalage rescind [faction]` | (new) | `mf.vassalize` |

`rescind` withdraws a vassalization offer your faction sent that the other faction has not yet accepted. It needs the same permissions as sending the offer: `mf.vassalize` and the `VASSALIZE` faction role permission. The other faction is told the offer was withdrawn. An offer still held for moderator approval (`factions.vassalizeDeclarationRequiresApproval`) is withdrawn from the approval queue instead; the other faction was never told of it, so it is not notified. If the offer was already accepted, use `release` instead. Tab-completion lists the factions your faction has a pending offer to.  
**Usage:** `/f vassalage offer SmallTown`, `/f vassalage rescind SmallTown`

### `/faction vassalize [faction]` or `/f vassalize [faction]`
**Permission:** `mf.vassalize` (default: true)  
**Description:** Sends a vassalization request to another faction, asking them to become your vassal. If `factions.vassalizeDeclarationRequiresApproval` is enabled in config, the request will be held for moderator approval. When approval is required, you can optionally include a reason: `/f vassalize OtherFaction -- reason for vassalization`.  
**Usage:** `/f vassalize OtherFaction`

### `/faction swearfealty [faction]` or `/f swearfealty [faction]`
**Permission:** `mf.swearfealty` (default: true)  
**Description:** Accepts a vassalization request from another faction, making them your liege.  
**Usage:** `/f swearfealty LiegeFaction`

### `/faction declinevassalization [faction]` or `/f declinevassalization [faction]`
**Permission:** `mf.declinevassalization` (default: true)  
**Description:** Declines a pending vassalization request sent to your faction by another faction.  
**Usage:** `/f declinevassalization OtherFaction`

### `/faction grantindependence [vassal]` or `/f grantindependence [vassal]`
**Permission:** `mf.grantindependence` (default: true)  
**Description:** Grants independence to one of your vassal factions.  
**Usage:** `/f grantindependence VassalFaction`

### `/faction declareindependence` or `/f declareindependence`
**Permission:** `mf.declareindependence` (default: true)  
**Description:** Declares independence from your liege faction, automatically triggering a war.  
**Usage:** `/f declareindependence`

## Roles & Permissions

**Managing another faction's roles:** with `mf.force.role` (default: op), any role subcommand below can be run against another faction by naming it, by name or ID, between `role` and the subcommand: `/f role FactionName <subcommand> ...`, for example `/f role FactionName setpermission Member INVITE allow` or `/f role FactionName set PlayerName Owner`. When a faction is named this way, that faction's own role-permission checks are not made — the force permission replaces them, as with the other `mf.force.*` nodes — so an admin does not need to be a member. The subcommand's base node (`mf.role.view`, `mf.role.setpermission`, ...) is still required. Quote a multi-word faction name (`/f role "My Faction" list`); a faction whose name is also a subcommand (such as `list`) must be quoted or given by ID. A name that matches no faction is refused; it never falls back to your own faction. The clickable buttons in `/f role FactionName list` and `/f role FactionName view` keep acting on the named faction. With `create`, existing roles get the same access to the new role as they have to the faction's `Owner` role (normally they get it from the creator's own role); without an `Owner` role, no such grants are added. With `set`, the player must be a member of the named faction.

### `/faction role list` or `/f role list`
**Permission:** `mf.role.list` (default: true)  
**Description:** Lists all roles in your faction.  
**Usage:** `/f role list`

### `/faction role view [role]` or `/f role view [role]`
**Permission:** `mf.role.view` (default: true)  
**Description:** Displays information about a specific role.  
**Usage:** `/f role view Officer`

### `/faction role set [player] [role]` or `/f role set [player] [role]`
**Permission:** `mf.role.set` (default: true)  
**Description:** Sets a player's role in the faction. The faction permission `SET_MEMBER_ROLE` is needed for the new role and for the role the player holds now. Players cannot set their own role. `mf.force.role` and bypass skip these checks.  
**Usage:** `/f role set PlayerName Officer`

### `/faction role create [name]` or `/f role create [name]`
**Permission:** `mf.role.create` (default: true)  
**Description:** Creates a new role in your faction.  
**Usage:** `/f role create Guard`  
**Notes:** A role can be named `Owner` (in any case) only when the faction has no Owner role and the creator's role may modify (`MODIFY_ROLE`) every role in the faction, because the Owner role is granted every permission that an add-on registers. `mf.force.role` skips this check.

### `/faction role delete [name]` or `/f role delete [name]`
**Permission:** `mf.role.delete` (default: true)  
**Description:** Deletes a role from your faction.  
**Usage:** `/f role delete Guard`

### `/faction role rename [name] [new name]` or `/f role rename [name] [new name]`
**Permission:** `mf.role.rename` (default: true)  
**Description:** Renames a role in your faction.  
**Usage:** `/f role rename Guard Protector`  
**Notes:** Renaming a role to `Owner` (in any case) follows the same rule as `/f role create`: the renamer's role must be able to modify every role in the faction. Renaming the Owner role to something else means it is no longer treated as the Owner role, so it stops receiving add-on permissions automatically and `/f admin setleader` creates a new Owner role.

### `/faction role move [name] [up|down]` or `/f role move [name] [up|down]`
**Permission:** `mf.role.move` (default: true)  
**Description:** Moves a role one place up or down your faction's role list, for example to list a new role above an older one. The order only changes how roles are listed; it does not grant or remove anything. Moving a role needs the same faction permission as renaming it: `MODIFY_ROLE` for that role.  
**Usage:** `/f role move Duke up`

![Animation: /f role list shows Owner, Officer, Member, Duke; after /f role move Duke up, the list shows Owner, Officer, Duke, Member](docs/images/role-move/role-move.gif)

*`/f role move Duke up` moves Duke one place up, above Member. Captured with a scripted bot client on a throwaway Spigot 1.21.1 test server running Medieval Factions 10.2.1-SNAPSHOT; the server's real chat output, drawn as Minecraft chat.*

### `/faction role setprefix [role] (prefix)` or `/f role setprefix [role] (prefix)`
**Permission:** `mf.role.setprefix` (default: true)  
**Description:** Sets the prefix shown for a role's members, such as `[Knight]`, or clears it when no prefix is given. `&` colour codes are allowed, and a prefix can be up to 32 characters long, colour codes included. Roles have no prefix until one is set, and a role without one changes nothing in chat. Once set, the prefix appears in front of the member's name in faction, ally and vassal chat and, when `chat.enableDefaultChatFormatting` is on, in public chat (see [Chat Settings](CONFIG.md#chat-settings)). It is also available to other plugins as the PlaceholderAPI placeholder `%medievalfactions_faction_role_prefix%` (alias `%medievalfactions_faction_rank_prefix%`), which is empty for a role without a prefix or a player without a faction. Setting a prefix needs the same faction permission as renaming the role: `MODIFY_ROLE` for that role. `/f role view` shows the prefix and, to those who may set it, a `[Set prefix]` button that fills in this command.  
**Usage:** `/f role setprefix Knight &6[Knight]` sets it; `/f role setprefix Knight` clears it. Quote a role name with spaces: `/f role setprefix "High Priest" [HP]`.

### `/faction role setdefault [name]` or `/f role setdefault [name]`
**Permission:** `mf.role.setdefault` (default: true)  
**Description:** Sets a role as the default role for new members.  
**Usage:** `/f role setdefault Member`

### `/faction role setpermission [role] [permission] [value]` or `/f role setpermission [role] [permission] [value]`
**Permission:** `mf.role.setpermission` (default: true)  
**Description:** Sets a permission for a role.  
**Usage:** `/f role setpermission Officer CLAIM allow` (value: `allow`, `deny` or `default`; the permission name is upper case and exact)

## Laws

Laws are numbered from 1 in the order `/f law list` shows them. Where a command takes a law, it can be given by that number or by the law's ID. Each command also needs the matching faction role permission (`ADD_LAW`, `LIST_LAWS`, `REMOVE_LAW`, `EDIT_LAW`, `MOVE_LAW`; `/f law section` uses `EDIT_LAW`).

### `/faction law add [law]` or `/f law add [law]`
**Permission:** `mf.law.add` and `mf.addlaw` (both required; default: true)  
**Description:** Adds a new law to your faction.  
**Usage:** `/f law add "No griefing within faction territory"`

### `/faction law list` or `/f law list`
**Permission:** `mf.law.list` and `mf.laws` (both required; default: true)  
**Description:** Lists the laws of your faction, or of the named faction, ten to a page with links to the previous and next pages. Laws with no section are listed first, as before; each section set with `/f law section` follows under its own heading, in the order of its lowest-numbered law, and every law keeps its global number. A single number is read as a page of your own faction's laws unless a faction has that name.  
**Usage:** `/f law list [faction] [page]`

![Chat: /f law list shows laws 1 to 10 with remove, edit and move buttons and Previous page / Page 1 / Next page links; /f law list 2 shows laws 11 and 12](docs/images/law-list/law-list.png)

*A faction with twelve laws: page 1 holds ten, `/f law list 2` shows the rest. Captured with a scripted bot client on a throwaway Spigot 1.21.1 test server running Medieval Factions 10.2.1-SNAPSHOT; the server's real chat output, drawn as Minecraft chat.*

### `/faction law remove [number]` or `/f law remove [number]`
**Permission:** `mf.law.remove` and `mf.removelaw` (both required; default: true)  
**Description:** Removes a law from your faction.  
**Usage:** `/f law remove 1`

### `/faction law edit [number] [text]` or `/f law edit [number] [text]`
**Permission:** `mf.law.edit` (default: true)  
**Description:** Replaces the text of a law. If only the law is given, the new text is asked for in chat.  
**Usage:** `/f law edit 2 No griefing anywhere`

### `/faction law move [number] [new number]` or `/f law move [number] [new number]`
**Permission:** `mf.law.move` (default: true)  
**Description:** Moves a law to a new position in the list; the laws in between shift up or down by one. The new position must be a whole number from 1 to the faction's number of laws. If only the law is given, the new position is asked for in chat.  
**Usage:** `/f law move 3 1`

### `/faction law section [number] [section]` or `/f law section [number] [section]`
**Permission:** `mf.law.section` (default: true)  
**Description:** Puts a law under a free-text section, such as `Trade` or `Warfare`, or, when no section is given, takes it out of its section. Sections only group the laws in `/f law list`: law numbers stay global, so law 3 is still law 3 whichever section it is in, and `/f law move` still moves a law by its global number. A section name can be up to 64 characters long; laws are grouped by section ignoring case. Needs the `EDIT_LAW` faction role permission, the same as `/f law edit`.  
**Usage:** `/f law section 3 Trade` sets law 3's section; `/f law section 3` clears it.

## Gates

### `/gate create` or `/tor create`
**Permission:** `mf.gate` (default: true)  
**Description:** Initiates the gate creation process. Select blocks to form a gate structure.  
**Usage:** `/gate create`  
**Notes:**
- Minimum height: 3 blocks (default, configurable)
- Maximum blocks: 64 (default, configurable)
- Maximum gates per faction: 5 (default, configurable)
- A gate remembers only its block type, and puts its blocks back in their default orientation when it closes. So gates cannot be made of blocks that hold contents or data (chests, barrels, hoppers, furnaces, shulker boxes, signs, banners and other block entities), whose contents would be destroyed when the gate opens, nor of blocks placed in a non-default orientation or state (top or sideways stairs, top/double slabs, sideways logs, door tops, player-placed leaves). Connections that follow neighbouring blocks (iron bars, fences, panes, walls, stair corners) are fine.

### `/gate remove` or `/tor remove`
**Permission:** `mf.gate` (default: true)  
**Description:** Removes your faction's gate nearest to you, in its entirety. There is no click step and no confirmation prompt.  
**Usage:** `/gate remove`  
**Notes:** Maximum removal distance: 12 blocks (default, configurable). Gates in other worlds are never candidates, however close their coordinates are.

### `/gate cancel` or `/tor cancel`
**Permission:** `mf.gate` (default: true)  
**Description:** Cancels the current gate creation process.  
**Usage:** `/gate cancel`

**Gate Interactions:**
- A gate opens while its trigger block is powered (for example while its lever is on) and closes when the trigger loses power; right-clicking a gate block does not toggle it
- Anything that powers the trigger, including redstone, opens the gate
- Using the trigger is protected like any other block in the claim (see the user guide's gate section)
- Certain blocks are restricted from gates (see config for list)

## Locks & Access Control

### `/lock [cancel]`
**Permission:** `mf.lock` (default: true)  
**Aliases:** `/verschlieBen`, `/verschliessen`, `/verrouiller`  
**Description:** Enables lock mode. Right-click on a block, armour stand or item frame to lock it.  
**Usage:**
- `/lock` - Enables lock mode
- `/lock cancel` - Cancels lock mode

### `/unlock [cancel]`
**Permission:** `mf.unlock` (default: true)  
**Aliases:** `/aufschlieBen`, `/aufschliessen`, `/deverrouiller`  
**Description:** Enables unlock mode. Right-click on a locked block to unlock it.  
**Usage:**
- `/unlock` - Enables unlock mode
- `/unlock cancel` - Cancels unlock mode

**Notes:** Normally you can only unlock blocks you locked yourself. With `mf.force.unlock` (default: op), unlock mode also works on blocks locked by another player — a message naming the lock owner whose protection was bypassed is shown — and breaking another player's locked block unlocks it instead of being refused. (A faction role can also grant a lock bypass for unlock mode, independently of this permission.)

Armour stands and item frames are identified by entity id instead of coordinates. Right-clicking one in an accessor mode runs these forms for you:
- `/accessors list entity [entity id] (page)`
- `/accessors add entity [entity id] (player)`
- `/accessors remove entity [entity id] (player)`

### `/accessors list`
**Permission:** `mf.accessors.list` or `mf.checkaccess` (default: true for `mf.accessors.list`; `mf.checkaccess` is not declared in `plugin.yml`)  
**Aliases:** `/accessoren list`, `/accesseurs list`  
**Description:** Right-click on a locked block to view who can access it.  
**Usage:** `/accessors list`

### `/accessors add`
**Permission:** `mf.accessors.add` or `mf.grantaccess` (default: true)  
**Aliases:** `/accessoren add`, `/accesseurs add`  
**Description:** Right-click on a locked block, then click on a player to grant them access.  
**Usage:**
- `/accessors add` - Enables add mode
- `/accessors add [x] [y] [z] [player]` - Grants a player access to the locked block at those coordinates
- `/accessors add [x] [y] [z] role [role]` - Grants access to every member of the lock owner's faction who holds that role (by name or id). Only roles of the lock owner's own faction can be added, and only the lock owner or a player on the block's access list can add one. The **Add role** button under `/accessors list` fills in this command.

**Notes:** A role accessor follows the role: a member given the role gets access, a member whose role changes loses it, and the role grants nothing if it is deleted or the lock owner leaves the faction (which also removes the owner's locks). Holding a listed role does not let a player manage the access list; that stays with the owner and the players listed by name.

### `/accessors remove`
**Permission:** `mf.accessors.remove` or `mf.revokeaccess` (default: true)  
**Aliases:** `/accessoren remove`, `/accesseurs remove`  
**Description:** Right-click on a locked block, then click on a player to revoke their access.  
**Usage:**
- `/accessors remove` - Enables remove mode
- `/accessors remove [x] [y] [z] [player]` - Revokes a player's access to the locked block at those coordinates
- `/accessors remove [x] [y] [z] role [role]` - Takes a role off the block's access list. A role that has since been deleted can be removed by its id, which is what the ✖ button next to it in `/accessors list` does.

## Duels

### `/duel challenge [player]` or `/duell challenge [player]`
**Permission:** `mf.duel` (default: true)  
**Description:** Challenges another player to a duel.  
**Usage:** `/duel challenge PlayerName`  
**Notes:** Duel duration is configurable (default: 2 minutes)

### `/duel accept [player]` or `/duell accept [player]`
**Permission:** `mf.duel` (default: true)  
**Description:** Accepts a duel challenge from another player.  
**Usage:** `/duel accept PlayerName`

### `/duel cancel [player]` or `/duell cancel [player]`
**Permission:** `mf.duel` (default: true)  
**Description:** Cancels or declines a duel challenge.  
**Usage:** `/duel cancel PlayerName`

## Power System

### `/faction power [player|faction]` or `/f power [player|faction]`
**Permission:** `mf.power` (default: true)  
**Description:** Displays power statistics for yourself or your faction. When viewing a faction, also shows the number of chunks it has claimed; if `factions.limitLand` is enabled, this is shown as `claimed/capacity` where the capacity equals the faction's current power.  
**Usage:** `/f power`  
**Notes:** With `mf.power.view.other` (default: true), an argument can be given to view another player's or faction's power instead of your own; this also allows console usage.

### `/power set [player] [amount]`
**Permission:** `mf.power.set` or `mf.force.power` (default: op)  
**Aliases:** `/macht set`, `/pouvoir set`  
**Description:** Sets a player's power level (admin command).  
**Usage:** `/power set PlayerName 15`  
**Notes:** A player whose power is fixed (see `/power setfixed`) is refused; set a new fixed amount or clear it first.

### `/power setfixed [player] [amount]`
**Permission:** `mf.power.fixed` or `mf.force.power` (default: op)  
**Aliases:** `/macht setfixed`, `/pouvoir setfixed`  
**Description:** Fixes a player's power at an amount that never increases or decreases while it is set (admin command). The player's power becomes that amount, and power gained online and lost offline over time, power gained on a kill, power lost on death and `/power set` all leave it unchanged. Running it again replaces the fixed amount. `/f power` shows that the player's power is fixed.  
**Usage:** `/power setfixed PlayerName 15`  
**Notes:** The amount must lie between `players.minPower` and `players.maxPower` when it is set, as for `/power set`. A fixed amount is not adjusted afterwards if those settings change. Faction power, claim limits and the power scoreboard use the fixed amount like any other power value.

### `/power clearfixed [player]`
**Permission:** `mf.power.fixed` or `mf.force.power` (default: op)  
**Aliases:** `/macht clearfixed`, `/pouvoir clearfixed`  
**Description:** Removes a fixed power set with `/power setfixed` (admin command). The player keeps the fixed amount as their current power, and it changes normally from there.  
**Usage:** `/power clearfixed PlayerName`

### `/faction bonuspower [faction] [amount]` or `/f bonuspower [faction] [amount]`
**Permission:** `mf.force.bonuspower` (default: op)  
**Description:** Sets bonus power for a faction (admin command).  
**Usage:** `/f bonuspower FactionName 10`

## Chat System

### `/faction chat [faction|vassals|allies]` or `/f chat [faction|vassals|allies]`
**Permission:** `mf.chat` (default: true)  
**Description:** Toggles faction chat modes.  
**Usage:**
- `/f chat faction` - Toggles faction-only chat
- `/f chat vassals` - Toggles chat with vassals
- `/f chat allies` - Toggles chat with allies

### `/faction chat history` or `/f chat history`
**Permission:** `mf.chat.history` (default: true)  
**Description:** Views chat history.  
**Usage:** `/f chat history`

## Applications

### `/apply [faction] [cancel]`
**Permission:** `mf.apply` (default: true)  
**Description:** Sends an application to join a faction or cancels a pending application.  
**Usage:**
- `/apply FactionName` - Sends an application to join the faction
- `/apply FactionName cancel` - Cancels your pending application to that faction

### `/showapps`
**Permission:** `mf.showapps` (default: true)  
**Description:** Shows pending applications to your faction.  
**Usage:** `/showapps`

### `/approveapp [player]`
**Permission:** `mf.approveapp` (default: true)  
**Description:** Approves a player's application to join your faction.  
**Usage:** `/approveapp PlayerName`

### `/denyapp [player]`
**Permission:** `mf.denyapp` (default: true)  
**Description:** Denies a player's application to join your faction.  
**Usage:** `/denyapp PlayerName`

## Moderator Approval

### `/faction approve [id]` or `/f approve [id]`
**Permission:** `mf.approve` (default: op)  
**Description:** Approves a pending faction action (war declaration, alliance, or vassalization) that requires moderator approval. The request ID is provided in the notification sent to moderators when a pending action is created.  
**Usage:** `/f approve <request-id>`

### `/faction deny [id]` or `/f deny [id]`
**Permission:** `mf.approve` (default: op)  
**Description:** Denies a pending faction action. The requesting faction will be notified that their action was denied.  
**Usage:** `/f deny <request-id>`

### `/faction pendingactions` or `/f pendingactions`
**Permission:** `mf.approve` (default: op)  
**Description:** Lists all pending faction actions that are awaiting moderator approval, including the request ID, type, involved factions, and any provided reason.  
**Usage:** `/f pendingactions`

## Admin Commands

### `/faction bypass` or `/f bypass`
**Permission:** `mf.bypass` (default: op)  
**Description:** Toggles bypass mode, allowing you to bypass faction protections.  
**Usage:** `/f bypass`

### `/faction admin create [name]` or `/f admin create [name]`
**Permission:** `mf.admin.create` and `mf.admin` (both required; default: op)  
**Description:** Creates a leaderless faction that can exist without members.  
**Usage:** `/f admin create FactionName`  
**Notes:** Requires `allowLeaderlessFactions` to be enabled in config.

### `/faction admin setleader [player] [faction]` or `/f admin setleader [player] [faction]`
**Permission:** `mf.admin.setleader` and `mf.admin` (both required; default: op)  
**Description:** Makes a player the leader of a faction by giving them its Owner role. A player in no faction is added to the faction; a current member of the faction is moved into the Owner role. A player who belongs to a different faction is refused.  
**Usage:** `/f admin setleader PlayerName FactionName`  
**Notes:** If the faction has no role named `Owner` (for example because its members deleted it), the role is recreated from the default Owner template — with permissions over the faction's existing roles — before the player is assigned to it. The sender is told, and the recreation is written to the server log. Promoting a current member does not count against `factions.maxMembers`; a member who already holds the Owner role is reported as already the leader and nothing is changed.

### `/faction addmember [faction] [player]` or `/f addmember [faction] [player]`
**Permission:** `mf.force.addmember` or `mf.force.join` (default: op)  
**Description:** Forcefully adds a player to a faction (admin command). If the target player is already in another faction, you are prompted to confirm moving them (which removes them from their current faction first). Append the `-f` flag to skip the confirmation and move them immediately.  
**Usage:** `/f addmember FactionName PlayerName` or `/f addmember FactionName PlayerName -f`

### `/faction addons` or `/mf addons`
**Permission:** `mf.addons` (default: op)  
**Description:** Lists the known add-ons (Currencies, Fiefs, Democracy, Bluemap_MedievalFactions) and related plugins (Medieval Roleplay Engine, Mailboxes, Medieval Economy). For each one it shows whether it is installed, the installed version, a dansplugins.com link and, for the add-ons, the version verified with Medieval Factions 7.0.0. An installed version is called verified only when it equals that version; any other version is shown as not verified. Related plugins carry no compatibility data. The list ships inside the jar, so no network call is made. With [`addons.suggestions`](CONFIG.md#addonssuggestions) set to `false`, only installed entries are listed. Players without the permission see neither the command in tab completion nor its `/f help` entry.  
**Usage:** `/mf addons`

---

## DPC Community API

### `/faction dpc optin` or `/mf dpc optin`
**Permission:** `mf.dpc` (default: op)  
**Description:** Enables DPC API sharing. Sets `dpc-api.enabled` to `true` and saves the config.

### `/faction dpc optout` or `/mf dpc optout`
**Permission:** `mf.dpc` (default: op)  
**Description:** Disables DPC API sharing. Sets `dpc-api.enabled` to `false` and saves the config.

### `/faction dpc reminder on` or `/mf dpc reminder on`
**Permission:** `mf.dpc` (default: op)  
**Description:** Enables the DPC opt-in login reminder for operators.

### `/faction dpc reminder off` or `/mf dpc reminder off`
**Permission:** `mf.dpc` (default: op)  
**Description:** Disables the DPC opt-in login reminder for operators.

### `/faction dpc shareip on` or `/mf dpc shareip on`
**Permission:** `mf.dpc` (default: op)  
**Description:** Enables sharing the server IP with the DPC API for server advertising.

### `/faction dpc shareip off` or `/mf dpc shareip off`
**Permission:** `mf.dpc` (default: op)  
**Description:** Disables sharing the server IP with the DPC API.

### `/faction dpc discord <link>` or `/mf dpc discord <link>`
**Permission:** `mf.dpc` (default: op)  
**Description:** Sets the Discord invite link to share on the DPC website alongside faction data. The link must start with `https://discord.gg/` or `https://discord.com/`; other formats are rejected.  
**Usage:** `/mf dpc discord https://discord.gg/yourserver`

### `/faction dpc discord clear` or `/mf dpc discord clear`
**Permission:** `mf.dpc` (default: op)  
**Description:** Clears the Discord invite link from DPC API data.

### `/faction migrate [type]` or `/f migrate [type]`
**Permission:** `mf.migrate` (default: op)  
**Description:** Migrates data between storage backends (database ↔ JSON).  
**Usage:** 
- `/f migrate toJson` - Migrate from database to JSON storage
- `/f migrate toDatabase` - Migrate from JSON to database storage

**Notes:** 
- **Always backup your data before migrating!**
- Migration runs asynchronously and may take several minutes for large datasets
- The target backend must be empty; the command refuses to migrate into one that already holds data
- Run it with no players online — changes made during the migration may not be carried over
- After successful migration, you must:
  1. Stop the server
  2. Update `storage.type` in config.yml to match the new backend
  3. Restart the server
- See [Migration Guide](docs/MIGRATION_GUIDE.md) for detailed instructions

---

## Permission Groups

### Player Permissions
All permissions with `default: true` are available to regular players.

### Admin Permissions
The `mf.admin` permission grants access to all admin commands including:
- `mf.force.*` - All force commands
- `mf.bypass` - Bypass protections
- `mf.relationship.*` - Manage relationships
- `mf.power.set` - Set player power
- `mf.power.fixed` - Fix a player's power and clear it (`/power setfixed`, `/power clearfixed`)
- `mf.admin.create` - Create leaderless factions
- `mf.admin.setleader` - Set faction leaders
- `mf.migrate` - Migrate between storage backends
- `mf.approve` - Approve/deny pending faction actions
- `mf.dpc` - Manage DPC community API settings
- `mf.addons` - List known add-ons and which are installed
- `mf.updatenotice` - Receive the update notice on join

### Force Permissions
The `mf.force.*` nodes (all `default: op`) do not add new commands — each one changes the behavior of an existing command or listener. They are documented with the command they affect; this table is an index.

| Permission | Affects | Effect |
|------------|---------|--------|
| `mf.force.addmember` | [`/f addmember`](#faction-addmember-faction-player-or-f-addmember-faction-player) | Forcefully adds a player to a faction. |
| `mf.force.bonuspower` | [`/f bonuspower`](#faction-bonuspower-faction-amount-or-f-bonuspower-faction-amount) | Sets a faction's bonus power. |
| `mf.force.ally` | [`/f ally`](#diplomacy--warfare) | Allies two named factions at once (`/f ally A B`), without consent or approval. |
| `mf.force.breakalliance` | [`/f breakalliance`](#diplomacy--warfare) | Breaks the alliance between two named factions. |
| `mf.force.claim` | [`/f claim`](#faction-claim-radius-or-f-claim-radius) | Claims land on behalf of another faction, bypassing its role permissions. |
| `mf.force.declarewar` | [`/f declarewar`](#diplomacy--warfare) | Puts two named factions at war (`/f declarewar A B`), without approval. |
| `mf.force.desc` | [`/f set description`](#faction-set-namedescriptionprefix-value-or-f-set-namedescriptionprefix-value) | Sets another faction's description (`/f set description Faction -- text`), bypassing its role permissions. |
| `mf.force.flag` | [`/f flag list`, `/f flag set`](#faction-flag-listset-or-f-flag-listset) | Lists/sets flags on another faction, bypassing its role permissions. |
| `mf.force.join` | [`/f join`](#faction-join-faction-or-f-join-faction), [`/f addmember`](#faction-addmember-faction-player-or-f-addmember-faction-player) | Joins a faction without an invite (confirmation prompt, or `-f` to skip it). Also grants `/f addmember`. |
| `mf.force.kick` | [`/f kick`](#faction-kick-player-or-f-kick-player) | Kicks a member from another faction, bypassing its role permissions. |
| `mf.force.grantindependence` | [`/f grantindependence`](#diplomacy--warfare) | Releases a vassal from its liege (`/f grantindependence Liege Vassal`). |
| `mf.force.makepeace` | [`/f makepeace`](#diplomacy--warfare) | Makes peace between two named factions at once. |
| `mf.force.power` | [`/power set`](#power-set-player-amount), [`/power setfixed`](#power-setfixed-player-amount), [`/power clearfixed`](#power-clearfixed-player) | Sets a player's power (alternative to `mf.power.set`), and fixes or clears a player's fixed power (alternative to `mf.power.fixed`). |
| `mf.force.role` | [`/f role`](#roles--permissions) | Views and edits another faction's roles, role permissions and member roles (`/f role FactionName <subcommand> ...`), bypassing its role permissions. |
| `mf.force.rename` | [`/f set name`](#faction-set-namedescriptionprefix-value-or-f-set-namedescriptionprefix-value) | Renames another faction, bypassing its role permissions. |
| `mf.force.sethome` | [`/f sethome`](#faction-sethome-or-f-sethome) | Sets another faction's home at your location (inside its territory), bypassing its role permissions. |
| `mf.force.unclaim` | [`/f unclaim`](#faction-unclaim-radius-or-f-unclaim-radius), [`/f unclaimall`](#faction-unclaimall-or-f-unclaimall) | Unclaims another faction's land (around you, or all of it), bypassing its role permissions. |
| `mf.force.unlock` | [`/unlock`](#unlock-cancel), block breaking | Unlocks blocks locked by another player. |
| `mf.force.vassalize` | [`/f vassalize`](#diplomacy--warfare) | Makes one named faction the vassal of another at once (`/f vassalize Liege Vassal`), without consent or approval. |

Every `mf.force.*` node that lets a faction be named follows the same rule: when a faction is named, the force permission replaces that faction's own role-permission check, so an admin does not need to be a member. The command's base node (`mf.kick`, `mf.rename`, `mf.desc`, `mf.sethome`, `mf.claim`, `mf.unclaim`, `mf.unclaimall`, `mf.flag.*`, `mf.role.*`, and the diplomacy commands' own nodes) is still required. The forced diplomacy nodes go one step further and act for both factions, as described under [Diplomacy & Warfare](#diplomacy--warfare).

## Notes

- Commands in `[brackets]` are required parameters
- Commands in `(parentheses)` are optional parameters
- Many commands have shortened aliases (e.g., `/f` instead of `/faction`)
- Admin commands require operator status by default
- Power requirements apply to land claims and faction size
- Some features may be disabled in the configuration
