# Architecture

Player Owl has two screens and a few small files. It uses framework views and Media3 ExoPlayer, with no UI toolkit, so the release APK stays near 1.3 MB.

## How the pieces connect

`PlayerActivity` is the coordinator: it turns touch events into calls on the player, the audio stream and the window. The logic it depends on stays free of Android types, so plain JVM unit tests can cover it.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/diagrams/architecture-dark.svg">
  <img alt="LibraryActivity loads videos through Library.kt, which queries MediaStore, and sends a video URI to PlayerActivity. PlayerActivity exchanges touch and gesture events with Gestures.kt, uses PlayerMath.kt, saves its position through Resume.kt, drives ExoPlayer, and sets volume and brightness." src="docs/diagrams/architecture-light.svg">
</picture>

| File | Job |
|:---|:---|
| `LibraryActivity.kt` | Asks for permission and shows folders. Started again with a folder path, it shows that folder's videos. |
| `Library.kt` | Queries MediaStore, groups videos into folders, loads and caches thumbnails. |
| `PlayerActivity.kt` | Owns ExoPlayer, the controls, the on-screen meter and system bar hiding. |
| `Gestures.kt` | Turns raw touch points into gesture events. No Android or player types. |
| `PlayerMath.kt` | Pure math for seek targets, level clamping and video fit. |
| `Resume.kt` | Decides what to remember and stores it in SharedPreferences. |

A file manager can also open `PlayerActivity` directly through its `ACTION_VIEW` intent filter. This reaches files that MediaStore does not index.

`LibraryActivity` passes the folder's video ids to `PlayerActivity`, in list order, for the previous and next buttons. A video opened from a file manager has no list, so those buttons stay hidden.

## How resume works

The app remembers one video: its URI and position. `PlayerActivity` saves in `onStop`, which runs for every normal way out of the app, and when previous or next switches the video. It starts the video from the saved position when the URI matches.

- **Finished videos are forgotten.** Closing within the last 5 seconds counts as finished, so the video restarts next time.
- **An accidental open changes nothing.** Another video closed within 2 seconds does not replace the remembered one.
- **Deleted videos are forgotten.** `LibraryActivity` compares the saved URI with the media index every time it loads.

## How a touch becomes an action

`Gestures` locks a drag to one action as soon as the finger passes the touch slop. The action cannot change until the finger lifts.

A second tap on the same half of the screen within Android's double-tap time skips 10 seconds. A single tap therefore waits that long before it shows or hides the controls.

`PlayerActivity` passes the same touches to Android's `ScaleGestureDetector`. A pinch switches between two sizes, fit and fill, and has no levels in between. The second finger cancels any drag in `Gestures`, so a pinch never changes the volume, brightness or position.

A horizontal drag that starts within 48dp of the left or right edge does not seek, so the system back gesture works there. Vertical drags and taps still work in those zones.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/diagrams/gestures-dark.svg">
  <img alt="A touch that stays inside the slop is a tap, and a quick second tap on the same half skips 10 seconds. A horizontal drag seeks, unless it starts at a side edge. A vertical drag from the top or bottom edge is ignored because it reveals the system bars. Other vertical drags change brightness on the left half and volume on the right half." src="docs/diagrams/gestures-light.svg">
</picture>

## Decisions

- **ExoPlayer, not libVLC or mpv.** It adds about 1 MB instead of 20 MB or more. The cost is that video codecs depend on the phone's decoders, and WMV and RMVB do not play.
- **MediaStore, not a file browser.** One narrow permission and instant loading. Folders without videos and `.nomedia` folders do not appear.
- **Compressed APK.** The native library and code are compressed inside the APK, which halves the download to 1.3 MB. Android unpacks the native library at install, so the installed app takes more space than the APK.
- **No INTERNET permission.** The manifest removes it, so the app cannot reach the network.
- **Scrubbing mode while seeking.** `setScrubbingModeEnabled` keeps the picture following the finger during a drag.

## Testing

`./gradlew test` runs the JVM tests for `Gestures`, `PlayerMath`, `Resume` and `toFolders`. The activities and layouts have no automated tests, so check them on a device.
