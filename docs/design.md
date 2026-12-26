# Design

Minimal in what is on the screen, generous in how it looks. The rules behind it:

**An instrument is a place.** Each style has a world of material colours that stays the same by day and night, because a piano
does not turn white in the morning. Everything that is not an instrument is paper, and paper follows the system's light or
dark setting.

| Style | World | A piece is | Progress is |
|-------|-------|-----------|-------------|
| Keys | Black lacquer, ivory, red felt | A white key, with black keys in the real pattern | The note at its end |
| Strings | Rosewood, bronze | A string, thick ones first; it swings when touched | A finger moving up the neck |
| Voice | Evening air, warm light | A recording with a waveform of its own | How much of it is lit |
| Anything else | Paper | A note on a stave | The note itself |

**One sign for progress.** A whole note is on the list, a half note is being learned, a quarter note can be played: the note
fills up. The same drawing (`StatusNote`) is used everywhere and always has a text for screen readers.

**Decoration has to say something.** The finger, the waveform and the note show the status.

**No bookkeeping.** The app knows what you are learning, not when, how often or how long you practise. No clock, no log, no
streaks, no reproach.

**Edit where you look.** No mode and no management area. Status changes with one tap wherever a piece is shown in full, names
save while typing, order changes by holding and dragging.

**Ask only before something is lost.** Deleting something with content, restoring over existing data and leaving a changed
form ask first. Nothing else does.

**Type.** Instrument Serif for names of things, Instrument Sans for everything that explains or acts. Both are bundled, since
the app has no internet permission.

**Accessibility.** Touch targets are at least 48 dp, text scales with the system, and drag handles offer "move up" and "move
down" as actions to screen readers. Pieces can also be moved to another collection in their form.
