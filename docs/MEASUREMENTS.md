# What the Gateway recordings contain

Measured 2026-12-29 from lossless copies: 60-second windows, Hann-windowed FFT per ear (0.017 Hz bins).
Only frequencies were taken. No Monroe audio, voice or script is in this app.

| Recording | Tone pairs, left / right Hz | Beat |
|---|---|---|
| Free Flow 10 | 100 / 104, 298.5 / 302.5, 497 / 493.2 | 4 Hz (3.7 to 4.1, drifting slightly like tape) |
| Free Flow 12 | 100.75 / 99.25 | 1.5 Hz |
| | 252 / 248, 302 / 298 | 4 Hz |
| | 405 / 395, 505 / 495, 605 / 595 | 10 Hz |
| Exploring Intuition, 10 to 31 min | same six pairs as Free Flow 12, ears swapped | 1.5, 4 and 10 Hz |
| Exploring Focus 15 | 175 / 179, 262 / 266, 304 / 300 | 4 Hz |
| | 503.9 / 511.2, 606.6 / 599.3, 807.3 / 800 | 7.3 Hz |
| Free Flow 21, most of it | 99.25 / 100.75 | 1.5 Hz |
| | 198 / 202, 248 / 252, 298 / 302 | 4 Hz |
| | 496.5 / 503.75, 626.5 / 633.75, 746.5 / 753.75 | 7.25 Hz |
| Free Flow 21, around 17 to 25 min | 592 / 608, 747 / 763, 892 / 908 | 16 Hz |
| Living Body Map, all of 5 to 32 min | 100.75 / 99.25 | 1.5 Hz |
| | 202 / 198, 252 / 248, 302 / 298 | 4 Hz |
| Energy Food, at 5 min | 98.85 / 102.8, 399.1 / 395.6, 498.6 / 502.35 | 3.5 to 4 Hz |
| Energy Food, 12 to 27 min | no matching pairs found | |
| Energy Food, at 32 min (return) | 315.8 / 300.6, 491.8 / 507.1 | 15.2 Hz |
| | 400 / 396.2 | 3.8 Hz |
| First Stage Separation | no matching pairs found | |

## Focus levels in Wave III

The manual names none, so these come from what the narrator says on the tapes, found with speech recognition:
Lift Off and Remote Viewing go to 10. Vectors, Five Questions, Energy Food and First Stage Separation go to 10, then 12, and back.

## Wave sound

On the openings of four Wave III tapes (Lift Off, Vectors, Energy Food, First Stage Separation), the level from 2.5 to
6 kHz builds for roughly 6 to 17 seconds, unevenly, then falls by around 10 dB in a few seconds. The app's waves copy that shape.
How Monroe's team made the sound is not known.

## Limits

- One recording per level, 2 to 6 windows each. Other tapes or editions may differ.
- The levels in the app are approximate. The 4 Hz pairs in Focus 15 did not all play at the same time.
- Focus 12, Focus 21, Living Body Map and Exploring Intuition also have a cluster at 49.75 to 50.5 Hz. It is left out because phones and most headphones barely play it.
- Movement in the noise was only looked at in those openings, so this is not a full copy of Hemi-Sync.

`tools/measure.py` repeats the analysis on files you have.
