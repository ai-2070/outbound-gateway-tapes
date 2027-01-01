# Outbound

An Android app for exploring altered states with sound: a different tone in each ear, changing on a timer, with
something to do at each stage. Speak what arrives, keep it in a journal, and test whether it holds up.

<p>
  <img src="docs/screens/explore.png" width="24%" alt="Explore: the journeys in suggested order">
  <img src="docs/screens/journey.png" width="24%" alt="A journey's start page with each stage explained">
  <img src="docs/screens/lab.png" width="24%" alt="Lab: setting the tone for each ear">
  <img src="docs/screens/symbol.png" width="24%" alt="A symbol: when it came, how, and what it means to you">
</p>

> **Before you use it.** Headphones at a low volume. Never while driving. Skip it if you have epilepsy or have had
> psychosis or mania, unless a doctor says otherwise. If it starts costing you sleep or leaves you frightened or unlike
> yourself, stop and talk to someone.

**What is known.** People do report strong experiences with sounds like these. Studies of whether the beat itself causes
them are mixed. Nothing shows that sound or imagery cures illness, reverses ageing or gives knowledge you could not have,
and this app is not medical treatment. The Journal has a page, *What holds up*, so you can check for yourself.

**Independent.** Inspired by the Gateway material, but not affiliated with or endorsed by the Monroe Institute, Monroe
Products or Hemi-Sync. It contains none of their recordings or texts.

**Private.** Nothing you write or record is collected, sent to us or analysed. The app has no internet permission, no
account, no ads and no tracking. Things can leave the phone in two ways: a backup you save or share, and Android's own
backup if you have it on (what you write, not your voice recordings). The guiding voice is recorded in advance, so what
you type is never given to a speech app.

## Install

Needs Android 8.0 or later. Download the APK from the latest release, open it on the phone and allow the install. Android
warns about it because it does not come from the Play Store.

**Coming from 1.0 or 1.1:** those were signed with a different key, so Android will not install 1.2 over them. In the old
app, use *Journal > Export* to keep a text copy, uninstall it, then install 1.2. Old entries cannot be loaded back in.
From 1.2 on, updates install normally, and *Settings and about > Back up or restore* saves everything.

## What is in it

- **Explore**: seventeen guided journeys (First look, Learn Focus 10, Learn Focus 12, Ask and receive, Open channel, Intuition, Pattern, Living image, Light for the Earth, The edge, Exit, Outside time, Body map, Younger, Rainbow bridge, Daily bridge, Open-eyed walk) and the sealed picture game. A voice prompts, you speak what arrives, and each recording is filed under the moment it was said.
- **Tapes**: plays your own Gateway recordings from a folder you choose on the phone, with the matching manual page, voice recording and journal. Nothing is copied or bundled. For people without them, a page links to the [official shop](https://hemi-sync.com/product-category/by-genre/gateway-experience/) and explains where to put the files.
- **Lab**: build your own. Up to 6 tone pairs per stage, a background (pink noise, waves, wind or deep), stage length, glide between stages, a note on the screen, and stop or hold at the end. "Listen" plays changes as you make them. Share a journey as a small file, and open journeys from others.
- **Journal**: sessions, synchronicities, dreams and locked predictions, with search, text export, and backup to a single file.
  - *Your symbols*: words and images you tag, how they came, and whether they showed up in sessions or in life first.
  - *What holds up*: sealed pictures scored against chance, blind beat / no-beat sessions, a tally of predictions, and which journeys took you furthest.
- **Settings and about**: spoken guidance, balance between the ears, a mode for hearing with one ear, backup, and about.

Body map and Younger ask for a 0 to 10 rating before and after. Set `rate` on any program to get the same.

Any journey can start after a silent delay (30 min, 4½ h, 6 h), for use during sleep.

## Build

JDK 17+ and Android SDK 36. In PowerShell, from this folder:

    $env:JAVA_HOME = "<path to a JDK>"
    .\gradlew.bat installDebug          # builds and installs on the connected phone
    .\gradlew.bat testDebugUnitTest     # tests
    .\gradlew.bat assembleRelease       # app/build/outputs/apk/release/

Debug builds are `app.outbound.debug`. They install next to the released app and have their own journal.

A signed release needs the release key in `<home>/Android/outbound-key/`: the `.jks` file and a `keystore.properties` with
`storeFile`, `keyAlias`, `storePassword` and `keyPassword`. Without it the release APK is unsigned. **Back that folder up
and never commit it.** If it is lost, nobody can update without uninstalling first.

## Where to change things

All under `app/src/main/java/app/outbound/`:

| To change | Edit |
|---|---|
| Beginner page and stage explanations | `Notes.kt` |
| What a journey is for, and which drawing each stage gets | `JourneyGuides.kt` |
| The drawings | `ui/Drawings.kt` |
| Order and grouping in Explore | `groups` in `Programs.kt` |
| Journeys: tones, timing, spoken lines, pictures | `Programs.kt` |
| Sound generation, fades, number of layers | `Synth.kt` |
| Voice, notification, pausing, delay | `SessionService.kt` |
| The voice, or any spoken line | the `Cue` in `Programs.kt`, then run `tools/voice.py` |
| How the voice is played | `Narrator.kt` |
| What is saved | `Store.kt` (new fields need default values, or old journals stop loading) |
| Hearing balance and one-ear mode | `Ears.kt` |
| Backup file and restore rules | `Backup.kt` |
| Journey averages | `Stats.kt` |
| Symbols and where they came back | `Symbols.kt`, `ui/Symbols.kt` |
| Terms and tools: meaning, steps, tapes | `Terms.kt` (own words only) |
| Rainbow Bridge page | `Bridge.kt` (own words only) |
| The history page | `Story.kt` (keep it to what the sources say) |
| About text | `about` in `Notes.kt` |
| Colours, text sizes, ring visual | `ui/Theme.kt` |
| Transitions, tab bar, level marks | `ui/Motion.kt` |
| Shared journey files, and the checks on them | `Shared.kt` |
| Screens | `ui/Explore.kt`, `Lab.kt`, `SessionUi.kt`, `Results.kt`, `Journal.kt`, `Settings.kt` |

A stage looks like this:

    Stage("Receive", seconds = 180, layers = listOf(Layer(left = 100f, right = 104f, gain = 0.6f)),
          noise = 0.2f, glide = 10, cues = listOf(Cue(5, "Spoken five seconds in, once tools/voice.py has recorded it.")))

A stage's Focus level is looked up from its tones (`Programs.focus`). If you add a new tone set, add it there too.
Change the tones of a copied journey and its label disappears, because they are no longer that level's tones.

## How it fits together

`Session.start` creates the journal entry (and secretly picks the picture or the blind condition), then starts
`SessionService`, which owns a `Player` thread streaming `Synth` output. Screens watch `Session.running`.
A session stopped within a minute with no recordings is discarded.

## Backgrounds

`Background` in `Synth.kt` shapes one pink noise source into waves, wind and deep. Rules, checked by `SynthTest`: no
recordings, the same in both ears, no tone of its own, and movement far slower than the slowest beat. Lab journeys set
the sound per stage; journeys use the one picked on their start page.
While something plays, Tones, Noise and Guidance each have a volume, kept for next time. They start at 35%,
50% and 35%, with wind as the sound.

## Your own tapes

Put the recordings and PDF manuals in one folder on the phone (Android will not allow the top of Download itself, so use a
folder inside it) and choose it in the Tapes tab. Files are matched to the 50 exercises of Waves I to VIII by name, in `Tapes.kt`. The
descriptions in `TapeGuides.kt` are written for this app; do not paste manual text there. Manuals are
matched by the words "Wave I" to "Wave VIII". The page numbers there fit one scan (16, 10, 11, 8, 9, 11, 12 and 12 pages); other editions can
still be read whole.

PDFs that belong to no Wave are listed under Documents.

## Where the tones come from

Focus 10, 12, 15 and 21, Body map and parts of Younger use tone pairs measured from the Gateway recordings: see `docs/MEASUREMENTS.md`.
The vibration, return and walk tones, the timing and the wording are this app's own.

## Ideas not built

- A partner mode for sealed pictures, where someone else holds the target

## Patterns

A journey with `pattern = true` needs a line of text and a date to check it. The session entry gets `due` and an open `outcome`; from that date the top of the Journal asks whether it happened (`Entry.ready` in `Store.kt`). There is no notification.

## License

Outbound is free software under the [GNU General Public License, version 3](LICENSE). You may use, study, change and share it.
If you pass on a version of it, changed or not, you have to pass on its source code under the same license.

Titles are set in [Jost](https://github.com/indestructible-type), under the SIL Open Font License, in `app/src/main/assets/licenses`.
The voice recordings were made with [Kokoro](https://huggingface.co/hexgrad/Kokoro-82M), whose model is under the Apache License 2.0.

Outbound is not connected to the Monroe Institute or Hemi-Sync. Their recordings and manuals are not part of it, and this license does not cover them.
