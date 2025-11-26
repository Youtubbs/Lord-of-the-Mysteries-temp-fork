# Divination System Overview

> This document has two parts:
> - **Part 1 – Players:** how divination feels and what the numbers mean.
> - **Part 2 – Developers:** how the code is wired, with Mermaid diagrams.

---

## Part 1 – For Players

### 1. Core ideas

Divination lets you "ask" the world for information:
- **Locate things** (blocks, biomes, structures, points of interest, entities, players).
- **Follow guiding threads** that appear as glowing ribbons, like seen in the anime.
- **Channel guidance** over time to keep a live arrow toward a target.
- **Protect yourself** (or hide from others) with anti‑divination bubbles and passive items.

Many effects scale from a hidden **Divination skill** and **Anti‑Divination skill** and your **Sequence**. Higher divination gives sharper, longer, and more accurate visions; higher anti‑divination punishes or distorts hostile visions.

When you start a divination, the server creates a background **search task** that works over several ticks instead of all at once. This keeps the server smooth even for big searches.

---

### 2. Search radius and difficulty

Most searches use a requested radius (for example from an item or command). The effective radius is limited and curved so very high values are hard to reach.

Let:
- $R_\text{raw}$ = requested radius.
- $R_\text{max}$ = `MAX_DIVINATION_DISTANCE`.
- $e$ = `RANGE_EXPONENT`.

**Formula (with variable names):**
$$R_\text{effective} = \min\bigl(R_\text{max},\; R_\text{raw}^e\bigr)$$

**Formula (with default values):**
$$R_\text{effective} = \min\bigl(50000,\; R_\text{raw}^{1.25}\bigr)$$

So doubling the requested radius more than doubles the difficulty, and very large requests quickly cap out.

Block prism scans (for locating a specific block) add an extra skill‑based limit:
- Your divination level $D$ controls how many **layers per second** are checked.
- It smoothly moves between:
  - `BLOCK_PRISM_MIN_LAYERS_PER_SECOND` = 1.0 (very low skill)
  - `BLOCK_PRISM_MAX_LAYERS_PER_SECOND` = 15.0 (high skill)

**Layers per second (names):**
$$L_\text{rate} = \text{lerp}\bigl(D / D_{\max},\; L_{\min},\; L_{\max}\bigr)$$

**Layers per second (defaults):**
$$L_\text{rate} = \text{lerp}\bigl(D / 40,\; 1.0,\; 15.0\bigr)$$

The number of layers the scan is allowed to reach after $t$ seconds is roughly:

$$L_\text{allowed} \approx t \cdot L_\text{rate}$$

This is why low divination skills feel slow and high skills “burn” through distance faster.

---

### 3. Ribbon accuracy, wobble, and decoys

Ribbons are not perfectly straight. Lower skill and stronger enemy defenses make them shake and wander.

We use a normalized divination skill:
- $D$ = your divination level.
- $D_\text{max}$ = `MAX_DIVINATION_LEVEL`.
- $$s = \text{clamp}(D / D_\text{max},\; 0,\; 1).$$

From this we look up two values using smooth tables:
- **Sway magnitude** in blocks (`DIVINATION_SWAY_LEVELS`).
- **Randomness** factor (`DIVINATION_RANDOMNESS_LEVELS`).

Conceptually:

**Variable‑name form:**
- $\text{sway}(s) = \text{sampleLevel}(\text{DIVINATION\_SWAY\_LEVELS}, s)$
- $\text{random}(s) = \text{sampleLevel}(\text{DIVINATION\_RANDOMNESS\_LEVELS}, s)$

**Default table samples:**
- At lowest skill ($s=0$): sway ≈ 3.2 blocks, randomness ≈ 0.55.
- At highest skill ($s=1$): sway ≈ 0.075 blocks, randomness ≈ 0.02.

Enemy anti‑divination adds **extra wobble**:
- $A_\text{max}$ = highest anti‑divination along the path.
- Extra difference $\Delta = \max(0, A_\text{max} - D)$.

**Interference wobble (names):**
$$W_\text{interfere} = (\Delta / D_\text{max}) \times 8.0$$

**Interference wobble (defaults):**
$$W_\text{interfere} = \Delta / 40 \times 8.0$$

The final sway size is roughly:
$$W_\text{final} = \text{sway}(s) + W_\text{interfere}$$

This controls how far the ribbon can drift from the ideal straight line.

On top of this, at low and medium divination levels the system can spawn **decoy ribbons**:
- The true path is always there, but extra fake threads branch off.
- The lower your divination is, the more decoys you can get and the further they drift.
- As your divination approaches the purge level (`DECOY_PURGE_LEVEL`), the chance of decoys appearing drops to zero.

In words:
- At $D < \text{DECOY\_PURGE\_LEVEL}$ you may see 1–5 fake paths during a cast.
- At $D \geq \text{DECOY\_PURGE\_LEVEL}$ you only see the real path; decoys are fully disabled.

With default values, this means:
- If your divination level is **below** `DECOY_PURGE_LEVEL` (currently set to 7), the system can create decoy threads.
- Once your divination reaches **7 or higher**, only the real ribbon is shown.

---

### 4. Spirit Vision drain and corruption

When you toggle **Spirit Vision** on, your spirituality drains over time. The drain grows the longer you keep it active in one stretch.

Let:
- $c_0$ = `SPIRIT_VISION_BASE_DRAIN_PER_SECOND` (base cost).
- $t$ = seconds elapsed since you turned it on.
- $k$ = `SPIRIT_VISION_DRAIN_RAMP_DIVISOR`.
- $t_\text{max}$ = `SPIRIT_VISION_MAX_ELAPSED_SECONDS`.

**Variable‑name drain per second (simplified):**
$$c(t) \approx c_0 + t / k,$$
clamped so $t \le t_\text{max}$.

**Default drain per second:**
$$c(t) \approx 1.0 + t / 3.0,\quad t \le 50$$

Sequences below `SPIRIT_VISION_SEQUENCE_EXEMPT_THRESHOLD` or divination above `SPIRIT_VISION_DIVINATION_EXEMPT_LEVEL` can ignore or reduce this drain.

STUBBED FOR FUTURE RELEASE; WAYYY TOO LAGGY RN:

"

If you stare at much stronger beings while Spirit Vision is active, you gain **corruption**:
- Base rate: `SPIRIT_VISION_CORRUPTION_RATE_PER_SECOND` = 0.25.
- Extra per sequence step past a gap: `SPIRIT_VISION_CORRUPTION_RATE_PER_SEQUENCE` = 0.15.

Let:
- $\Delta S$ = defender sequence − your sequence.
- $S_\text{gate}$ = `SPIRIT_VISION_CORRUPTION_SEQUENCE_DELTA` (3).

**Variable‑name corruption per second:**
$$r_\text{corr} = r_0 + r_\text{seq} \cdot \max(0, \Delta S - S_\text{gate})$$

**Defaults:**
$$r_\text{corr} = 0.25 + 0.15 \cdot \max(0, \Delta S - 3)$$

Corruption **strain** goes up while you do this and down when you rest. If it passes `SPIRIT_VISION_CORRUPTION_STRAIN_THRESHOLD` (10.0), Spirit Vision can be forced off and you may be locked out for a while.

"

---

### 5. Anti‑divination bubbles and backlash damage

When a hostile divination hits someone protected by anti‑divination, the system applies a **defense gate** based on the ratio between divination and anti‑divination.

Let:
- $D$ = caster divination.
- $A$ = defender anti‑divination.
- $r = D / A$ (with a small floor to avoid divide‑by‑zero).

We compare $r$ against thresholds:
- `DIVINATION_DEFENSE_RATIO_FAIL_FULL` = 0.6
- `DIVINATION_DEFENSE_RATIO_FAIL_PARTIAL` = 0.8
- `DIVINATION_DEFENSE_RATIO_SUCCESS` = 1.0
- `DIVINATION_DEFENSE_RATIO_REVEAL` = 1.3

Roughly:
- $r < 0.6$ -> complete failure, heavy backlash.
- $0.6 \le r < 0.8$ -> partial failure.
- $0.8 \le r < 1.0$ -> bloody success.
- $1.0 \le r < 1.3$ -> success, no coordinates even if applicable normally.
- $r \ge 1.3$ -> success with exact coordinates if applicable.

Backlash damage is based on:
- Base damage potential (`DIVINATION_DIRECT_DAMAGE_POTENTIAL` or `DIVINATION_BUBBLE_DAMAGE_POTENTIAL`).
- A global damage multiplier `DIVINATION_DAMAGE_MULTIPLIER`.
- A **severity** between 0 and 1 (how deep the path entered the bubble).
- A gate‑specific **damage factor** and sequence mitigation.

**Variable‑name backlash damage:**
$$\text{damage} = B \cdot s \cdot f_\text{gate} \cdot f_\text{seq} \cdot M$$
where:
- $B$ = base potential (direct or bubble).
- $s$ = severity.
- $f_\text{gate}$ = gate damage factor.
- $f_\text{seq}$ = defender/attacker sequence multiplier.
- $M$ = `DIVINATION_DAMAGE_MULTIPLIER`.

**Default high‑level example (direct player divination):**
- $B = 24.0$ (direct damage potential).
- $M = 0.25$ (global multiplier).

So, roughly:
$$\text{maxDamage} \approx 24.0 \times 1.0 \times 1.0 \times 1.0 \times 0.25 = 6.0\text{ hearts of raw damage before armor rules.}$$

Bubbles use 3/4 of the direct potentials by default, so they are slightly softer but can trigger longer **damage‑over‑time** retaliation.

---

### 6. Passive divination (early / incomplete)

There is also a system of **passive divination** items being developed. These do not need to be actively used every time; instead they just sit in your inventory (you have to toggle them on though) and can potentially:
- Apply a small constant spirituality drain (depending on the item).
- Adjust how clearly you see divination results (by increasing divination level).
- Sometimes interact with anti‑divination bubbles and coordinate hiding.

This feature is **incomplete** and may change between versions, but examples of currently implemented debug items include:
- **Pulsating Eye** – divinates all entities within your anti-divination bubble.
- **Shroud of Secrets** – makes it harder for others to divine you, and can bend or hide incoming visions.
- **Blackened Shawl** – a concealment layer that works by reporting false coordinates to the divinator. 

Internally, each passive divination item has a per‑tick drain value. The effective drain per tick is scaled by a global factor:

- Variable‑name form:
  $$d_\text{effective} = d_\text{base} \cdot S_\text{passive}$$
  where $d_\text{base}$ is the item’s base drain and $S_\text{passive}$ is `PASSIVE_IDEAL_DRAIN_SCALE`.

- Default form:
  $$d_\text{effective} = d_\text{base} \cdot 0.20$$

Threads and highlights from these items are refreshed at most every `PASSIVE_THREAD_UPDATE_INTERVAL_TICKS` (default 5 ticks), which keeps server cost under control.

As the mod updates, more passive divination items may appear, but the idea stays the same: small background costs in exchange for always‑on divination effects.

---

### Commands: `/divinate` and Focus

The mod exposes a single entrypoint command: `/divinate`. It mirrors the old chat-based flows but is explicit so the system can scale penalties and apply "focus" tiers based on held items and context.

Common subcommands and what they do:
- `stop` — Cancel your current active divination task if one exists. Returns a failure message if nothing is running.
- `set_divination_scanning_box <n>` — Force the block‑prism scan to use an `n x n` square. The server suggests sensible values based on your current divination skill and clamps to a safe maximum. Use this to bias the search shape when locating blocks.
- `clear_divination_scanning_box` — Remove a previously set scan box override and return to default behavior (max possible n value).
- `anti_div_bubble_size <value>` — Set an explicit anti‑divination bubble radius for yourself. The value is clamped between `ANTI_DIV_BUBBLE_MIN_RADIUS` and the computed max for your current state.
- `clear_anti_div_bubble_size` — Clear your bubble radius override and return to automatic sizing (max possible radius).
- `anti_div_bubble_status on|off` — Enable or disable your anti‑divination bubble. Additional flags:
  - `anti_div_bubble_status hidden <true|false>` — Make the bubble hide from low‑skill diviners.
  - `anti_div_bubble_status hide_bubble_to_self <true|false>` — Hide the bubble from your own client.
- `passive_item_spirituality_use <percent|ratio>` — Configure how much of your spirituality regeneration passive items may reserve (accepts `0.2` or `20` to mean 20%). This updates the passive capability and reports the rounded percent.
- `<query>` (greedy string) — A general quick query (e.g., a registry id, player query, or structure name). The command hands the raw query to the `Astrolabe` handler and attempts to interpret it; use this for ad‑hoc locate calls. You can also just use the GUI to divinate (default key is G).

Running `/divinate` with no arguments prints brief usage and suggested utilities.

How "Focus" affects divination
--------------------------------
"Focus" is the in‑game concept used to represent a proper divination setup for a cast. Focus is typically provided by holding or using a dedicated divination item (for example, the `Astrolabe` or other channeling items) and can be affected by passive items. The engine applies focus tiers during a cast which influence several runtime decisions:
- Precision: a focused cast reduces ribbon sway and randomness, making results more stable and reliable.
- Budget: focus increases the effective per‑tick work budget (layers per second / search points) and can permit a larger scanning box for block prism searches.
- Decoys: having a valid focus reduces the chance and volume of decoy ribbons; higher focus tiers can fully suppress decoys below the `DECOY_PURGE_LEVEL` threshold.
- Costs & penalties: some focus tiers allow more aggressive searches but may also change spiritual cost scaling or sequence penalties; the command system intentionally scales penalties by held items so that using a poor focus is more costly.

In practice: hold a proper divination focus item (or enable a designated focus state) when you need accurate coordinates or fast searches; use passive items for always‑on small bonuses. For implementation details (how focus tiers are evaluated and where they apply), see `DivinateCommand` and `Astrolabe.handleDivinationCommand` in the code, and consult this README's developer section.

---

### 6. Unlock flow – Divination progression

Below is a flow of what actually unlocks at important divination levels using the **default** config values.

```mermaid
flowchart TD
  L0[Level D = 0-5<br>Very weak divination] --> L1
  L1[Level D >= 6<br>Highlights with Spirit Vision] --> L2
  L2[Level D >= 7<br>Decoy ribbons removed] --> L3
  L3[Level D >= 12<br>Highlights without Spirit Vision] --> L4
  L4[Level D >= 20<br>Full coordinate precision]
```

Key breakpoints with their default numeric values:
- `DIVINATION_SPIRIT_VISION_HIGHLIGHT_THRESHOLD` = **6.0**
  - Below this, you will not see result highlights even with Spirit Vision on.
  - At or above 6, you can see block / entity highlights while Spirit Vision is active.
- `DECOY_PURGE_LEVEL` = **7**
  - Below 7, hostile and low‑skill casts can spawn decoy ribbons.
  - At or above 7, the system stops generating decoy ribbons for you.
- `DIVINATION_BASE_HIGHLIGHT_THRESHOLD` = **12.0**
  - At or above 12, you can see result highlights **even without** Spirit Vision enabled.
- `COORD_FULL_PRECISION_LEVEL` = **20**
  - Below 20, reported coordinates may be noisy or rounded.
  - At or above 20, successful divinations can return full, sharp coordinates (subject to anti‑divination).

---

## Part 2 – For Developers

### 1. Major components

- `DivinationItemBase` – abstract base for all divination items. Holds the **default channel mode** (FROZEN or LIVE) and exposes `beginSearch(ServerPlayer, DivinationQuery)`.
- `DivinationQuery` – immutable search parameters (target type, key, radius, step budgets, minimum channel time).
- `DivinationTargetType` – enum of BLOCK, BIOME, ENTITY, PLAYER, STRUCTURE, POI.
- `DivinationTaskManager` – central server manager:
  - Owns active `DivinationSearchTask`s per player.
  - Ticks tasks, interference, Spirit Vision sharing, highlights, and retaliation.
  - Uses `DivinationConfig` to tune all constants.
- `DivinationSearchTask` – per‑cast state machine (SEARCHING, SUCCESS, FAIL, etc.) that calls a `SearchStrategy`.
- Strategy implementations:
  - `BlockSearchStrategy`, `BiomeSearchStrategy`, `EntitySearchStrategy`, `PlayerSearchStrategy`, `POISearchStrategy`, `StructureSearchStrategy`.
- Client visual stack:
  - `DivinationRibbonClient` + `DivinationPathWorldRenderer` + `DivinationRibbonOverlay` for ribbons.
  - `DivinationResultClient` + `DivinationBlockHighlightRenderer` + `DivinationEntityHighlightRenderer` for results.
  - `SpiritVisionHelper`, `ClientEvents`, and `KeyBinding` for Spirit Vision toggles.

Networking lives in `LOTMNetworkHandler` and packet classes like:
- `DivinationPathUpdateS2C`, `DivinationRibbonCleanupS2C` (stream ribbons).
- `DivinationResultS2C` (final hit summary).
- `LocateRequestC2S` / `LocateResultS2C` and `SuggestionRequestC2S` / `SuggestionResponseS2C`.
- `SpiritVisionC2S` / `SpiritVisionStateS2C` for Spirit Vision toggling.

---

### 2. Creating a new channeling divination item

A **channeling** item keeps an ongoing connection while the player maintains focus.

Steps:
1. **Subclass** `DivinationItemBase` in the appropriate package.
2. In the constructor, pass a `DivinationChannelMode` (usually `FROZEN` if movement should cancel, `LIVE` if movement is allowed):
   ```java
   public class MyChannelingItem extends DivinationItemBase {
       public MyChannelingItem(Properties props) {
           super(props, DivinationChannelMode.FROZEN);
       }
       // ...
   }
   ```
3. Implement `beginSearch`:
   - Build a `DivinationQuery` with the right `DivinationTargetType`, radius, `searchPoints`, `perTickBudget`, and `minChannelTicks`.
   - Call `DivinationTaskManager.get().start(player, query, defaultChannelMode())`.
   - Return the created `DivinationSearchTask`.
4. In your `use` or `useOn` handler, call `beginSearch` server‑side and handle cooldowns or messages.

The manager will:
- Tick the task each server tick.
- Charge spirituality using `computeChannelingCost` and `CHANNELING_SPIRITUALITY_*` config values.
- Send `DivinationPathUpdateS2C` ribbons and `DivinationResultS2C` when done.

---

### 3. Creating a new passive divination item

A **passive** divination item lives inside the passive inventory system and runs automatically.

High‑level steps:
1. Implement `PassiveDefinition` for your item and return a unique `ResourceLocation id()`.
2. In `computeIdealDrain(PassiveContext ctx)`:
   - Choose a base per‑tick drain.
   - Multiply by `DivinationConfig.PASSIVE_IDEAL_DRAIN_SCALE` if you want to respect global tuning.
3. In `apply(PassiveContext ctx)`:
   - Read the owner (`ctx.owner()`), current drain ratio, and any scheduled actions.
   - For divination items, you can:
     - Adjust highlight rules.
     - Call into `DivinationTaskManager.handlePassiveBubbleDivination` or related helpers.
     - Register background tasks that sync with Spirit Vision.
4. Register your passive in `PassiveItemBootstrap` (or the existing passive registry) so the item gets the correct `PassiveDefinition` and slot rules.
5. Ensure your item hooks into `PassiveInventoryManager` through the existing capability.

Passive divination items should use:
- `PASSIVE_DIVINATION_CORRUPTION_PER_PLAYER` to add corruption when they "tag" players.
- `PASSIVE_THREAD_UPDATE_INTERVAL_TICKS` to keep background thread updates throttled.

---

### 4. Client ↔ Server interactions (per‑cast)

This is a typical flow for a divination item that performs a search and shows ribbons and results.

```mermaid
sequenceDiagram
    participant C as Client Player
    participant CI as Client Item
    participant S as Server
    participant TM as DivinationTaskManager
    participant STR as SearchStrategy
    participant CL as Client Renderers

    C->>CI: Use divination item
    CI->>S: Item use packet / action
    S->>TM: start(player, query, channelMode)
    TM->>STR: Create strategy based on target type
    loop Each server tick
        TM->>STR: step(level, task, budget)
        STR-->>TM: steps used, optional found position
        TM->>C: DivinationPathUpdateS2C (ribbon samples)
        C->>CL: Update ribbons in DivinationRibbonClient
    end
    TM->>C: DivinationResultS2C (final result)
    C->>CL: Show brief UI result + highlights
```

Spirit Vision sharing and anti‑divination bubbles sit alongside this loop and may cancel or modify tasks.

---

### 5. Spirit Vision toggle protocol

```mermaid
sequenceDiagram
    participant C as Client
    participant K as Keybinding
    participant S as Server
    participant SVH as SpiritVisionHelper

    C->>K: Press Spirit Vision key
    K->>S: SpiritVisionC2S
    S->>SVH: Toggle active flag for player
    SVH->>S: Compute new drain/lockout state
    S->>C: SpiritVisionStateS2C(active?)
    C->>C: Update DivinationItemBase.SPIRIT_VISION and overlays
```

---

### 6. System‑level architecture (big picture)

```mermaid
flowchart LR
    subgraph Client
        PI[Player Input<br/>Items & Keys]
        RIB[DivinationRibbonClient]
        RES[DivinationResultClient]
        VIS[Renderers & Overlays]
    end

    subgraph Server
        DI[DivinationItemBase<br/>+ concrete items]
        Q[DivinationQuery]
        TM[DivinationTaskManager]
        ST[DivinationSearchTask]
        STR[SearchStrategy impls]
        CFG[DivinationConfig]
        SVH2[SpiritVisionHelper]
        BUB[AntiDivinationBubbleManager]
        PASS[PassiveInventory & Passives]
    end

    PI -->|use item / key| DI
    DI --> Q --> TM
    TM --> ST --> STR
    ST --> TM

    TM --> CFG
    TM --> SVH2
    TM --> BUB
    TM --> PASS

    TM -->|DivinationPathUpdateS2C| RIB
    TM -->|DivinationResultS2C| RES
    RIB --> VIS
    RES --> VIS

    PI -->|SpiritVisionC2S| SVH2
    SVH2 -->|SpiritVisionStateS2C| VIS
```

This diagram shows that **DivinationTaskManager** sits at the center: it coordinates tasks, interference, highlights, passive hooks, and all network packets. Most new divination behavior should plug in through either a new `SearchStrategy`, a new `DivinationItemBase` subclass, or a passive using the existing capabilities.