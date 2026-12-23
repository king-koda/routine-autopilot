# Routine Autopilot

Routine Autopilot is a RuneLite plugin that lets you record your own routines and follow them with visual, step-by-step guidance. You perform every game action yourself.

## Why use it?

Old School RuneScape involves continually learning and remembering what to do next. Even familiar activities such as herb runs require you to recall routes, supplies and the order of interactions.

Routine Autopilot gives you a visual map of the routine you have recorded. The route, highlighted target and current instruction help you pick up the next action as you play. Keeping those details in view can reduce the mental effort of remembering repetitive steps, leaving more attention for other decisions and activities.

- **Support memory and accessibility.** Visual reminders can help players who experience memory difficulties, including people living with the effects of a brain injury. Players can use the step list to regain their place whenever they need it.
- **Stay on track.** If you get distracted or leave the game for a while, the step list helps you find where to pick up when you return. You can jump to the relevant step if needed.
- **Optimise your own routines.** Record your preferred order, refine steps, set exact walking clicks where needed and choose which steps require manual confirmation. Experiment with routes and inventory setups to suit your account.
- **Help other players.** Share bespoke routines or whole categories as importable codes. Other players can adapt them to their own accounts and preferences.

RuneScape is rich in knowledge, but much of it is scattered across guides, videos, community discussions and the experience of individual players. Routine Autopilot helps bridge those gaps by letting players share their strategies as interactive, in-game routines. Others can learn by following each step at their own pace, making unfamiliar activities easier to explore and opening up more of the game to players who benefit from visual guidance or additional memory support.

Quest Helper provides guided instructions for curated quests and does not offer in-game routine recording. Routine Autopilot brings a similar visual approach to player-created sequences, such as herb runs and bank trips, with an in-game recording and editing flow.

If you have wanted Quest Helper-style guidance for a routine of your own, you can now create it directly in game. You can design, test and personalise your own flow without waiting for a developer or content creator to publish a separate plugin. Whether you prefer a particular route, supply list or order of actions, your routine can reflect how you like to play.

Feature requests are welcome. Routine Autopilot will continue to grow as players discover new ways to use it and share what would make their routines easier to create and follow.

## Example Usage / Features

### Recording
<img width="480" height="260" alt="Dec-23-2026 05-17-23" src="https://github.com/user-attachments/assets/c42b1464-200e-43de-9ac5-d1bba8273ac5" />

### Playback
<img width="480" height="260" alt="Dec-23-2026 05-25-01" src="https://github.com/user-attachments/assets/75f70085-95e6-4d50-bc40-3604b7aa9944" />

### Customize (Edit, Extract, Loop, Add Steps, Add Conditions, Delete)
<img width="1215" height="640" alt="image" src="https://github.com/user-attachments/assets/065e71d8-f550-4c35-b9d4-222ecee4d4fd" />

### Share (Export/Import with Friends, or View Marketplace)
<img width="1215" height="653" alt="image" src="https://github.com/user-attachments/assets/d6aefdd1-a300-4f6e-a16f-e770d18a7fe3" />
<img width="260" height="632" alt="image" src="https://github.com/user-attachments/assets/b5a6ef37-295b-4a0e-b71d-73210faad0fa" />

## Using Routine Autopilot in game

### Open the plugin

1. Enable **Routine Autopilot** in RuneLite's plugin list.
2. Open the **Routine Autopilot** sidebar tab.
3. Use the four section buttons below the title to switch between **Routines**, **Subroutines**, **Imports** and **Marketplace**. The **Import** and **Export** controls above them work with both routines and subroutines. Hover over icons to see their actions.

### Record and follow a routine

1. Prepare for your activity and click the red **Record New** button under Routines. Use **Record New** under Subroutines to record a reusable sequence.
2. Complete the activity yourself and watch confirmed steps appear in the sidebar. Recorded targets and actions remain highlighted while they are nearby or visible. Select **Pause recording** to edit, reorder, delete or add steps. Resume to continue capturing, or use **Record steps** on a selected step to insert there. Select **Save recording** and name the routine when finished.
3. Expand **Saved Routines**, find your routine and click its play icon.
4. Follow the highlighted instruction in the sidebar and the visual cues in game. The guide advances when it can verify the action.
5. Use the playback controls to move between steps or stop the routine.

You can discard a recording before saving it. Review saved steps before relying on a routine, especially if an interaction was not captured as expected.

For dialogue, click a response or use its number key. Space can continue supported dialogue prompts. During playback, the matching response is highlighted and the guide waits for the conversation to change.

### Edit and organise

During recording, scene clicks show numbered action labels and connecting lines across the loaded scene on the same floor. Interface actions do not interrupt the line. Teleports, world hops and scene transitions break it. The **Show route lines** and **Show recorded scene history** overlay settings control these cues.

Click play on a routine card to follow and edit it in the same view. Select a step to reveal its actions. You can rename it, change its confirmation settings, delete it or add new steps after it. Walking steps can optionally require an exact tile click.

After recording an **Attack** NPC step, select it and click the sword icon for **Convert attack to kill step**. Choose the kill count or use the remaining Slayer task count. The target and any step condition are retained. Edit a kill step with the pencil icon, or use **Select NPC** to choose its target in the game.

Ground-item **Take** steps outline matching item models and label their tiles. Gathering steps highlight the exact matching item ID throughout the loaded scene. For pickups following combat, the guide prioritizes matching drops within three tiles of a recent NPC death, with a 20-tile fallback around your character. It does not route to a recorded drop tile. Playback advances when the item increases in your inventory, even when its tile or menu position changes between loop passes.

Use the star to favourite routines. **Recent** includes newly saved entries and recently played routines. **Most Used** counts playback starts. Under **Saved Routines** or **Saved Subroutines**, you can create categories, choose icons and drag entries to organise them. New categories belong to the section where you create them. Existing categories remain available in both sections. Category names and icons are individually optional. Choose at least one.

### Conditions, waits and reusable subroutines

Select a step and use **Add IF block after** or **Add step(s) after → IF block** to insert an IF and End IF pair. Select the IF to build its conditions. Use the condition and group icons to add checks, then save. Item searches update as you type. Hover over the IF to inspect its conditions. Add or drag steps between the markers to place them inside the block. Blocks can be nested and their steps are indented. A false condition skips the entire block. Existing step conditions and older count-based IF steps remain supported.

Use **Add step(s) after → Wait for** to insert a separate wait step. Choose **Duration** for a fixed number of seconds or **Condition** to wait until a condition matches. Duration changes save immediately. A valid condition saves when you select **Save**, move to another step, or press Next. Cancel an unfinished condition or switch to Duration to leave it. Select a wait and use the pencil to reopen its settings.

### Timers

Open **Timers** in a routine or subroutine to create a named countdown with a duration in seconds. Hover over the button or click it to see existing timers, their remaining time during playback, and their edit options. A timer cannot be deleted while steps or conditions reference it.

Use **Add step(s) after → Timer action** to start, stop or reset a timer. Start resumes a stopped timer; stop preserves its remaining time; reset returns it to its full duration and stops it. Reset a finished timer before starting it again. Add **Timer finished** to an IF or conditional wait to check whether it has reached zero; use **Not** to check that it has not finished.

Timers run in real time during a playback session, including across loops and linked subroutines. Stopping the routine or starting a new playback session clears their runtime state. Each routine owns its timer definitions; copying steps also copies their referenced timers.

Recording a world change adds a **World hop** step with the destination world. You can also add one from **Add step(s) after → World hop** and edit its target with the pencil. Set the target to zero for any different world. Playback advances once the client is logged into a different world matching the target. The player performs the hop. Use **Current world** in an IF or conditional wait to check a specific world without requiring a hop.

Groups combine checks with **All** or **Any**. Use **Not** on an individual check to negate it. Available checks include inventory, equipment and bank quantities, location, nearby NPCs and objects, and open interfaces. Select a tile, NPC or object in game, or search the named interface list. Location and nearby checks support a radius in tiles. Existing skill and Slayer checks remain supported. Bank checks require an open bank. When a value is unavailable, guidance waits for it instead of guessing. Use Next to move on manually when necessary.

On an IF step, each location check shows its selected tile and the edge of its radius in a distinct colour. The tile label includes the check number and radius.
For a player location check, choose the tile and radius. Use **Not** to check that the player is outside the area.

**Game message** checks look for text contained in a recent game message, ignoring case and formatting. **Sound played** checks match a sound ID from recent game sound events. Use **Capture next sound** to identify an ID, or enter it directly. Background sounds can also be captured. Set the time window to 1–300 seconds. Events are kept locally in memory while logged in, and checks can match the same event more than once until it expires. Player chat is excluded.

Record a routine first, then select a step and use **Add condition after**. Build and save the condition, then use the record icon on the empty IF block. Hover over it for **Record steps inside If**. Once the block contains steps, use **Add step(s) after** on a step inside it. You can also drag a step above the End IF row.

Jumping to or editing an IF holds it in place until you press Next. The condition is evaluated when you continue. Nearby-route shortcuts can bypass consecutive optional walking steps, but never intervening actions or control blocks.
Jumping to an End IF immediately continues to the next step, including past consecutive End IF markers.

Teleport confirmation accepts a detected landing within 20 tiles of the recorded landing tile on the same plane. Older recordings without a landing tile confirm a detected teleport movement independently of the next walking route. Repeated casts do not reset the pending confirmation.

Click a step to select it. Double click it during playback to jump there, or use **Jump to step**. Selecting or editing a step leaves playback on its current step.
If teleport playback gets stuck, enable **Diagnostics → Teleport diagnostics** in the plugin settings and check the RuneLite log for the teleport click and landing checks. Disable it after troubleshooting.

Under **Overlays**, you can hide route lines, earlier recorded scene clicks, or location-condition areas independently. Click tiles, current interaction guidance and condition text remain visible. All three options are on by default.

For lag troubleshooting, enable **Diagnostics → Performance diagnostics** in the plugin settings. Reproduce the issue and look for `RoutineAutopilotPlugin` messages in the RuneLite log. Slow sidebar refreshes, saved routine loading, playback header and step-list construction, step-list layout, scene overlays, route calculations and game ticks are reported at most once every five seconds per operation. Turn it off after testing.


Drag steps in the playback view to reorder them. Browse favourite, recent, most used and saved subroutines under **Subroutines**. Use **Copy to subroutines** in playback to immediately create an uncategorised copy with the same name. The original remains in Saved Routines and can be edited independently. To copy only part of any routine or subroutine, open it in playback and select the **Extract steps as a subroutine** scissors button. You can also choose **Extract Subroutine from Routine** from the landing page and select a source. Click the first and last steps to copy and review the **START** and **END** badges and highlighted range. Click again to begin a new selection, or save after selecting one step. Optionally choose a category, select **Extract**, then enter the subroutine name. The original stays unchanged. Choose **Add Step(s) After → Insert Subroutine** to open the inline picker. Search names or filter by category, select a subroutine, and choose **Link Subroutine** to use its current saved steps whenever the link is entered. Choose **Copy Steps** for an independent copy, including any nested subroutines.

### Looping

Use the loop icon on a saved routine or during playback to repeat the entire routine. This preference is saved locally. Turn it off or stop playback to end repetition.

To repeat part of a routine, select its first step and choose **Loop from this step**. Click the last step, set the total number of passes and select **Add loop**. Zero repeats indefinitely. During playback, the header shows the current pass and total, such as **Loop 3/24**. An infinity symbol means the loop repeats indefinitely. A small loop icon marks the starting step. Select it to reveal the outline and return arrow. Use **Manage loop** on the starting step to change the count or remove the loop. Loops can be nested. The editor prevents crossing ranges and keeps loop boundaries aligned when you insert, delete or move steps.

While recording, selecting a different active setup in Inventory Setups adds a **Load setup** step automatically. Editing the same active setup does not add another step.

Use **Load inventory setup** to choose a setup directly in the step list. Search by name or filter by Inventory Setups section, then select **Use setup** or press Enter. You can also edit an existing setup step in place. Setups without a section appear as uncategorised. If section data is unavailable, all setups remain searchable.

Playback advances once all required setup items are in your inventory or equipment. Extra items do not block the next step.

### Activity suggestions

In playback, use the **Auto-trigger** section to choose **Never**,
**On first recorded action** or **On condition**. On first recorded action is the default for new routines.
Selecting On condition opens the starting IF editor. Save valid checks to place the IF around the routine,
or cancel to keep the previous setting and steps. An existing starting IF is reused.
Under **Auto-trigger** in the plugin settings, the **Default auto-trigger** setting controls new routines. Choosing Condition there opens
the editor when you first play a new routine.
Suggestions offer a choice to start or dismiss the routine. They pause during recording and playback.
When the first recorded action triggered the suggestion, playback retains its confirmation state and
continues after the game confirms the action.
Repeated first-action prompts for the same routine are paused for 30 seconds.

For example, a herb run can check for seeds, a herb sack and secateurs.
Use **All** or **Any** to group checks and **Not** to negate an individual check.
Inventory, equipped and bank item checks support searchable item lists.
Choose **Don’t suggest this routine** in a prompt to silence a routine. Change its Auto-trigger setting to re-enable it.
Jumping to an IF shows its conditions beneath your character, including location coordinates and radius.
Visible location tiles are outlined in the scene.

Shared routines retain their conditions with suggestions disabled on import, so you can review
and enable them yourself. The **Enable auto-trigger suggestions** setting controls these prompts globally.

### Import and share

Use the import icon to paste a shared code. The export controls let you share individual routines, selected routines or a category. The **Routine Marketplace Browser** can also import community submissions. See the sharing section below for setup and privacy details.

## Sharing routines

### Export a collection

1. Open **Routines** or **Subroutines** and click the export icon above the section buttons.
2. Select the routines or subroutines you want to share, then export and copy the code. You can also use a routine's export action or right-click a category and choose **Export category**.
3. Keep the complete code together when sending it. Linked subroutines are included automatically and their links are remapped on import. Names can be duplicated.

### Import a collection

1. Click the import icon above the section buttons and paste the complete shared code.
2. Choose a name for the import. It appears under **Imports**.
3. Expand the import's **Routines** and **Subroutines** folders to browse their read-only steps. Play or delete individual entries, or choose **Add to Library** to move the collection into your saved sections.

New exports use compact, compressed **RA3** codes. Existing **RA1** and **RA2** codes can still be imported.

To delete several saved routines or subroutines, use the delete icon beside **Export multiple routines**. Click cards to mark them with a red dotted outline, then select **Delete**. **Select all** includes every entry in that section, including collapsed categories. Linked subroutines cannot be deleted while an unselected routine still references them.

Use the search field beneath **Routines**, **Subroutines** or **Imports** to search the **Saved** section. Search matches names and categories. Import searches also match the names of routines inside a collection. Large result lists load in batches with **Show more**.

### Routine Marketplace Browser

The marketplace brings player-created guides together in one place. Discover how other players approach an activity, borrow a route that suits your account, and personalise it after importing. Sharing your own routines helps the community learn from practical experience and refine approaches over time. The library uses GitHub Issues to host submissions and votes, so it needs no separate marketplace server.

Open **Marketplace** below the plugin title. On first use, accept the GitHub connection prompt. The browser downloads submissions from [king-koda/routine-autopilot](https://github.com/king-koda/routine-autopilot). Browse by upvotes or newest and search the downloaded titles and descriptions. Expand a collection to browse its routines, subroutines and steps in the same layout as Imports. Use **Save to Imports** to name and save the collection locally.

Use **View on GitHub** to read the discussion or vote. GitHub receives your connection IP address when the browser connects. Searches run locally. Routine Autopilot does not collect or publish IP addresses or require GitHub credentials.

### Share a collection on the Marketplace

1. Export your selection using the steps above. Review the routine and its recorded information before sharing publicly.
2. Open [Share a routine](https://github.com/king-koda/routine-autopilot/issues/new?template=routine-share.md) on GitHub. Sign in if prompted.
3. Give the issue a descriptive title. Fill in **Purpose**, **Activity**, **Requirements** and **Notes** so other players know what to expect.
4. Paste the entire export code on its own line between the fences under **Sharing code**. Keep the closing fence on a separate line.
5. Submit the issue and check that it has the `routine-share` label. Open **Marketplace** in the plugin and click refresh to find it.

Players can react with 👍 on the GitHub issue to raise its position in the upvote sort. Issue discussions can also be used to explain variations or suggest improvements.

The Marketplace search checks downloaded issue titles and descriptions, including partial words, activities and requirements. Results update shortly after you stop typing. Hover over the action icons for their names, and switch between upvotes and newest submissions with the sort button.

## Guidance and limitations

The guide displays routes and interaction highlights where supported. Banking at a booth advances after the matching action opens the bank. Some actions cannot be reliably confirmed from observable game changes. Review the steps and use Next or manual confirmation when necessary.

The plugin displays guidance and observes your actions. It does not click, move the mouse or press keys for you. Jagex and RuneLite apply rules to third-party features, including some PvM guidance. Check the [Jagex rules](https://legal.jagex.com/docs/rules/macro-and-client-features-not-permitted) and [RuneLite's rejected or rolled-back features](https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features) before distributing or using advanced guides.

## Development

### Source layout

The root package contains the RuneLite plugin and configuration. Feature packages contain the model, recording, playback, conditions, interactions, routing, overlays, sidebar UI, sharing, Slayer support and external integrations. Tests follow the corresponding feature packages.

### Build and launch

Use `./gradlew run` or `./gradlew runClient` to launch the development client. Add `-PdebugClient` for debug logging. Gradle stays on the run task until you close RuneLite.
Launching again replaces the previous development client from the same checkout. Other RuneLite installations are left alone.

Run `./gradlew test` to execute the tests or `./gradlew clean build` for a clean build and test run. The project targets Java 11 and uses RuneLite 1.13.10.
GitHub Actions runs `./gradlew build` on pushes and pull requests using Java 21 for Gradle and Java 11 for the project toolchain.

Run `./gradlew jacocoTestReport` to generate the test coverage report. Open
`build/reports/jacoco/test/html/index.html` to inspect missed lines and branches.
Client integration and visual behaviour still need testing in RuneLite.

### Run from Cursor

Install the recommended Java and Gradle extensions, then open **Run and Debug** and select **Run Routine Autopilot**. The workspace settings point to the local Java 11 installation on this Mac. If your JDK is installed elsewhere, update the paths in `.vscode/settings.json`. The Gradle run task also requests a Java 11 toolchain.

### macOS and Java

Use Java 21 to run Gradle and install Java 11 for the project toolchain and RuneLite client. Gradle 8.10.2 does not support running on Java 25.

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./gradlew test
./gradlew run
```

If Java 21 is unavailable, Java 11 still works with a Gradle deprecation warning.

### Community repository setup

The marketplace uses the plugin's GitHub repository. Create the `routine-share` label under **Issues → Labels → New label**. Alternatively, with GitHub CLI authenticated to an account with permission to manage labels, run

```bash
gh label create routine-share --repo king-koda/routine-autopilot --color 2E8B57 --description "Community routine submissions"
```

The included **Share a routine** issue template applies this label and provides fields for activity, requirements, notes and the exported code.

Publish submissions with that label. Players can vote with 👍 and browse the library in the plugin. To view the same ranking on GitHub, use this Issues search

```text
is:issue label:routine-share sort:reactions-+1-desc
```

See [GitHub's sorting documentation](https://docs.github.com/en/search-github/getting-started-with-searching-on-github/sorting-search-results) for details. The browser caches results for five minutes and is subject to [GitHub's API rate limits](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api).

### Routine suggestions

Set **Auto-trigger** to **On first recorded action** to offer matching routines when you perform their starting action. Multiple matching routines appear in the picker. Choose **On condition** to use a game-state condition instead, or **Never** to disable suggestions for that routine. Suggestions require the matching routines setting to be enabled.

## License

Routine Autopilot is available under the [BSD 2-Clause License](LICENSE).
