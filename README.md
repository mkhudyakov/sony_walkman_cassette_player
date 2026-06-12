# Walkman — a cassette-style music player (Java / Swing)

A desktop music player modeled on a Sony **WM-FX141** Walkman. It deliberately
does *not* behave like a normal playlist app: you don't play loose songs — you
load a **cassette**, and only the songs on that cassette can play.

![the deck](shot.png)

## Run it (the easy way)

You only need a Java runtime, version **17 or newer**. No JavaFX, no Maven,
nothing else to install — the MP3 decoder is baked into the jar.

```bash
java -jar Walkman.jar
```

Or use the helper for your OS:

- **macOS / Linux:** `./run.sh`
- **Windows:** double-click `run.bat`

> Don't have Java? Install a JDK from https://adoptium.net (Temurin 17+),
> then run the command above.

## How it works

1. **Create a cassette** — *New Tape* (a starter tape, "Mixtape 1", is made on
   first launch).
2. **Add songs** — *Add Songs…* opens a file picker. Pick local `.mp3`
   (also `.wav`, `.aiff`, `.au`). Those files are now associated with that tape.
3. **Load a tape** — choose it in the *TAPE* dropdown. The deck only plays songs
   from the loaded tape.
4. **Play** — press the transport keys on the deck.

### Transport keys (left → right)

| Key | Does | Shortcut |
|-----|------|----------|
| ◀◀  | **Rewind** — restart current song, or jump to the previous song if you're in the first few seconds | `←` |
| ▶ / ‖ | **Start / Pause** — play the current song, or pause/resume | `Space` |
| ■   | **Stop** — halt and park the head at the start of the song | `S` |
| ▶▶  | **Fast-forward** — jump to the next song | `→` |
| ⏏   | **Eject** — clear the deck (your tapes stay saved) | — |

You can also **double-click a song** in *TAPE CONTENTS* to play it.

### The animation

- **Playing:** both reels spin, the supply reel empties while the take-up reel
  fills, the PLAY light is lit, and the green LCD is bright.
- **Stopped / paused:** the reels hold still.
- **Rewind / fast-forward:** the reels spin fast (backwards on rewind).

## Where your tapes are stored

Cassette metadata is a small JSON file in your home directory:

```
~/.walkman/cassettes.json
```

It stores each tape's name, its list of song file paths, and the current song
index. Your actual audio files are never copied or moved — the tape just
remembers where they live.

## Build from source

```bash
./build.sh        # compiles src/ against lib/mp3decoder.jar and rebuilds Walkman.jar
```

Requires a JDK (`javac`) 17+. The build needs no internet access.

## Project layout

```
Walkman.jar              the runnable app (app + MP3 decoder, all in one)
run.sh / run.bat         convenience launchers
build.sh                 rebuild the jar from source
shot.png                 a render of the deck
lib/mp3decoder.jar       pure-Java MP3 decoder (JLayer + Tritonus + MP3SPI)
src/com/walkman/
  Json.java              tiny dependency-free JSON reader/writer
  Cassette.java          a tape: name, song paths, current index
  CassetteStore.java     load/save tapes to ~/.walkman/cassettes.json
  TapePlayer.java        the audio transport (play/stop/rewind/ff, auto-advance)
  DeckKey.java           a painted cassette-deck button
  WalkmanBody.java       the painted device: reels, LCD, branding, keys
  WalkmanFrame.java      the window: tape management + song list + wiring
```

## Notes on MP3 support

Java's built-in `javax.sound.sampled` handles WAV/AIFF/AU but not MP3. This app
bundles the classic pure-Java decoder stack (JLayer + Tritonus-share + MP3SPI),
which registers an MP3 → PCM converter via the Java Sound SPI. That's why a
single `java -jar Walkman.jar` plays MP3s with zero extra setup.
