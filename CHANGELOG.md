# Changelog

## 0.3.0
- Commands: everything the mod offers now hangs from the single `/lumen` root (see the table in LumenMC `docs/COMANDOS.md`). The old `/lumen*` roots are gone, with no aliases.

## 0.2.0
- Every command now starts with `/lumen` (see the README); the old short names and aliases were removed.

## 0.1.1
- Bots no longer show in the server list hover sample (the online count still includes them). New option `hideFromServerList` (default true).
- A broken `config/lumenbotvanish.json` is no longer overwritten with the defaults (an error is logged and defaults are used until you fix it).
- A bot detector whose class disappeared (for example a Carpet update that renames `EntityPlayerMPFake`) is dropped instead of throwing on every player info packet; Carpet is probed before its detector is installed.
- Bot name and dimension are clipped to the packet limits, so an odd dimension id can never make the list packet fail.
- `runServerTest` port can be set with `-PserverTestPort=`.

## 0.1.0
- Bots (Carpet fake players) are sent with `listed = false` in every player info packet: hidden from the tab list for everybody, still rendered in the world.
- `BotDetector` interface with a Carpet adapter (loaded only when Carpet is present) and a generic `FakeClientConnection` check; public `BotRegistry.isBot(ServerPlayer)` API.
- LumenUI list screen (key unbound by default) over the `list_v1` / `request_v1` channels, rate limited, at most 64 bots.
- Read-only `/bots` chat command for everybody (config `command`).
- Config `config/lumenbotvanish.json` (`hideFromTab`, `command`). English and Spanish (es_ar).
- Tests: unit tests and a headless server test (join through the real `placeNewPlayer`).
