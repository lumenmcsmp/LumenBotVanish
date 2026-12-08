# Changelog

## 0.1.0
- Bots (Carpet fake players) are sent with `listed = false` in every player info packet: hidden from the tab list for everybody, still rendered in the world.
- `BotDetector` interface with a Carpet adapter (loaded only when Carpet is present) and a generic `FakeClientConnection` check; public `BotRegistry.isBot(ServerPlayer)` API.
- LumenUI list screen (key unbound by default) over the `list_v1` / `request_v1` channels, rate limited, at most 64 bots.
- Read-only `/bots` chat command for everybody (config `command`).
- Config `config/lumenbotvanish.json` (`hideFromTab`, `command`). English and Spanish (es_ar).
- Tests: unit tests and a headless server test (join through the real `placeNewPlayer`).
