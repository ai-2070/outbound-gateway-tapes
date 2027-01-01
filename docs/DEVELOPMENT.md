# Development

How to build Outbound, and where things are. For what the app does, see the [README](../README.md).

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

Focus 10, 12, 15 and 21, Body map and parts of Younger use tone pairs measured from the Gateway recordings: see [MEASUREMENTS.md](MEASUREMENTS.md).
The vibration, return and walk tones, the timing and the wording are this app's own.

## Ideas not built

- A partner mode for sealed pictures, where someone else holds the target

## Patterns

A journey with `pattern = true` needs a line of text and a date to check it. The session entry gets `due` and an open `outcome`; from that date the top of the Journal asks whether it happened (`Entry.ready` in `Store.kt`). There is no notification.

## Smaller notes

- Set `rate` on any program to ask for a 0 to 10 rating before and after, as Body map and Younger do.
- The pictures in the README use made-up entries. `social-preview.png` is the card GitHub shows when the project is shared.
