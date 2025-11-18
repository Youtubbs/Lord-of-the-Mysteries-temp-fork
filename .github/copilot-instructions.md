# Lord of the Mysteries – Copilot Instructions

## Project snapshot
- Minecraft Forge 1.20.1 mod targeting Java 17; core build in `build.gradle` wires ForgeGradle, Librarian mappings, GeckoLib, SmartBrainLib, Pehkui, JEI, ChatHeads, Jade, and Spark.
- Gradle metadata (mod id/version, dependency pins) live in `gradle.properties`; keep them in sync when bumping releases or CurseForge uploads.
- Source is under `src/main/java/net/swimmingtuna/lotm` with registries in `init/*`, data in `world/worlddata`, and capability helpers inside `caps/` + `capabilities/`.

## Build, run, data
- Use `./gradlew runClient` for dev gameplay (uses the `run/` folder) and `./gradlew runServer` for server validation; both inherit the JVM args configured in `minecraft.runs`.
- Regenerate assets/loot tables with `./gradlew runData`; datagen wires `DataGenerators` to `ModBlockStateProvider` and `ModGlobalLootModifiersProvide`, outputting into `src/generated` (already on the resource path).
- Ship builds with `./gradlew build`; Forge’s `reobfJar` runs automatically via the `jar` finalizer, so don’t skip it.

## Registries & content wiring
- Every content type has a matching `init` class (e.g., `ItemInit`, `BlockInit`, `EntityInit`), registered inside the `LOTM` constructor through a shared `IEventBus`; follow DeferredRegister patterns when adding things.
- New Beyonder items go under `item/BeyonderAbilities/<Pathway>`, registered in `ItemInit`, and surfaced to pathways by returning them from `BeyonderClass.getItems()`.
- Attributes, damage types, loot modifiers, particles, menus, etc. each have dedicated init classes; copy an existing entry to stay aligned with how Forge registries are wrapped.

## Beyonder pathways & capabilities
- Pathway logic lives in `beyonder/*Class.java` implementing `beyonder.api.BeyonderClass`; these files drive sequence stats, passive effects, and ability unlock tables (see `MonsterClass` for the full pattern).
- Player state is persisted via `BeyonderHolder` (registered through `BeyonderHolderAttacher`); always fetch data with `BeyonderHolderAttacher.getHolder(player)` or `BeyonderUtil` so capability sync stays aligned with `SimpleEntityCapabilityStatusPacket`.
- Reusable helpers (sequence checks, ally detection, spirituality costs, destruction toggles, etc.) live in `BeyonderUtil`; prefer calling those utilities over duplicating rules so server and client stay in lockstep.

## Event loop & ticking
- High-frequency ability logic should schedule callbacks through `events/NewEventLoop/EventManager` instead of ad-hoc ticking; registered functions run per-entity without spamming Forge events.
- Global tick hooks are centralized (e.g., `DivinationTickEvents`, `ServerEvents`, `ClientEvents`); add new Forge listeners there so they’re auto-registered via `@Mod.EventBusSubscriber` and respect sided logic.
- Many abilities rely on persistent NBT counters checked in these loops; reset them via the provided helpers so clean-up happens automatically.

## Divination system
- Entry points: every divination tool extends `item/divination/DivinationItemBase`, builds a `DivinationQuery`, and chooses a default `DivinationChannelMode` (FROZEN = cancel on movement, LIVE = allows movement). Commands such as `DivinateCommand` and the Astrolabe item share the same manager by forwarding their queries there.
- Player name queries now start full divination tasks so `/divinate <player> location` (and the Astrolabe shortcut) immediately emits vision ribbons while also honoring coordinate obfuscation rules.
- Task lifecycle: `DivinationTaskManager.start()` captures the caster’s anchor position/look vector, instantiates a `DivinationSearchTask`, and picks a `SearchStrategy` based on `DivinationTargetType` (see `strategy/*` for block/biome/entity/player/POI/structure variants). Work is advanced from `DivinationTickEvents` each server END tick using the task’s `stepBudget` so heavy searches don’t freeze the server.
- Interference & upkeep: manager tick loops enforce channel requirements (movement tolerance, spirituality costs) and periodically call `runInterferenceScan` to cancel visions when nearby enemies have higher `BeyonderUtil.getAntiDivination`. Use `DivinationConfig` to tune global limits (range caps, ribbon noise, spirituality costs) instead of sprinkling constants.
- Networking: state changes emit `DivinationPathUpdateS2C` (streaming ribbon polylines plus decoys) and `DivinationResultS2C` (final block/entity hits). Locate/Suggestion flows reuse the same SimpleChannel via `LocateRequest/Result` and `SuggestionRequest/Response` packets.
- Client stack: `DivinationRibbonClient` stores active ribbons; `DivinationRibbonOverlay` (2D HUD) and `client/render/DivinationPathWorldRenderer` (3D world pass) read from it when `DivinationItemBase.SPIRIT_VISION` and `ClientConfigs.DIVINATION_RIBBON_ENABLED` are true. Spirit Vision toggles via the `KeyBinding.SUGGESTIONS_GUI`/`SpiritVisionC2S` keybind and respects capability flags so overlays stop when disabled.
- Guidance & extras: when tasks finish successfully while holding a focus item, the manager spawns guidance ribbons (same packet path, higher alpha) and maintains them until the player stops channeling or runs out of spirituality. The manager also injects decoy ribbons for low-divination casters, so any new feature must preserve ribbon IDs per task to avoid client leaks.

## Networking & client rendering
- All packets register through `LOTMNetworkHandler.register()`; new packets need unique IDs, direction, encode/decode bodies, and `consumerMainThread` handlers.
- Client visuals mix GeckoLib animations, custom screens (`screen/`, `blocks/stations/*/gui`), and mixins listed in `src/main/resources/lotm.mixins.json`; keep the JSON in sync when renaming mixin classes.
- Rendering toggles for overlays, invisibility, and entity hiding communicate via `client/ClientEvents` plus packets like `SyncShouldntRenderHandPacketS2C`; keep UI work behind dist guards.
- Anti-divination bubbles keep full opacity while active—fade-out only starts after watchers leave the detection range, so don’t add client-side fade timers unless you also update `AntiDivinationBubbleClient`.

## Data, saves, and configs
- Long-lived world data (factions, calamity state, traveler waypoints) is stored under `world/worlddata`; use the provided static `get` accessors so Forge saves them with the level.
- Capability-backed data models (concealed spaces, potion recipes, scribed abilities, etc.) live in `capabilities/*`; each folder has both the storage object and helper utils—mirror those when introducing new mechanics.
- Gameplay toggles such as block-destruction protection are exposed via `Configs` (`client/ClientConfigs` + `client/Configs`); respect those settings when changing behavior.

## Conventions & gotchas
- Keep registries, packets, and mixins alphabetized where they already are—huge files like `ItemInit` rely on predictable grouping to avoid merge pain.
- Side-sensitive code must check `level.isClientSide()` or use `DistExecutor`; mixing server logic into client classes causes dedicated-server crashes.
- When adding new assets, mirror the `lotm:` namespace and update both `src/main/resources` and generated packs; remember `accessTransformer.cfg` controls private-field tweaks that the mixins rely on.

## Tooling & troubleshooting
- GitHub Desktop tends to crash while Minecraft is running with Copilot’s live agent enabled; if that happens, close GitHub Desktop before launching `./gradlew runClient`, or temporarily disable Copilot to stabilize the IDE.
