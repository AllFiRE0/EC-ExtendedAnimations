# ExtendedAnimations for ExcellentCrates 7.2.0

Addon for Leaf/Paper 26.3 (MC 26.3, Java 25). Adds two animation providers with **fully YAML-configurable** profiles:

| Provider | Folder | Purpose |
|---|---|---|
| `legacy_menu` | `objects/animations/legacy_menu/` | Old GUI/menu animations: `csgo`, `mystery`, `roulette`, `enclosing`, `storm`, `chests_full`, `chests_mini`, `selective_1`, `selective_3`, `hacking_x4`, `tnt_ignite`, `anim_1`, `spin_1`, `spin_3_rows`, `wander` |
| `enhanced_world` | `objects/animations/enhanced_world/` | World/display animations: `csgo_plus` (linear CS:GO reel), `circle_plus` (circular orbit), `vertical_wheel_plus` (vertical counter-clockwise wheel), `broken_crate` (spill / falling sign), `simple_roll_plus`, `hologram_roll`, `instant`, `firework` |

Profile key format: `<provider>:<file name without .yml>`, for example `enhanced_world:csgo_plus`.

---

## Installation

1. Put `ExtendedAnimations-1.0.0.jar` into the server `plugins/` folder.
2. Restart the server. On first boot the addon creates all missing profile YAML files in the ExcellentCrates data folder and never overwrites existing ones.
3. Enable the profile on a crate:

```yaml
# objects/crate/<your-crate>.yml
animation:
  enabled: true
  profile: enhanced_world:csgo_plus       # or circle_plus / vertical_wheel_plus / broken_crate
```

4. After editing any YAML run `/ecrates reload`.

The profiles are pre-created for convenience at:

- `plugins/ExcellentCrates/objects/animations/enhanced_world/csgo_plus.yml`
- `plugins/ExcellentCrates/objects/animations/enhanced_world/circle_plus.yml`
- `plugins/ExcellentCrates/objects/animations/enhanced_world/vertical_wheel_plus.yml`
- `plugins/ExcellentCrates/objects/animations/enhanced_world/broken_crate.yml`
- `Desktop/ExcellentCrates/objects/animations/enhanced_world/` (your working copies)

---

## The CS:GO reel (`enhanced_world:csgo_plus`)

- Uses `location.mode: SMART`: in front of the player's face for hand openings, above the crate block for right-click openings (`location.block.y_offset: 1.4`).
- Items travel **right → left** (`csgo.direction: RIGHT_TO_LEFT`).
- The reel is generated once: every item keeps its identity while scrolling, and the won prize stops in the centre on the last slot.
- Every part of the hologram — text lines, panel, background colour, opacity, bob, spin, icon — is configurable under `hologram`.

Key CS:GO knobs:

| Key | Meaning |
|---|---|
| `csgo.total_rolls` | Number of reel positions |
| `csgo.duration_ticks` | Spin length in ticks (20 ticks = 1 second) |
| `csgo.finish_tick_delay` | Pause after the reel stops |
| `csgo.visible_radius` | How many items are visible on each side of the centre |
| `csgo.item_spacing` | Horizontal gap between items |
| `csgo.min_scale` / `csgo.max_scale` | Edge / centre item scale |
| `csgo.scale_exponent` | How fast items grow towards the centre |
| `csgo.direction` | `RIGHT_TO_LEFT` or `LEFT_TO_RIGHT` |
| `csgo.row_offset_x/y/z` | Move the whole reel |
| `csgo.text_template` | Text under each item, e.g. `&e%reward_name%` |
| `csgo.text_scale` | Scale multiplier for that text |
| `csgo.lock_winner_in_center` | Default `false`. If `true`, pins **only** the winning slot at the centre during the final approach (never replaces other items) |
| `csgo.center_lock_radius` | Final approach length (in reel slots) used by `lock_winner_in_center` |
| `csgo.text_color_mode` | `AUTO` (default), `LEGACY`, `MINIMESSAGE` or `PLAIN` for item text |
| `csgo.global_scale` | Multiplier for every reel item and its text |
| `csgo.item_scales` | Per-reward / per-index size multipliers (see below) |
| `csgo.easing` | `LINEAR`, `EASE_OUT_CUBIC`, `EASE_IN_OUT_QUAD`, `EASE_OUT_QUART` |
| `csgo.item_transform` | `GUI` (recommended), `FIXED`, `HEAD`. `FIRSTPERSON_*` / `THIRDPERSON_*` are ignored for world reels: they attach the item to the camera/right hand, which makes it appear huge and jump to the front-right |
| `csgo.glow_winner` / `csgo.glow_color_from_rarity` | Winner-only glow; it does not replace the keys below |
| `csgo.item_glow` / `csgo.item_glow_color` | Glow every scrolling item with a configurable colour |
| `csgo.text_glow` / `csgo.text_glow_color` | Glow every item label with a configurable colour |
| `sounds.spin` / `sounds.finish` | Reel tick cue and stop cue. Defaults: `block.note_block.bell;0.7;1.0` and `block.note_block.chime;0.8;1.0` (soft chime, not an explosion) |
| `sounds.spin_interval_ticks` | Cooldown for the older roll modes. Reels always emit one cue per actual slot change, even if an old profile still says `10` |
| Diagnostics | `/eadiag` prints `build=...`, `last reel: ...` and `spin cues played: N` with the effective sound, interval, duration and easing actually loaded by the server |

### Item sizes

`csgo.item_scales` is a map. A key can be a reward id, an absolute reel index, `slot_N` or `index_N`:

```yaml
csgo:
  global_scale: 0.56     # csgo_plus: 30% smaller than the old 0.8
  max_scale: 0.6         # centre item size before global_scale
  text_scale: 0.7        # text under each item, also 30% smaller
  item_scales:
    raw_gold: 1.5        # every raw_gold item in the reel
    copper_ingot: 0.8
    16: 1.4              # reel index 16 — the winning item's stop position by default
    slot_16: 1.4
    index_16: 1.4
```

Final size = `global_scale * matching reward id * matching index`. If no entry matches, the multiplier is just `global_scale`.

---

## Circular orbit (`enhanced_world:circle_plus`)

The same deterministic reel as CS:GO, but the items travel around a **horizontal ring** and every item/label is billboarded to the player. The winning item stops at the point of the ring closest to the player, not at a fixed world direction. Display translations are converted from world space into the viewer-facing billboard frame, so the winning item lands exactly at the ring pointer instead of being shifted sideways. It uses all shared `csgo.*` size/timing keys plus:

| Key | Meaning |
|---|---|
| `type` | `CIRCLE` |
| `circle.radius` | Radius of the horizontal ring in blocks (`1.28` in the shipped preset, 20% smaller than the old `1.6`) |
| `circle.item_count` | Number of simultaneously visible items |
| `circle.duration_ticks` | Spin length in ticks |
| `circle.finish_tick_delay` | Pause after the reel stops |
| `circle.direction` | `COUNTERCLOCKWISE` (default) or `CLOCKWISE` |
| `circle.billboard` | `CENTER` (default) or `FIXED`; viewer-facing modes get world offsets converted to local space |

## Vertical wheel (`enhanced_world:vertical_wheel_plus`)

A vertical XY ring, like a Spin wheel seen edge-on. It turns **counter-clockwise** by default and the winning item stops at the **top**, enlarged like the centre item of the CS:GO reel, so the won reward is always visible as an item. The item name is above the item; the chance is below it. Chance is computed as `Reward.getWeight() / sum(available rewards weights) * 100` and formatted with `%chance%`.

| Key | Meaning |
|---|---|
| `type` | `VERTICAL_WHEEL` |
| `vertical_wheel.radius` | Radius of the vertical ring in blocks (`1.12` in the shipped preset, 30% smaller than the old `1.6`) |
| `vertical_wheel.billboard` | `FIXED` (default) keeps items/labels in one flat orientation instead of turning with the camera |
| `vertical_wheel.item_scale` | Extra multiplier for wheel items only; `1.68` = `csgo.global_scale 0.56 × 1.68 = 0.941` (20% bigger than the previous `1.4` preset) |
| `vertical_wheel.text_scale` | Name-label scale for wheel items only; `0.84` replaces the shared `csgo.text_scale: 0.7` |
| `vertical_wheel.chance_scale` | Chance-label scale; `0.84` (20% bigger than `0.7`) |
| `vertical_wheel.winner_scale` | Extra multiplier for the winning item only; `1.6` = 60% bigger, pinned to the top of the wheel |
| `vertical_wheel.item_count` | Number of simultaneously visible items |
| `vertical_wheel.duration_ticks` | Spin length in ticks |
| `vertical_wheel.finish_tick_delay` | Pause after the reel stops |
| `vertical_wheel.direction` | `COUNTERCLOCKWISE` (default) or `CLOCKWISE` |
| `vertical_wheel.show_chance` | Show the chance line under every item |
| `vertical_wheel.chance_template` | Chance text; `%chance%` already includes `%`, `%chance_value%` is the raw number |
| `vertical_wheel.name_template` | Item name above the item |
| `vertical_wheel.name_offset_y` | Height of the name above the item (`0.62`, up from `0.42` so it no longer touches the item) |
| `vertical_wheel.chance_offset_y` | Distance of the chance line below the item (`0.62`) |
| `vertical_wheel.chance_scale` | Size multiplier of the chance line |
| `vertical_wheel.text_depth` | Small forward nudge (`0.03`) so labels render in front of the item instead of inside it |

Wheel items and labels use a FIXED billboard and are rotated once towards the opening player, so they lie evenly without following the camera. Both ring profiles keep the reward-spoiler line in `hologram.lines` commented out; `vertical_wheel_plus` has no crate-name line at all and its hologram offset defaults to `0.0` (wheel centre).

## Broken crate (`enhanced_world:broken_crate`)

A physical crate breaks open instead of spinning. The persistent idle hologram is hidden for the whole animation and restored/faded normally afterwards; the animation's own `hologram.lines` (crate name) is the sign that falls to the ground behind the crate.

- **Right-click a block:** 8 flat `ItemDisplay` items spill out with real gravity and land on the ray-traced block surface around the crate. Every `pickup_interval_ticks` (40 by default = 2 s) one decoy vanishes with `pickup_sound`. The prize is never picked up; it rises, grows to `winner_scale`, flies into the player's body and the reward is granted when the animation ends. The sign uses `hologram.billboard: FIXED`, is knocked `sign.back_offset` blocks to the **back side** of the crate (away from the player), falls under gravity and tips on `sign.tilt_axis` (`X` = backwards/away from the player, `Z` = sideways). It lands on the real surface and plays `sign.impact_sound`; it never passes through the block or hovers at a hard-coded height.
- **Open from hand:** the 8 items burst sideways from the exact clicked coordinate and fall under gravity to the ground below it. They stay visible for `hand_hold_ticks` (70 = 3.5 s), gather at that ground position + `hand_gather_y`, slowly rise while one decoy is removed every `hand_remove_interval_ticks` with `pickup_sound`. The prize alone hovers for `hand_winner_hold_ticks` (60 = 3 s), then `pop_particle` + `pop_sound` (`pitch 1.5`, quiet firework pop) fire and it flies into the player. The reward is granted after the flight.

Every value is in the `settings.broken_crate` section of `broken_crate.yml`:

| Key | Meaning |
|---|---|
| `item_count` | Number of spilled items, prize included (`8`) |
| `item_scale` / `item_transform` | Spilled item size and transform (`GROUND` = lying flat) |
| `spill_radius` / `spill_height` | Burst speed radius and legacy vertical jitter of the throw (landing height is ray-traced) |
| `spill_ticks` / `spill_sound` | Burst duration and chest-open sound |
| `gravity` / `launch_y` / `ground_offset` | Downward acceleration, initial upward speed and gap above the hit block surface |
| `text_ground_offset` | Small gap above the surface for item name labels (`0.02`); the chance label is beside the name, so it never sinks into the floor |
| `pickup_interval_ticks` | Ticks between decoy pickups (`40` = 2 s) |
| `pickup_order` | `RANDOM` (default), `INWARD` or `OUTWARD` |
| `pickup_sound` | Sound at each vanished decoy / gathered decoys |
| `winner_scale` | Winner size at the end of the rise (`1.6`) |
| `win_rise_ticks` / `win_rise_height` | Rise above its landing spot |
| `win_fly_ticks` / `win_sound` | Flight into the player and win sound |
| `hand_radius` / `hand_scatter_y` / `hand_scatter_ticks` | Sideways burst ring, vertical jitter and duration around the clicked coordinate |
| `hand_hold_ticks` | Delay before the surviving items start gathering (`70` = 3.5 s) |
| `hand_gather_ticks` / `hand_gather_y` | Gather duration and height above the clicked coordinate |
| `hand_remove_interval_ticks` | Ticks between each decoy vanishing during the slow lift (`5`) |
| `hand_lift_ticks` / `hand_lift_height` / `hand_winner_scale` | Slow rise and final prize size |
| `hand_winner_hold_ticks` / `hand_fly_ticks` | Prize hover (`60` = 3 s) and flight into the player after the pop |
| `pop_sound` / `pop_particle` | Quiet pitch-1.5 firework pop and its particle burst |
| `sign.enabled` / `sign.block_only` | Falling crate-name sign (block openings only by default) |
| `sign.fall_ticks` / `sign.drop_height` / `sign.tilt_degrees` / `sign.bounce` | Fall duration, start height above the crate, tip angle and legacy settle value |
| `sign.back_offset` / `sign.tilt_axis` | Horizontal knock-back distance and tip axis (`X` = backwards away from the player, `Z` = sideways) |
| `sign.ground_offset` | Resting height of the falling sign above the surface (`0.25`), independent of item labels |
| `sign.impact_sound` | Sound when the sign hits the crate |
| `debris.enabled` | Lying name/chance fragments beside each item |
| `debris.template` / `debris.chance_template` / `debris.show_chance` | Fragment text (`%reward_name%`, `%chance%`) |
| `debris.scale` / `debris.offset_x` / `debris.offset_y` / `debris.offset_z` / `debris.tilt_degrees` | Fragment size, offset from its item and lying angle |
| `debris.chance_offset` | Horizontal distance from the name to the `%chance%` label (`0.34`); they lie side-by-side, not stacked vertically |

Use `hologram.y-offset: 0.1` and `location.block.y_offset: 1.0` (shipped preset): ExcellentCrates reports the integer block base, so the burst starts at the block centre. Final item and sign heights are found with a downward block ray-trace, so no per-world Y calibration is needed. `/eadiag` prints the last broken-crate startup (`mode=BLOCK/HAND`, item count, pickup interval, scales, gravity, sign offset/axis and all hand timings).

### Particles

`particles.enabled` is a master switch and is **false by default in `csgo_plus`**, so no particles or fireworks appear in front of the player's face. `particles.finish` supports `delay_ticks`, counted from the moment the reel stops:

```yaml
particles:
  enabled: false         # master switch; set true to allow the emitters below
  spin:
    enabled: false       # foreground effect; keep false to avoid covering the reel
    name: CLOUD
    count: 3
  finish:
    enabled: true
    delay_ticks: 10
    name: HAPPY_VILLAGER
    count: 24
```

Set `particles.enabled: false` to disable all particles at once, or set `enabled: false` inside a specific section to disable only that emitter. `effects.fireworks` is also `false` by default for the same reason.

If white particles still appear, they may come from ExcellentCrates itself: check the crate file (`objects/crate/<crate>.yml`) and set:

```yaml
effect:
  enabled: false
```

---

## Global `config.yml`

```yaml
settings:
  enabled: true
  debug: false
  prefix: '&8[&6ExtendedAnimations&8] &7'
  defaults:
    spin-sound: 'minecraft:block.note_block.banjo;0.6;1.0'
    win-sound: 'minecraft:entity.firework_rocket.launch;0.8;1.0'
    open-sound: 'minecraft:block.chest.open;0.7;1.0'
    close-sound: 'minecraft:block.chest.close;0.7;1.0'
    hologram:     # any shared hologram key from the table below
      enabled: false
      lines: ['&6&l%crate_name%', '&7%reward_name%']
      color-mode: AUTO
      background-enabled: false
    menu:         # any menu profile key can be used as a global default
      title: '&6Opening &e%crate_name%&6...'
      close-skip-ticks: 40
      completion-pause: 40
      simulate-real-chances: false
messages:
  no-crate-name: '&7Unknown crate'
  selection-hint: '&7Click rewards to select, then confirm.'
  selection-limit: '&cYou already selected the maximum amount.'
  selection-confirm: '&aSelection confirmed!'
```

Profile values override global defaults. Global defaults only apply to keys missing from a profile.

---

## Shared hologram keys (both providers)

Used at `hologram:` in world profiles, `hologram:` in menu profiles, and `settings.defaults.hologram:` in `config.yml`.

| Key | Type | Description |
|---|---|---|
| `enabled` | boolean | Spawn the text hologram |
| `lines` | list | Text lines, supports `&` codes and MiniMessage |
| `line-gap` | double | Vertical distance between lines |
| `y-offset` | double | Height above the animation location |
| `scale` | double | Text scale of this animation hologram (`0.7` in `csgo_plus`) |
| `icon-scale` | double | Scale of the optional hologram icon (`0.6` in `csgo_plus`) |
| `billboard` | string | `CENTER`, `FIXED`, `HORIZONTAL`, `VERTICAL` |
| `see-through` | boolean | Render through blocks |
| `shadow` | boolean | Text shadow |
| `color-mode` | string | `AUTO` (default), `LEGACY`, `MINIMESSAGE` or `PLAIN`. `AUTO` accepts `&` codes, `&#RRGGBB`, `<color:#RRGGBB>` and `<...>` tags at once, and strips `<lang:...>` keys |
| `glow` / `glow-color` | bool/hex | CMI-style text glow, e.g. `glow-color: '#FFFF85'` |
| `icon-glow` / `icon-glow-color` | bool/hex | Separate glow for the optional hologram icon |
| `background-enabled` | boolean | Apply `background-color` behind each text line. Default `false` because it can look broken in front of the face |
| `background-color` | `[a,r,g,b]` | Text background colour, 0–255; only used when `background-enabled: true` |
| `opacity` | int | Text opacity, `-1` = default/fully visible |
| `update-ticks` | int | How often placeholders are refreshed |
| `bob-enabled` / `bob-amplitude` / `bob-speed` | bool/double/double | Vertical bobbing |
| `spin-enabled` / `spin-speed` | bool/double | Rotation of the text lines |
| `icon-offset-y` | double | Height of the optional item icon |
| `icon` | item section | Optional item display above the text |
| `panel-enabled` | boolean | Semi-transparent panel behind the text |
| `panel-width` / `panel-height` | double | Panel size |
| `panel-opacity` | int | Panel alpha, 0–255 |

Placeholders: `%crate_name%`, `%player_name%`, `%reward_name%`, `%reward_id%`, `%tick%`.

`AUTO` and `MINIMESSAGE` pass `<lang:...>` tags to MiniMessage, so vanilla items are translated into the player's language. In `LEGACY`/`PLAIN` those tags are stripped (or replaced by their fallback). Both mode families support `&#RRGGBB`, `<color:#RRGGBB>` and `<#RRGGBB>` hex formats.

---

## World profile keys (`enhanced_world`)

```yaml
settings:
  name: 'World Animation'
  type: CSGO                 # CSGO | CIRCLE | VERTICAL_WHEEL | BROKEN_CRATE | SIMPLE_ROLL | HOLOGRAM | INSTANT | FIREWORK
  location:
    mode: SMART              # SMART | PLAYER_VIEW | PLAYER_FEET | BLOCK
    in_front_distance: 3     # hand opening
    y_offset: 0.0
    eye_height_offset: 0.0
    flatten_look: true
    use_block_center: true
    detection: AUTO          # AUTO | BLOCK | HAND
    block:                   # right-click on a crate block
      mode: BLOCK
      use_center: false
      x_offset: 0.0
      y_offset: 1.4
      z_offset: 0.0
    hide_hologram_during: true
  hologram: { ... }          # shared hologram keys
  sounds:
    spin: 'minecraft:block.note_block.bell;0.5;1.0'
    finish: 'minecraft:entity.generic.explode;0.7;1.0'
  particles:
    enabled: true
    spin:  { enabled: false, name: CLOUD, count: 3, offset_x: 0.2, offset_y: 0.2, offset_z: 0.2, speed: 0.01 }
    finish:{ enabled: true, delay_ticks: 10, name: HAPPY_VILLAGER, count: 24, offset_x: 0.5, offset_y: 0.5, offset_z: 0.5, speed: 0.03 }
  effects:
    fireworks: true
    firework_count: 1
    firework_delay: 0
  csgo: { ... }              # table above
  circle: { ... }            # table above
  vertical_wheel: { ... }    # table above
  broken_crate: { ... }      # table above
  simple_roll:
    roll_amount: 12
    roll_interval: 5
    finish_delay: 40
    y_offset: 0.35
    gravity: false
    custom_name_visible: true
    name_template: '%reward_name%'
  hologram_roll:
    line_count: 7
    cycle_ticks: 4
    spin_speed: 2.0
  instant:
    delay_ticks: 0
```

Sound format: `namespace:key;volume;pitch;category` (e.g. `minecraft:block.chest.open;0.7;1.0;MASTER`). Use `none` to disable.

---

## Menu profile keys (`legacy_menu`)

```yaml
settings:
  name: 'CS:GO Roulette'
  kind: MENU                 # MENU | SELECTION
  size: 27                   # GUI size, 9–54
  title: '&6Opening &e%crate_name%&6...'
  win_slots: [13]
  close_skip_ticks: 40
  completion_pause: 40
  open_sound: 'minecraft:block.chest.open;0.7;1.0'
  close_sound: 'minecraft:block.chest.close;0.7;1.0'
  win_sound: 'minecraft:entity.firework_rocket.launch;0.8;1.0'
  simulate_real_chances: false
  win_particle: { name: HAPPY_VILLAGER, count: 12, offset_x: 0.3, offset_y: 0.3, offset_z: 0.3, speed: 0.02 }
  hologram: { ... }          # shared hologram keys
  filler: { material: BLACK_STAINED_GLASS_PANE }

  content:
    arrow:
      slots: [4, 22]
      priority: 0
      type: STATIC
      item: { material: ARROW, name: '&e»' }

  spinners:
    reward:
      type: REWARD           # REWARD | ANIMATION
      mode: SEQUENTAL        # INDEPENDENT | SEQUENTAL | SYNCRHONIZED | RANDOM
      slots: [17, 16, 15, 14, 13, 12, 11, 10, 9]
      start_tick: 0
      stop_tick: -1
      delay: 0
      random_slots: 1
      use_predicted_reward: true
      silent: false
      rarities: ['*']
      steps: ['12:1', '12:2', '12:4', '5:6', '3:8', '2:10', '1:12']
      sound: 'minecraft:block.note_block.xylophone;0.7;1.0'
      items:
        pane_1: { material: RED_STAINED_GLASS_PANE, chance: 100 }

  content_changes:
    c0:
      tick: 40
      action: SET           # SET | CLEAR
      content: arrow
      slots: [4, 22]
      item: { material: ARROW, name: '&c!' }

  selection:
    amount: 1
    slots: [10, 11, 12, 13, 14, 15, 16]
    confirm_slot: 49
    hint: '&7Click rewards to select, then confirm.'
    selected_icon: { material: LIME_STAINED_GLASS_PANE }
```

Step format is `"number of spins:interval in ticks"`.

Item section supports: `material`, `amount`, `name`, `lore`, `enchantments`, `glow`, `custom-model-data`, `flags`.

---

## Persistent block holograms

Configured in `plugins/ExtendedAnimations/config.yml` under `block-hologram`. A hologram is created above every physical crate block registered by ExcellentCrates and shows the crate name plus a weighted-random reward and its chance **before** the crate is opened. As soon as an opening starts, that persistent hologram is hidden for the whole animation so it never overlaps the scrolling-reel hologram; it is restored automatically as soon as the animation ends. `hide_fallback_ticks` is only a safety net for crates using a built-in (non-addon) animation.

```yaml
block-hologram:
  enabled: true
  y_offset: 1.4              # 30% lower than the old 2.0
  use_center: true
  hide_during_open: true     # hide while the crate animation runs
  lines:                     # top to bottom; the item is drawn below the last line
    - '&6&l%crate_name%'
    - '&e%random_item% &8| &7%chance%'
    #- '&6&m                           &m&r'
  line_gap: 0.22             # 30% tighter line spacing
  base_height: 0.0
  text_scale: 0.77           # fallback; crate name is 10% larger than the old 0.70
  line_scales: [0.77, 0.308] # per line, top to bottom: name +10%, reward/chance +10% from 0.28
  collapsed_y_offset: -0.088 # 40% more drop than line_gap (0.22 -> 0.308)
  billboard: CENTER          # CENTER | VERTICAL | HORIZONTAL | FIXED_YAW_X | FIXED_YAW_Z
  alignment: CENTER          # LEFT | CENTER | RIGHT
  see_through: true          # render through walls
  shadow: true
  # Legacy glow/glow_color still work; split keys override them.
  glow: true
  glow_color: '#FFAA00'
  text_glow: true
  text_glow_color: '#FFAA00'
  item_glow: true
  item_glow_color: '#FFAA00'
  opacity: -1                # -1 = solid text
  background_color: [0, 0, 0, 0]
  text_view_distance: 20     # fallback used for lines without an explicit distance
  line_view_distances: [20, 5]  # crate name stays to 20 blocks, reward | chance only to 5
  color_mode: AUTO
  fade_enabled: true         # smooth appearance of the random reward line and icon
  fade_in_ticks: 10          # 0.5 s to appear after returning
  fade_out_ticks: 10         # 0.5 s to disappear after running away
  fade_view_distance: 8      # start fading here; detail is solid by 5 blocks
  item:
    enabled: true
    y_offset: -0.3           # negative = below the text lines
    scale: 0.33              # 40% smaller icon (0.55 was the previous value)
    transform: GUI
    view_distance: 5         # prize item only within 5 blocks
  change_seconds: 2          # new random reward every 2 seconds (alias: change_ticks)
  refresh_ticks: 20          # rescan placed crate blocks
  hide_fallback_ticks: 600   # safety restore if no animation-end hook fires (30 s)
  crates: {}                 # per-crate enabled / lines overrides
```

Placeholders: `%crate_name%` (and `%crate%`), `%random_item%` / `%item_name%` / `%reward_name%`, `%reward_id%`, `%chance%`. Because lines are plain strings, you can put anything in them — for example a `&6&m...&m&r` separator line exactly as in your example.

View distances are given in blocks and converted to the client's `view_range` multiplier (64 blocks = 1.0). Both `line_scales` and `line_view_distances` are indexed top-to-bottom, so the crate name, reward text and icon can each have their own size and range. With the values above the crate name is 10% larger, the reward/chance text is `0.308` (10% larger than the previous `0.28`), the icon is 40% smaller, and the reward line and item disappear at 5 blocks while the name remains to 20 blocks.

The separate **reel hologram above the block** is configured in each profile under `ExcellentCrates/objects/animations/enhanced_world/`: `location.block.y_offset: 1.4` drops it 30%, `hologram.scale: 0.7` / `icon-scale: 0.6` shrink its title, and `csgo.global_scale: 0.56` / `csgo.text_scale: 0.7` shrink the scrolling items and their text. In `vertical_wheel_plus.yml` the crate-name line is removed and `hologram.y-offset: 0.0` puts any future lines in the wheel centre; the wheel uses `vertical_wheel.radius: 1.12`, `vertical_wheel.billboard: FIXED`, `vertical_wheel.item_scale: 1.68`, `vertical_wheel.text_scale: 0.84`, `vertical_wheel.chance_scale: 0.84` and `vertical_wheel.winner_scale: 1.6`. Run `/ecrates reload` after editing profiles.

While nobody is within the reward/item range, only the crate-name line is moved down to `collapsed_y_offset`. With `line_gap: 0.22` and `collapsed_y_offset: -0.088`, it travels `0.308` blocks — 40% more than before. More negative values drop it further. As soon as a player comes back within 5 blocks, it jumps back to the top. The reward line and icon now fade between `fade_view_distance` (8 blocks) and the 5-block detail range instead of popping; `fade_in_ticks` / `fade_out_ticks` control the duration. A right-click side-face opening is matched to the nearest crate hologram and the whole hologram (including the glow outline) is hidden until the animation ends. `/eadiag` prints `collapsed=<n>/<total>`, `hidden=<n>/<total>` and `lastSuppress=...` so both behaviours can be checked as text.

After an opening the crate-name line is restored with its original scale as well: hiding it zeroes the text scale, so the restore path explicitly writes the configured `line_scales[0]` back. Without this the name line stayed invisible and only the random-reward line returned.

The hologram is no longer hidden by the old pre-start event. That event fires **before** ExcellentCrates validates keys, crate items and affordability, which is why a missing key produced the chat error but still hid the hologram. The addon now registers a `VALIDATION` pipeline stage after `VALIDATE_ITEM`/`VALIDATE_COST`, so suppression only happens for an opening that actually passed validation. `hide_fallback_ticks` remains only as a safety restore for built-in animations; addon animations restore the hologram in `onStop()`.

Reload config and rebuild the holograms with **`/eareload`** (OP). You can still use `/plugman unload/load` or a full restart; the hologram set also refreshes automatically every `refresh_ticks`.

They do **not** duplicate after a restart or crash: every display is spawned with `persistent=false`, tagged, and the manager removes its own displays in `stop()`. A one-time startup sweep also removes stale tagged/legacy displays left at the exact hologram positions by an older build or a failed shutdown. Startup retry tasks are cancelled on disable, so a PlugMan unload/load cannot spawn a second set.

The hologram is always anchored to the integer block cell (`X + 0.5`, `Z + 0.5`) — `x_offset` / `z_offset` are fine-tuning from that centre. ExcellentCrates reports fractional click coordinates, which is why raw offsets used to drift off-centre.

If no hologram appears, run **`/eadiag`** (OP). It reports whether the manager is active, whether ExcellentCrates block/reward APIs were found, how many crate positions are registered, and the exact `worldKey` / `resolvedWorld` for each position. The addon also retries initialization at 2, 6, 15 and 30 seconds after startup.

ExcellentCrates saves a **dimension key** (`minecraft:overworld`), not the Bukkit world name (`world`). World resolution now compares keys using Nightcore's own `BukkitKeys.getKey(World)`, with vanilla dimension aliases as a fallback — this was the reason holograms showed `resolvedWorld=NULL` on otherwise valid crate positions.

On a PlugMan late load the internal `ServiceRegistry` is unreachable, so the addon falls back to the public `ExcellentCratesAPI` registered in Bukkit's `ServicesManager`. This makes persistent holograms work after `/plugman load` as well as after a full restart.

---

## Troubleshooting

- `Plugin attempted to register ... while not enabled` — fixed in this build. Event listeners are now registered in `onEnable()`.
- If you load the addon with PlugMan **after** ExcellentCrates is already enabled, the addon tries a late registration directly into the running ExcellentCrates animation registry. A full restart is still the cleanest first install.
- If the log says `No animation profile found for key 'enhanced_world:csgo_plus'`, run `/ecrates reload` after the addon has loaded and check that `enhanced_world/csgo_plus.yml` exists.
- MythicMobs/TheBrewingProject `Volatile code has been disabled` is unrelated to this addon. It means MythicMobs tried to register a listener while disabled (usually after a PlugMan reload). Restart the server and do not PlugMan-reload MythicMobs.

## Build

```powershell
$env:JAVA_HOME="C:\Program Files\Eclipse Adoptium\jdk-25.0.4.1+1"
& "C:\Maven\bin\mvn.cmd" -DskipTests package
```

Output: `target/ExtendedAnimations-1.0.0.jar`.
