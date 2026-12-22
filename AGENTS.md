# Development guidance

- Name functions for exactly what they do, with clear parameters and outputs.
- Make side effects visible in names and extract hidden logic into clearly named functions.
- Use descriptive variable names without shortcuts. Use is/should for booleans and plural names for collections.
- Exit early and avoid excessive nesting.
- Add occasional context where needed, and prefer clear logic and names.
- Prioritize human readability and maintenance over unnecessary optimization.
- Make code testable and add focused, easy-to-skim tests where they bring value.
- Keep methods focused, avoid duplicated logic, and preserve behavior during refactoring.
- Explain changes concisely.
- Keep changes manageable unless a large change is explicitly requested. Explain and ask before large refactors.
- Suggest useful follow-up work when it remains outstanding.
- If future guidance would be useful here, ask the user whether to add it.

## Documentation

- Update the README whenever additions or changes affect how players use the plugin, or when development and setup instructions change.
- Keep player guidance concise and place developer and maintainer instructions under **Development**.
- Check existing README instructions for accuracy after changes. Avoid unnecessary updates for internal changes that do not affect documented behaviour.

## RuneLite plugin build checks

- Provide a Gradle `run` task that launches RuneLite with the plugin loaded, and a `runClient` alias.
- Apply macOS JVM launch options conditionally and keep other platforms supported.
- Verify the Gradle build and tests using a compatible JDK. Document the launch command and JDK requirements.
- After making requested changes, rerun `./gradlew run` so the updated plugin is available in RuneLite.


## Commit messages

- Use a concise conventional commit subject such as `fix:`, `feat:`, `perf:` or `docs:`.
- Add a commit body with bullet points describing the main changes.
- Indent related changes beneath their parent bullet so the relationship is clear.
- Keep the summary accurate and specific to the changes in the commit.


## Keeping references consistent

- When changing existing behavior, names or terminology, search the codebase for related references and update them where appropriate.
- Check configuration labels, descriptions, tooltips, documentation and tests for consistency. Preserve persisted keys where changing them would break existing settings.
