<!-- OPENSPEC:START -->
# OpenSpec Instructions

These instructions are for AI assistants working in this project.

Always open `@/openspec/AGENTS.md` when the request:
- Mentions planning or proposals (words like proposal, spec, change, plan)
- Introduces new capabilities, breaking changes, architecture shifts, or big performance/security work
- Sounds ambiguous and you need the authoritative spec before coding

Use `@/openspec/AGENTS.md` to learn:
- How to create and apply change proposals
- Spec format and conventions
- Project structure and guidelines

Keep this managed block so 'openspec update' can refresh the instructions.

<!-- OPENSPEC:END -->

## Architecture & Deterministic Guardrails (Trust Inverted Pyramid)

Enforce invariants via compiler types and `TudouArchitectureGuardTest`, not long prose rules:

- **Composition Root**: `core/AppContainer.kt` owns all singletons & `SavedStateHandle` ViewModel factories. `MainActivity.kt` stays a thin shell delegating to `navigation/PearlNavGraph.kt`.
- **Reactive Family Profile**: `profile/ChildProfileStore.kt` (`StateFlow<ChildProfile>`) is the single source of truth for baby identity, developmental stage, kid-lock, eye-protection, and study calendar dates.
- **Multi-Subject Curriculum Runtime**: `curriculum/UnifiedCourseSessionResolver.kt` resolves both built-in `english_tpr` manifests and imported multi-subject/OpenMAIC packages (`ImportedDatabaseCourseProvider`) into `CourseScene`s executed by `runtime/CourseSessionViewModel.kt`.
- **Crafted Design System**: UI consumes `CraftedPalette` (Paper surfaces vs. WCAG AA `>= 4.5:1` Craft Inks) and `PearlBodyFont`/`PearlDisplayFont`. `FontFamily.Cursive` and `FontFamily.Serif` are mechanically banned.
- **Mandatory Verification**: Every change MUST pass `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.