# CLAUDE.md — BabakCast

## Project Overview

BabakCast is an Android podcast player application built with Kotlin and Jetpack Compose. It provides a clean, modern interface for podcast discovery, playback, and management.

- **Language / Runtime**: Kotlin 2.x
- **Framework**: Jetpack Compose, Android SDK
- **Architecture**: Clean Architecture + MVVM
- **Build**: Gradle (Kotlin DSL)
- **Package / Namespace**: `com.cocode.babakcast`

---

## Required Skills — ALWAYS Invoke These

| Situation | Skill |
|-----------|-------|
| Before any new feature or screen | `superpowers:brainstorming` |
| Planning multi-step changes | `superpowers:writing-plans` |
| Writing or fixing core logic | `superpowers:test-driven-development` |
| First sign of a bug or failure | `superpowers:systematic-debugging` |
| Before completing a feature branch | `superpowers:requesting-code-review` |
| Before claiming any task done | `superpowers:verification-before-completion` |
| Working on UI / frontend | `frontend-design:frontend-design` |
| After implementing — reviewing quality | `simplify` |

---

## Architecture

```
BabakCast/
├── app/
│   └── src/main/
│       ├── java/com/cocode/babakcast/
│       │   ├── data/       ← Data sources, repositories
│       │   ├── domain/     ← Business logic, use cases
│       │   └── ui/         ← Compose screens, ViewModels
│       └── res/            ← Resources
├── build.gradle.kts        ← App build config
└── gradle.properties       ← VERSION_NAME / VERSION_CODE, the only place the version is set
```

### Layer Rules
- `ui/` may only import from `domain/`
- `domain/` must never import from `ui/` or `data/`
- `data/` implements `domain/` interfaces

---

## Coding Conventions

- [ ] All models are **immutable** — use `copy()` for mutations
- [ ] Functions are **pure** where possible
- [ ] State is a single source of truth per feature
- [ ] No hardcoded strings — use string resources
- [ ] Strict Kotlin typing everywhere

---

## Engineering Principles

### File Size
- **200-line maximum per file**

### DRY · SOLID · KISS · YAGNI
- Extract shared logic into named utilities
- Single Responsibility per class/function
- Don't add features not yet needed

### TDD
- Write failing test first, then make it pass

### Commit hygiene
- Conventional Commits enforced by commit-msg hook

---

## Build Commands

```bash
./gradlew buildSmoke --no-daemon                 # Smoke check (CI + pre-commit)
./gradlew assembleDebug --no-daemon              # Build debug APK (both flavors)
./gradlew testGithubDebugUnitTest --no-daemon    # Unit tests, github flavor
./gradlew testFdroidDebugUnitTest --no-daemon    # Unit tests, fdroid flavor
./gradlew lintGithubDebug --no-daemon            # Lint, github flavor
./gradlew lintFdroidDebug --no-daemon            # Lint, fdroid flavor
gh workflow run release-apk.yml                  # after a PR bumps VERSION_NAME/VERSION_CODE in gradle.properties
LIVE_SOURCES=1 YT_DLP=<path> ./gradlew testGithubDebugUnitTest --tests '*LiveSourcesTest*' --rerun  # live: every source still answers; run it here, not in CI (YouTube blocks GitHub's servers)
```

Two product flavors share the `distribution` dimension: `github` (yt-dlp self-updates at
runtime, today's behaviour) and `fdroid` (no automatic update; the user
taps "Update yt-dlp" in Settings, see `data/repository/YtDlpUpdater.kt`. F-Droid's policy asks for
opt-in consent that says its checks are skipped, so the text beside the button says so, and the
recipe declares NonFreeNet). Only `github` asks GitHub once a day whether a newer BabakCast is out
(`AppUpdateRepository.kt`, `APP_UPDATE_CHECK`) and shows one line on Home; it never downloads it. The update has its own installer (`YtDlpInstaller.kt`, `YtDlpTransport.kt`): HTTPS
addresses on GitHub only, checked on every redirect; the file must match the release's SHA2-256SUMS; every request has
a deadline and a size cap;
an update and a yt-dlp run never wait for each other, the second is refused. An app update keeps a
newer installed yt-dlp (`YtDlpVersion.kt`). Releases carry arm64-v8a and armeabi-v7a only, to stay small; debug
builds add x86_64 for emulators. ffmpeg-kit has no 32-bit x86 build. Adding the dimension replaced the old bare
`testDebugUnitTest`/`lintDebug` tasks with per-flavor ones; `assembleDebug` and
`assembleRelease` still exist as aggregates over both flavors.

---

## Key Files

| File | Purpose |
|------|---------|
| `CLAUDE.md` | This file |
| `gradle.properties` | Also where `VERSION_NAME`/`VERSION_CODE` live — bump both in the PR before a release |
| `.github/workflows/` | CI, release APK, Pages |
| `.githooks/` | Pre-commit and commit-msg hooks |
| `scripts/install-hooks.sh` | One-time hook installer |
| `scripts/setup-repo.sh` | Branch protection setup (run once) |

---

## Starting a New Session

1. Read this file
2. Run `./gradlew buildSmoke --no-daemon` to confirm everything passes
3. Invoke `superpowers:brainstorming` before touching any feature
4. Follow the Required Skills table — every skill is mandatory
