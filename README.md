# LumenBotVanish

Hides [Carpet](https://github.com/gnembon/fabric-carpet) bots from the tab list for everybody, while they keep rendering normally in the world. Lists them in a GUI (LumenUI) and with a `/bots` chat command. Fabric, Minecraft 26.3. Install it on the server; the client mod is optional (it registers no items, blocks or entities, so nobody is forced to have it).

**Report issues to:** https://github.com/lumenmcsmp/LumenBotVanish/issues

![LumenBotVanish](docs/thumbnail.png)

## How the hiding works
The bot is **not** removed from the player info packet (a client without a PlayerInfo cannot render the player). Instead every `ClientboundPlayerInfoUpdatePacket` the server builds, for a bot, carries `listed = false`. A mixin at the end of the two constructors that take `ServerPlayer`(s) rewrites the entries, so it covers players already online, players joining later, bot reconnects and resends (latency, game mode, other mods' packets). Clients with or without the mod get the same result; nothing is needed on the client.

`/list` and the online count still include bots (they are real players to the server and use slots; admins can tell who is a bot with `/bots`). The server list hover sample (names shown when you hover the player count in the multiplayer menu) does **not** list bots by default (`hideFromServerList`). Mods that build `Entry` records by hand and send `listed = true` are not covered (see below).

## Bot detection
`BotDetector` is an interface. Two detectors are installed:
- `CarpetBotDetector` (only loaded when `carpet` is present): `player instanceof carpet.patches.EntityPlayerMPFake`. This is the only class that references Carpet.
- `ConnectionBotDetector`: the player's connection class is named `FakeClientConnection` (Carpet and forks). Works without referencing Carpet.

## List
- **GUI** (needs LumenUI on the client, optional): a key, **unbound by default** (Controls, category LumenBotVanish), opens a searchable list with name, dimension and x y z. Button Refresh. The server rate limits requests (3 per 5 s per player) and sends at most 64 bots. Everybody with the mod can open it.
- **Chat** `/bots`: read only, for everybody, shows the same list (also works without the mod). Turn it off with `command=false`.
- The owner (who spawned a bot) is not shown: Carpet does not record it.

## Config (`config/lumenbotvanish.json`)
| option | default | meaning |
|---|---|---|
| hideFromTab | true | bots are sent as not listed (takes effect for packets built after a restart; a bot already shown is hidden when it respawns/reconnects) |
| hideFromServerList | true | bots are left out of the server list hover sample (the online count is unchanged) |
| command | true | register `/bots` (restart to change) |

## For other server mods (tab lists)
`dev.lumenmc.botvanish.api.BotRegistry.isBot(ServerPlayer)` tells you whether a player is a bot; `addDetector(BotDetector)` adds your own rule.

**LumenStyled** builds its custom tab list with vanilla `ClientboundPlayerInfoUpdatePacket`s (`UPDATE_DISPLAY_NAME`, header and footer packets), so the mixin already covers it: it never sends `listed = true` for a bot. It needs no change. If it ever builds its own `Entry` records or packets by hand, it should skip bots with `BotRegistry.isBot(player)` (soft dependency: check `FabricLoader.isModLoaded("lumenbotvanish")`).

## Build
`gradle build` (Java 25). `libs/` is not committed: put `lumenui-0.3.0+26.3.jar` and `fabric-carpet-26.3+v260915.jar` there (compile only). Tests: `gradle test` and the headless server test `gradle runServerTest` (port 25812, or `-PserverTestPort=N`; a simulated bot, no Carpet).

MIT license.
