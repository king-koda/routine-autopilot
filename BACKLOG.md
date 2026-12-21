# Backlog

## Reliability and testing

- [ ] Investigate short teleports that move three tiles or fewer. Confirm them without treating ordinary walking as teleportation.
- [ ] Check door and entrance transitions without a recorded destination so they cannot leave playback stuck.
- [ ] Check targeted spells: selecting the spell should not confirm the cast before its effect occurs.
- [ ] Check object despawns: unrelated scene changes should not confirm an interaction.
- [ ] Review zero-damage and missed attacks when confirming NPC actions, including kill steps.
- [ ] Run an in-game regression pass for backward jumps, nested conditions, teleport landings, waits and kill completion.

## Configuration

- [ ] Organise RuneLite settings into feature or activity groups.
- [ ] Add a Slayer option to hide repeated Attack labels while retaining target highlights and the current instruction.
- [ ] Review other overlays for useful visibility settings, preserving existing defaults.
- [ ] Test the settings and update the player guide.

## Repository maintenance

- [ ] Stop tracking generated `bin/` files and ignore the directory. Check the build still works without them.
- [ ] Add CI to run Gradle tests on pushes and pull requests.
