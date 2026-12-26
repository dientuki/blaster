# Branches and releases

There is one long-lived branch, `master`. What a web project does with `dev` and `stage` branches is done
here with builds and tags.

| Channel | Comes from | Result |
| :-- | :-- | :-- |
| Development | `bin/build`, or a push to `master` | Debug APK, `com.dientuki.blaster.dev`, installed beside the release. CI keeps it 14 days as a workflow artifact |
| Beta | Tag `vX.Y.Z-beta.N` | Signed APK in a GitHub pre-release |
| Stable | Tag `vX.Y.Z` | Signed APK in a GitHub release |

Work goes in short branches (`feature/020-gapless-albums`, `fix/…`) merged into `master` by pull request; CI runs
the tests, the lint and the build on each one. `/implement-batch` merges its branches locally instead, once `bin/test`,
`bin/lint` and `bin/build` pass and the feature was checked on the phone; CI then runs on the push to `master`. A `release/X.Y` branch is created from a tag only when an old
version needs a fix that cannot wait for `master`.

CI signs its debug APK with a key of its own, different on every run: it does not install over the one from
`bin/install`. Uninstalling that one to make room loses its Favorites and playlists.

## The release key, once

Android updates an app only when the new APK has the same signature. Whoever loses this key can never update an
installed Blaster again, only uninstall it, which loses Favorites and the playlists.

1. Create it. It asks for a password and leaves the key in `~/.local/share/blaster/release.p12`:

   ```bash
   bin/release-key
   ```

2. Save that file and its password outside this computer, for example in a password manager.

3. Give both to GitHub. The second command asks for the password:

   ```bash
   base64 -w0 ~/.local/share/blaster/release.p12 | gh secret set BLASTER_KEYSTORE_BASE64
   ```

   ```bash
   gh secret set BLASTER_KEYSTORE_PASSWORD
   ```

4. Only to sign on this computer too: copy `.env.example` to `.env`, which git ignores, and fill it in, with the
   password in single quotes.

## Publishing a version

With the version's commit in `master` and pushed:

```bash
git tag v0.2.0-beta.1
```

```bash
git push origin v0.2.0-beta.1
```

`.github/workflows/release.yml` runs the checks, calls `bin/release` and publishes the APK with its SHA-256. The
version comes from the tag alone; nothing in the code changes. `versionCode` grows with it, and a beta comes
before its stable version. Each number goes up to 99, and betas from 1 to 98.
