# Adding a game to Toybox

A game lives in its own GitHub repo and publishes GitHub Releases. Toybox's catalog lists the repo. Whenever the game releases, the catalog workflow downloads the release, checks it, and publishes it to the store. Devices pick it up the next time Toybox opens or syncs.

```
game repo: push to main ─► release workflow ─► GitHub Release (one .apk)
                                       └──► repository_dispatch "game-released" ─► Toybox catalog workflow ─► Pages ─► devices
```

## Quick start: copy Flapjack

[RealMrLogan/flapjack](https://github.com/RealMrLogan/flapjack) is a working example of everything below. For a new game called `mygame`:

1. **Build and workflows.** Copy from Flapjack: the signing and version parts of `app/build.gradle.kts`, `.github/workflows/ci.yml` and `.github/workflows/release.yml`. Replace `flapjack`/`FLAPJACK` with `mygame`/`MYGAME`, including the `github.repository ==` check in `release.yml`.
2. **Release key.** Make it once and keep it outside the repo:
   ```sh
   mkdir -p ~/.config/android-signing/mygame && cd ~/.config/android-signing/mygame
   keytool -genkeypair -keystore mygame-release.jks -alias mygame -keyalg RSA -keysize 4096 -validity 36500
   printf 'storeFile=%s\nstorePassword=...\nkeyAlias=mygame\nkeyPassword=...\n' "$PWD/mygame-release.jks" > keystore.properties
   ```
   Back up the folder somewhere safe. If the key is lost, no installed copy can ever update again.
3. **Repo secrets** (run in the game repo):
   ```sh
   base64 -w0 ~/.config/android-signing/mygame/mygame-release.jks | gh secret set MYGAME_KEYSTORE_B64
   gh secret set MYGAME_KEYSTORE_PASSWORD
   gh secret set MYGAME_KEY_ALIAS
   gh secret set MYGAME_KEY_PASSWORD
   ```
4. **Signer check.** Put the key's certificate digest in `SIGNER_SHA256` in `release.yml`:
   ```sh
   keytool -exportcert -keystore mygame-release.jks -alias mygame | sha256sum
   ```
5. **Store listing.** Add `fastlane/metadata/android/en-US/` (see [section 2](#2-the-store-listing)).
6. **Optional: instant publishing.** Add the `TOYBOX_DISPATCH_TOKEN` secret (see [section 3](#3-releases)). Without it, the game reaches the store at the next daily catalog run.
7. **Push to `main`.** Check that a GitHub Release with one `.apk` appears.
8. **List it.** Open a pull request on Toybox adding `catalog/mygame.json` (see [section 4](#4-list-it-in-the-catalog)).

## 1. What the game must be

| Requirement | Why |
|---|---|
| Its own package name (e.g. `io.github.<you>.<game>`), never changed | The package name is the game's identity on every device. |
| Signed with one release key, forever | Android refuses updates signed by a different key. The catalog refuses them too. |
| `versionCode` higher on every release | Android only installs a higher version. Equal or lower versions are refused. |
| `minSdk` 30 or lower; `targetSdk` 34 or newer | Toybox runs on Android 11+ (including Fire OS 8). Android 12+ only allows silent updates for apps that target a recent API level; on Android 11 every update asks first. |
| A launcher activity (`MAIN` + `LAUNCHER`) | Toybox opens the game with it. |
| Works fully offline | Toybox is a launcher when there's no internet, so any online feature must be optional. |
| No in-app purchases, no ads | The catalog refuses `com.android.vending.BILLING` and `com.google.android.gms.permission.AD_ID`. |
| Release build: not debuggable, not debug-signed | Both are refused. |
| Suitable for kids | The store is for kids: simple screens, nothing to buy, no chat with strangers. |

## 2. The store listing

Keep it in the game's repo, in fastlane layout. Toybox reads it from the release's tag:

```
fastlane/metadata/android/en-US/
  title.txt                     # ≤ 30 characters. Falls back to the APK's label.
  short_description.txt         # ≤ 80 characters, one line: shown on cards
  full_description.txt          # plain text, a few short sentences: shown on the game page
  images/icon.png               # 512×512 PNG, square, no transparency around the art
  images/phoneScreenshots/1.png # 1–8 PNGs, sorted by file name; portrait or landscape; each ≤ 8 MB
```

Without `icon.png`, Toybox shows the game's own launcher icon once it's installed, and a coloured tile with the game's first letter before that.

## 3. Releases

- Publish a normal GitHub Release (not a draft or pre-release) with **exactly one `.apk` asset**, the signed release build. Toybox always takes the repo's latest release.
- Build and sign in GitHub Actions, so any contributor's merged change ships. Store the keystore as repo secrets: a base64 keystore and its passwords. Never commit it.
- A simple versionCode scheme that only goes up: `1000 + github.run_number` of the release workflow. It must start above whatever is already published.
- After the release is created, tell Toybox so it publishes straight away:

```yaml
      - name: Tell Toybox
        env:
          GH_TOKEN: ${{ secrets.TOYBOX_DISPATCH_TOKEN }}
        if: env.GH_TOKEN != ''
        run: |
          gh api repos/RealMrLogan/toybox/dispatches -f event_type=game-released \
            -F "client_payload[repo]=$GITHUB_REPOSITORY" -F "client_payload[tag]=$TAG"
```

`TOYBOX_DISPATCH_TOKEN` is a fine-grained personal access token with **Contents: read and write** on `RealMrLogan/toybox`; that's the permission the dispatch API needs. Without it, the game still appears at Toybox's next catalog run, which happens at least once a day. A maintainer can also run the Catalog workflow by hand.

## 4. List it in the catalog

Open a pull request on Toybox adding `catalog/<game>.json`:

```json
{ "repo": "owner/game", "package": "io.github.owner.game" }
```

The catalog refuses a release whose APK has a different package name than the one listed, so a repo can't publish someone else's app.

**Private game repos:** the catalog workflow needs to read their releases. Toybox's `CATALOG_TOKEN` secret must be a fine-grained token with **Contents: read** on every private game repo. Public repos need nothing.

## 5. What happens when something is wrong

The catalog never ships a release it refuses: wrong signer, version not higher, wrong package, debug build, purchases or ads, or not exactly one APK. The game stays at the version already published, the rest of the catalog still deploys, and the Catalog run goes red with the reason in its annotations.

To remove a game, delete its `catalog/<game>.json`. It disappears from Get games. Devices that already have it keep it, and Toybox offers to put it away.
