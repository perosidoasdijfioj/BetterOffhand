# Better Offhand
NOTE: this whole repo save for this single line was vibe-coded in an hour with Deepseek v4.1 Flash. The mod might have bugs.  

Client-side Fabric mod for Minecraft 26.3 that makes the offhand item usable without visibly swapping hands.

- **Offhand Right Click** (default `V`): while held, performs right-click use/place actions with the offhand item, keeping the main hand item untouched.
- **Offhand Left Click** (default `G`): while held, performs left-click attack/mine actions with the offhand item, including instamine, swapping it into the main hand for the action and restoring both hands immediately. The swap is never visible in the HUD, held item rendering, or hotbar.

Settings are configured in the Mod Menu config screen (Mods -> Better Offhand -> Config), not the vanilla keybind screen:

- **Offhand Right Click** and **Offhand Left Click** keybinds, laid out with the description on the left and a key-only button on the right.
- **Fast Use** (default off): removes the vanilla 4-tick right-click repeat delay for fastest placement. Click order is still preserved per action, so offhand/mainhand can alternate on consecutive or same-tick inputs.
- **RMB with empty main hand doesn't affect offhand** (default off): normal LMB/RMB with an empty main hand will not fall through to the offhand item. Offhand hotkeys still work with an empty main hand.

Configuration is stored in `config/betteroffhand.json`.

## Build

```bash
./gradlew build
```

The mod jar is written to `build/libs/`.

## Tests

Client game tests cover offhand building, offhand mining, quick taps, alternating normal/offhand use, same-tick rapid alternating placement, keybind visibility, Mod Menu integration, and the config screen:

```bash
xvfb-run -a ./gradlew runClientGameTest
```

Game tests run with audio muted (`ALSOFT_DRIVERS=null`, `SDL_AUDIODRIVER=dummy`). Omit `xvfb-run -a` if you have a display available.
