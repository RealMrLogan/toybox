# Catalog format

The store reads one `index.json`. Every path in it is relative to the index's own URL, so the whole site can be hosted anywhere static (GitHub Pages, any web server).

```json
{
  "format": 1,
  "apps": [{
    "packageName": "io.github.realmrlogan.flapjack",
    "name": "Flapjack",
    "versionCode": 1,
    "versionName": "1.0",
    "summary": "One line for tiles and cards.",
    "description": "Full text for the game page.",
    "icon": "apps/io.github.realmrlogan.flapjack/icon-1f0c9a72be54.png",
    "screenshots": ["apps/io.github.realmrlogan.flapjack/screenshots/1-83d2e07b4c19.png"],
    "apk": "apps/io.github.realmrlogan.flapjack/io.github.realmrlogan.flapjack-1.apk",
    "sha256": "<sha-256 of the apk, lowercase hex>",
    "size": 282107,
    "added": "2026-11-30",
    "signer": "<sha-256 of the signing certificate, lowercase hex>",
    "release": "owner/repo@v1.4"
  }]
}
```

- `icon` may be `null`; `screenshots` may be empty.
- A picture's name has a hash of its contents. Devices download each address once, so a changed picture must get a new one.
- `added` is the first publish date and survives updates.
- The store must check `sha256` before installing.
- `signer` and `release` are for the catalog tools. The app ignores them. `release` is the GitHub Release the entry came from.

The published catalog is built by `.github/workflows/catalog.yml` with `tools/build_catalog.py`, from `catalog/*.json` and each app's latest GitHub Release. An entry with a `"game"` takes that game's own releases, tagged `<game>-v<version>`; one without takes the repo's latest release. To add a game, see [adding-a-game.md](adding-a-game.md). `publish.py` below is the same check-and-copy step for building a catalog by hand.

## What a game ships

Each game keeps its store page in its own folder, using the fastlane layout:

```
games/<game>/fastlane/metadata/android/en-US/
  title.txt                 # falls back to the APK's label
  short_description.txt
  full_description.txt
  images/icon.png           # optional
  images/phoneScreenshots/*.png   # sorted by name
```

## Publishing

```sh
python3 -I tools/publish.py add <site> <release.apk> --metadata games/<game>/fastlane/metadata/android
python3 -I tools/publish.py remove <site> <packageName>
python3 -I tools/test_publish.py
python3 -I tools/test_build_catalog.py
python3 -I tools/test_games.py
```

`add` refuses, leaving the index untouched, when the APK:

- fails `apksigner verify`, or has more than one signer
- is signed with the Android debug key, or is debuggable
- asks for `com.android.vending.BILLING` (purchases) or `com.google.android.gms.permission.AD_ID` (ads)
- asks for `android.permission.INTERNET`, unless it is Toybox itself
- has a versionCode no higher than the published one (re-adding the identical APK is allowed)
- is signed by a different key than the published version, without proof that the old key handed over to it

Local testing: `cd build-site && python3 -m http.server 8000`; debug builds of the store read `http://10.0.2.2:8000/index.json` from the emulator.
