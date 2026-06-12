# OpenSpec: Java Cassette Player UI

## Goal
Create a Java desktop music player inspired by a Sony Walkman cassette player.

The experience should feel like using a cassette player, not a normal playlist app.

## Core concept
Users do not play arbitrary songs directly.

Instead:

1. User adds audio files from computer.
2. Added songs are stored on a “logical cassette”.
3. When cassette is inserted/selected and played, only songs from that cassette can be played.
4. Each cassette behaves like a limited playlist/tape.

## Required UI
Create a Walkman-style player UI with:

- Cassette player body
- Visible cassette window
- Two spinning cassette reels / mechanisms
- Buttons:
    - Start / Play
    - Stop
    - Rewind
    - Optional: Fast Forward, Eject
- Cassette title / name
- Current song display
- Playback progress

## Required behavior

### Cassette management
- User can create a cassette.
- User can add songs from local computer to the cassette.
- Songs remain associated with that cassette.
- Multiple cassettes should be supported if simple to implement.

### Playback
- Pressing Start plays the current song from the selected cassette.
- Stop stops playback.
- Rewind moves playback back:
    - either to beginning of current song
    - or previous song if already near beginning.
- Only songs on the selected cassette are available for playback.

### Animation
- While playing:
    - cassette reels should spin.
    - player should visually look active.
- When stopped:
    - reels stop spinning.
- When rewinding:
    - reels spin faster and/or backwards.

## Technical requirements
- Java application.
- Use the existing Winamp example as reference if available.
- Prefer JavaFX for UI and animation.
- Use JavaFX MediaPlayer for audio playback.
- Store cassette metadata locally, for example JSON file:
    - cassette name
    - list of song file paths
    - current position/index

## Acceptance criteria
- I can create/select a cassette.
- I can add local MP3 files to that cassette.
- I can press Start and hear only songs from that cassette.
- I can Stop playback.
- I can Rewind.
- Reels visibly spin during playback.
- Reels stop when playback stops.
- The UI visually resembles a Sony Walkman cassette player.