# Releasing

A release is one signed APK, one tag, one page update. Nothing else is
generated and nothing is published automatically.

## 1. Before building

- `AndroidManifest.xml`: raise `android:versionName` and `android:versionCode`
  (code is the version without dots: `0.75.2` → `7502`).
- `plan.md`: write what the version changed, in the same voice as the rest.
- `modules/ru.txt` and `modules/template.txt`: regenerate if the dictionary
  grew. Every key in the module must match `Words.IDS`, in order.
- Check the source is sterile: no personal names, no third-party product
  names, no URLs in comments, no non-Latin text outside `modules/`.

## 2. Build

```sh
KEYSTORE=../keys/your.keystore KSPASS=<password> SDK=$HOME/sdk/android-33.jar \
  sh build.sh nixie-<version>
```

Check the result before it goes anywhere:

```sh
aapt dump badging out/nixie-<version>.apk | head -3
aapt dump xmltree out/nixie-<version>.apk AndroidManifest.xml | sed -n '/queries/,/application/p'
```

In `<queries>`, each `<intent>` must hold at most one action, one scheme and
one mime type: more than one in the same intent and some devices refuse to
install the package.

## 3. Install and try

Install over the previous version — the package name never changes, so
tabs, bookmarks and settings stay. Walk the paths the version touched, and
one that it did not.

## 4. Tag and publish

```sh
git add -A
git commit -m "<version>: <one line>"
git tag v<version>
git push origin main --tags
```

On GitHub: **Releases → Draft a new release → choose the tag**.

- Title: `Nixie <version>`.
- Body: the plan entry for this version, in English, as plain sentences.
- Attach `out/nixie-<version>.apk`.
- Attach the sources as a zip if the tag is not enough.

## 5. The page

`docs/` is the published page (GitHub Pages serves it from the `docs` folder of `main`). It reads `docs/page.txt` and nothing else:

- a new version → change `VERSION:` and `APK:` in the first block;
- a new language module → add a `LANG` block (see the comments in
  `page.txt`) with the module's name, its file and a line about it;
- a new capability → add or edit a `PART` block.

Commit `docs/page.txt` and the page is updated; no build step, no
generator. Keep the modules themselves in `modules/` and link to their raw
addresses, so the browser can open them directly and offer to take them.

## 6. After

- Keep the signing key. An APK signed with another key cannot replace this
  one on a phone: the reader would have to remove the application and lose
  everything in it.
- `keys/` is never committed.
