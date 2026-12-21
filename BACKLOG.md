# Backlog

## Reliability and testing

- [ ] Investigate short teleports that move three tiles or fewer. Confirm them without treating ordinary walking as teleportation.
- [ ] Check door and entrance transitions without a recorded destination so they cannot leave playback stuck.
- [x] Prevent spell selection alone from confirming a cast.
- [x] Ignore object despawns during scene loading. Further in-game checks remain useful.
- [ ] Review zero-damage and missed attacks when confirming NPC actions, including kill steps.
- [ ] Run an in-game regression pass for backward jumps, nested conditions, teleport landings, waits and kill completion.

## Configuration

- [ ] Organise RuneLite settings into feature or activity groups.
- [ ] Add a Slayer option to hide repeated Attack labels while retaining target highlights and the current instruction.
- [ ] Review other overlays for useful visibility settings, preserving existing defaults.
- [ ] Test the settings and update the player guide.

## Repository maintenance

- [x] Stop tracking generated `bin/` files and ignore the directory. Verify the Gradle build without them.
- [x] Add CI to run the Gradle build and tests on pushes and pull requests.
