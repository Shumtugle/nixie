# Nixie

A small Android browser, built with the platform and nothing else.

Nixie renders pages with the Android System WebView and adds its own window
around it: one bar, one button, screens of its own for everything a browser
keeps — tabs, bookmarks, downloads, feeds, the weather, what each site
stores. There is no account, no sync service and no telemetry. Nothing
leaves the phone except the requests the pages themselves make, and the
weather asked for the place you chose.

| Item | Value |
|---|---|
| Android | 8.0 and later (`minSdk 26`) |
| Package | `io.github.shumtugle.nixie` |
| Engine | Android System WebView |
| Licence | MIT |
| Dependencies | Android platform APIs only — no AndroidX, no Material Components, no Maven libraries |
| Build | `aapt`, `javac`, `d8`, `apksigner`; one shell script |

## What it does

**Pages.** A bottom bar with the address and the search, one context-aware
round button, a separate back arrow for page history, pull-to-reload,
find-on-page with a counter, reading aloud at a chosen speed, printing and
saving as a document, the desktop version of a page.

**Tabs.** A counter in the corner opens the list; tabs keep their history and
scroll position across a restart. A private tab writes nothing to history,
never takes cookies from other sites, and wipes the cookies and stored data
of the sites it spoke to when it closes.

**Bookmarks and shelves.** A shelf is a name and a few words; a bookmark
stands on every shelf whose words appear in its address, its title or the
page's own description.

**Reading.** PDFs are laid out page under page, each page drawn as it comes
near the screen. Markdown is rendered rather than stripped; plain text,
`docx` and `odt` are shown in the browser's own typography. Files handed over
by other applications open the same way.

**Downloads.** Files are sorted into the phone's own folders by kind, each in
a folder of the browser's own. The catalogue shows what was fetched, with
progress, retry and removal. Files with no address — `blob:` and `data:` —
are read out of the page itself and written by the browser.

**News.** Feeds the reader chooses, read on the phone, newest first, three
days back, refreshed once in a few hours rather than endlessly. A catalogue
of feeds by subject and place ships with the browser. Search forgives typos,
grammatical endings, the wrong keyboard layout and Latin written for
Cyrillic. Topics can be hidden before they are shown.

**The bench.** What a site keeps on the phone and what it asked for, with a
two-press "forget this site"; what plays on the page and where it came from;
calm pages, which stop video that starts by itself and pin bars that follow
you; cookies — per-site states (keep, forget at closing, keep out), a wipe at
closing, third-party cookies refused by default, and a window into the jar of
the site in front, with search, copy and removal one cookie at a time.

**The look.** One accent with hue, richness and brightness, the ground from
near-black to a deep colour, the solidity of the bar, text size, day or
night for pages, full screen as a choice, and a home-screen widget with the
clock, the sky and the charge.

**Carrying over.** Settings, language and bookmarks with their shelves go
into one file, to keep or to send. The bookmarks also copy themselves after
every change, keeping the last five versions in a folder that outlives the
application.

**Language.** The interface is English; every other language is a module —
one text file, filled in the browser or in any editor. A module file opened
from any page is recognised and offered. See `modules/README.md`.

## Building

```sh
KEYSTORE=../keys/your.keystore KSPASS=<password> SDK=$HOME/sdk/android-33.jar \
  sh build.sh nixie-<version>
```

`build.sh` compiles the sources against `android.jar`, packs the resources
with `aapt`, converts with `d8` and signs with `apksigner`. The result is
`out/nixie-<version>.apk`. No Gradle, no daemon, no network.

## Layout

```
AndroidManifest.xml
build.sh            the whole build
assets/             search engines, feed catalogue, topic words, notices
res/                icons, widget layouts, colours
src/                the application, one package
modules/            language modules and how to write one
docs/               the project page, fed by one text file
```

## Licence

MIT. See `LICENSE`. The feed catalogue and the topic words come from the
public files of Kagi News, also MIT; the glyphs are Material Symbols, Apache
2.0; the weather comes from Open-Meteo (CC BY 4.0) and the geomagnetic index
from NOAA SWPC (public domain). The full notices are in the application under
Inside, and in `assets/notices.txt`.
