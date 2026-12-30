# Vendored skills

Article XIII: every framework, library or tool that enters the build is looked up for an official
agent skill published by its vendor. What applies is copied here unchanged, under the vendor's
license (`LICENSE-android-skills`, `LICENSE-docker-skills`). Do not edit a vendored skill; to
update one, copy the new version over it and change its commit below.

When a skill disagrees with `docs/constitution.md`, the constitution wins: Docker-first (no host
installs, no `curl | bash`), no Hilt or any DI framework, no emulator outside the container, no network, `minSdk 30`.

## Vendored

| Skill | Source | Commit |
| :-- | :-- | :-- |
| `glance-appwidget-updates-and-memory` | github.com/android/skills `system/` | `3b5552a` |
| `glance-canonical-layouts` | github.com/android/skills `system/` | `3b5552a` |
| `edge-to-edge` | github.com/android/skills `system/` | `3b5552a` |
| `android-permissions-security` | github.com/android/skills `security/` | `3b5552a` |
| `android-intent-security` | github.com/android/skills `security/` | `3b5552a` |
| `anr-audit-and-fix` | github.com/android/skills `performance/` | `3b5552a` |
| `jetpack-compose-performance` | github.com/android/skills `jetpack-compose/` | `3b5552a` |
| `testing-setup` | github.com/android/skills `testing/` | `3b5552a` |
| `docker-project-foundations` | github.com/docker/skills `skills/` | `8dda034` |
| `docker-build-strategies` | github.com/docker/skills `skills/` | `8dda034` |
| `docker-destructive-guardrails` | github.com/docker/skills `skills/` | `8dda034` |

## Searched

One row per piece of the stack. A piece added later gets its row in the change that adds it.

| Piece | Vendor's official skills | Decision |
| :-- | :-- | :-- |
| Android SDK, AGP | github.com/android/skills | Vendored above. Left out: `android-cli` (host install with `curl \| bash`, Article I), `agp-9-upgrade` (migration; Blaster starts fresh), and the camera, cars, device-AI, identity, Play, TV, Wear and XR skills (not used) |
| Jetpack Compose | github.com/android/skills | Vendored above. Left out: `adaptive`, `ink`, XML-views migration (not used) |
| Glance | github.com/android/skills | Vendored above |
| Media3 | github.com/android/skills | Only `media3-cast-integration`: left out (network, Article III) |
| Room, DataStore, Navigation | github.com/android/skills | None for Room or DataStore. `navigation-3` and `navigation-event` left out until a spec adds navigation |
| Kotlin, coroutines | github.com/Kotlin/kotlin-agent-skills | Left out: every skill migrates an existing project (Java to Kotlin, AGP 9, KMP, Swift export, backend JPA) |
| Gradle | None published | Gradle's Develocity MCP server is commercial and reads build data; not a skill |
| JDK 17 | None published | — |
| KSP (`com.google.devtools.ksp`) | None published. `google/ksp` has an `AGENTS.md`, for those who develop KSP itself | — |
| Coil | None published | — |
| Docker (build image) | github.com/docker/skills | Vendored above. Left out: Docker Agent and Sandboxes skills, `docker-docs` (its MCP server is remote) |
| `androidx.work:work-runtime-ktx` | github.com/android/skills: none of its own (spec `004`, searched on 2026-12-29) | Nothing to vendor. `glance-appwidget-updates-and-memory` asks for 2.12.0: not followed, Glance already brings 2.7.1 and raising it would change the piece under the widget |
| `androidx.activity` | github.com/android/skills | None of its own; covered by the vendored `edge-to-edge` |
| JUnit | None published (`junit-team`) | — |
| `org.robolectric:robolectric` | None published. `robolectric/robolectric` has an `AGENTS.md`, for those who develop Robolectric itself | — |
| `androidx.media3:media3-test-utils-robolectric` | github.com/android/skills: only `media3-cast-integration` | Left out: network (Article III) |
| `androidx.room:room-testing` | github.com/android/skills: none for Room | The vendored `testing-setup` names Robolectric; its Hilt, JaCoCo and emulator are not followed (Article X) |
| Android Emulator (in `Dockerfile.emulator`) | github.com/android/skills: none of its own; `android-cli` also drives emulators | Left out: it is a host install (Article I) |
| GitHub Actions (`actions/*`, `docker/*-action`) | None of its own. `github/awesome-copilot` is in GitHub's organization, but it is a community-contributed collection | Left out: not official |
| Eclipse Temurin (base image) | None published (`adoptium`) | — |
