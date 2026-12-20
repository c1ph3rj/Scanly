# Releasing

Checklist for shipping a public Scanly release.

## Version bump

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add entry to [../../CHANGELOG.md](../../CHANGELOG.md) (Keep a Changelog format).
3. Update [../../VERSION.md](../../VERSION.md) with metadata and upgrade notes.
4. Update [../releases.md](../releases.md) current release table.
5. Update [../../README.md](../../README.md) if user-facing behavior or screenshots changed.
6. Update [../reference/implementation-snapshot.md](../reference/implementation-snapshot.md) if technical snapshot changed.
7. Write `docs/release-notes/v{versionName}.md`. When the previous version was internal only, include what it added: most people update from the last public release.
8. Record a new baseline profile if start-up, navigation or a main screen changed; see [../../baselineprofile/README.md](../../baselineprofile/README.md).
9. Update the website's product config, `docs/site/config.json`; see [../site/README.md](../site/README.md). The site reads it from `master`, so it goes live when the release branch is merged.

## Pre-release verification

```powershell
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest
./gradlew.bat lintDebug
.maestro/run.ps1 -Build   # UI flows on a device or emulator, 60 to 90 minutes
```

Run `./gradlew.bat assembleGithubRelease assemblePlayStoreRelease` to verify both minified production paths. Without configured release credentials, Gradle outputs unsigned artifacts; Android Studio's signed-build wizard supplies the selected key.

### Device testing

- Verify on at least one physical device
- Test Room migration if schema changed (install over previous version)
- Verify capture, edit, export, and clear-all-data flows
- Check theme modes and orientation handling

## Build both signed releases

Android Studio's **Build → Generate Signed Bundle / APK** screen exposes two production variants:

| Variant | Generate | Publish to |
| --- | --- | --- |
| `githubRelease` | APK | GitHub Releases |
| `playStoreRelease` | Android App Bundle (AAB) | Google Play Console |

Use the same version name, version code, application ID, and release signing key for both variants. CLI APK builds are available with:

```powershell
./gradlew.bat assembleGithubRelease assemblePlayStoreRelease
```

## GitHub release

1. Tag: `v{versionName}` (e.g. `v1.0.9`)
2. Publish the concise Markdown release notes from `docs/release-notes/v{versionName}.md`; keep the detailed history in the CHANGELOG
3. Attach signed APK if distributing via GitHub releases

The `githubRelease` app reads `https://api.github.com/repos/c1ph3rj/Scanly/releases/latest`, compares the release tag with its installed version, and opens the release page when the user updates.

The GitHub release body is also rendered inside the app's update dialog. Keep it concise, use simple headings and flat bullet lists, and omit a duplicate top-level release-title heading.

## Google Play release

1. Generate the `playStoreRelease` AAB.
2. Upload it to the intended Play Console track.
3. Verify the in-app update flow using an install delivered by Google Play.

The `playStoreRelease` app uses the Play In-App Update API. It may use the matching GitHub release for richer notes, but Google Play remains authoritative for availability and installation.

Language splitting is disabled for the app bundle so every supported translation is installed up front. On a fresh Play install, verify that choosing a language different from the phone language updates Welcome and the introduction while offline.

## Versioning policy

| Field | Rule |
| --- | --- |
| `versionName` | Semantic-style `MAJOR.MINOR.PATCH` for users |
| `versionCode` | Monotonically increasing integer required by Google Play |

Bump both together on every public release.

## Documentation sync

After release, confirm these reflect the new version:

- [../../VERSION.md](../../VERSION.md)
- [../releases.md](../releases.md)
- [../reference/implementation-snapshot.md](../reference/implementation-snapshot.md)
- [../../AGENTS.md](../../AGENTS.md) (version snapshot line)
- [../README.md](../README.md) (version table)

## Related docs

- [../releases.md](../releases.md) — version history summary
- [../../CHANGELOG.md](../../CHANGELOG.md) — full release notes
- [setup.md](setup.md) — release signing configuration
