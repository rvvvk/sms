# Smart Armor Switcher: development log

## Target
Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Loom 1.19.7, Java 25.

## Decisions
- Client-side only. No packet manipulation.
- `/sms eq` defaults to off. When on, manual armor is swapped only after confirmation.
- Proposed, assumed accepted with the go-ahead: one advance approval per slot, remembered until
  that item changes or you leave the world; starvation, drowning and /kill damage do not trigger;
  soul soil counts as Soul Sand; timeout range 1-300s; added `/sms toggle <trigger>`.
- Priority: explosion/lethal fall > damage/lava > water/powder snow/soul sand.
- While gliding, never touch the chest slot.

## Status
- [~] M0 skeleton: written, NOT yet built with Gradle
- [~] M1 config and commands: config tested; commands not yet compiled
- [ ] M2 armor core  - [ ] M3 damage  - [ ] M4 environment
- [ ] M5 explosions  - [ ] M6 falls   - [ ] M7 elytra  - [ ] M8 multiplayer, review

## Build and install
`./gradlew build` with JDK 25 (or push to GitHub; the workflow builds it).
Put `build/libs/smart-armor-switcher-0.1.0.jar` and Fabric API in the `mods` folder.

## In-game checks (none run yet)
1. Game starts with the mod loaded.
2. `/sms` shows status; `/sms 10` works; `/sms 0` is rejected.
3. `/sms eq on|off` and `/sms toggle lava` give feedback.
4. Settings persist after restart.
