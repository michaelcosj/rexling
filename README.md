# <img src="docs/images/rexling-logo.png" alt="Rexling blue dinosaur logo" width="48" height="48" align="absmiddle"> Rexling

## Overview

Rexling is an unofficial native Android client for Superlogical Rex.
Access your terminal sessions from your phone or tablet, with touch controls
for everyday shell work, Neovim, Codex and Claude.

Rexling’s redesigned interface follows **Material 3 Expressive**, from the floating
terminal dock to the grouped controls in the Sessions sidebar.

### Fold cover display

| Light · Keyboard open | Dark · Keyboard closed |
| :---: | :---: |
| <img src="docs/images/rexlink-android.png" alt="Light cover display with Codex in the terminal and the keyboard open" width="340"> | <img src="docs/images/rexlink-android-dark.png" alt="Dark cover display with the Rexling client tab and pane icons in the floating dock" width="340"> |

### Unfolded portrait

Pin the Sessions sidebar to keep the host, session and tab list beside the terminal.

| Light theme | Dark theme |
| :---: | :---: |
| <img src="docs/images/rexlink-android-unfolded-portrait-light.png" alt="Light portrait layout with the Sessions sidebar pinned beside the terminal" width="340"> | <img src="docs/images/rexlink-android-unfolded-portrait-dark.png" alt="Dark portrait layout with the Sessions sidebar pinned beside the terminal" width="340"> |

### Unfolded landscape

In landscape, the pinned Sessions sidebar sits beside two tiled Codex panes.

| Light theme | Dark theme |
| :---: | :---: |
| <img src="docs/images/rexlink-android-unfolded-landscape-light.png" alt="Light landscape layout with two side-by-side Codex panes" width="420"> | <img src="docs/images/rexlink-android-unfolded-landscape-dark.png" alt="Dark landscape layout with two side-by-side Codex panes" width="420"> |

## Installation and build

Rexling supports **Android 9 or newer on 64-bit ARM devices**. You need a running
Rex server. Connect through your phone’s Tailscale VPN, optional built-in Tailscale,
or SSH.

### Install an APK

**Before updating:** This version removes Classic UI and uses Material 3 Expressive for everyone. To keep Classic UI, stay on [Rexling 2026.12.24 (build 193)](https://github.com/shulhi/rexling/releases/tag/2026.12.24-build193-fe401bfb0f).

Download an APK from [GitHub Releases](https://github.com/shulhi/rexling/releases),
open it on your phone, and allow installation when Android asks. Open Rexling
and enter your Rex server’s private HTTPS URL or `ssh://user@host`. On Android 17+, allow local
network access when prompted.

### Build from source

Install Android Studio, the Android SDK/NDK, Rust, Go, Python and curl. Exact versions
and setup instructions are in [BUILDING.md](BUILDING.md).

```sh
git clone https://github.com/shulhi/rexling.git
cd rexling
./rexling-android/scripts/gradle.sh :app:shareRelease
```

The build downloads the pinned native dependencies and produces an APK and
SHA-256 checksum in `rexling-android/dist/`. Open `rexling-android/` in Android
Studio to work on the app.

## Features

- **Connection options** — SSH with encrypted key storage or keyless Tailscale SSH,
  optional built-in Tailscale and custom Headscale control servers. [Connection setup](docs/connections.md)
- **Servers and sessions** — connect to multiple Rex servers, create and rename
  sessions, and restore your last session, tab and pane.
- **Tabs and panes** — switch tabs from the dock or Sessions sidebar. Use **+** beside
  a session to add a tab. Rename and reorder
  terminals, preview layouts, split right or below, and dock or float panes.
- **Foldables and tablets** — show up to four tiled panes at once on supported
  full-screen layouts. Floating panes can sit over tiled terminals on unfolded
  foldables.
- **Floating panes** — use the floating-pane button beside the keyboard control
  to reopen a floating terminal.
- **Automatic pane takeover** — opening a pane takes control and resizes its
  terminal to fit your screen, letting terminal applications reflow their text.
- **Optional focus following** — enable **Settings → Workspace → Follow Rex’s focus** to follow the current tab. It is off by default. When another client or program focuses a pane, Rexling can show it without taking control. It stays put while you type. To let a command addressed to this device open another session or tab, also enable **Allow session and tab switching**.
- **Kitty graphics** — display terminal images through libghostty, including
  PNG/RGB/RGBA images, transparency and animation. Images restore with the
  terminal snapshot when reconnecting.
- **Keyboard and touch controls** — customize the keyboard toolbar and Ctrl
  shortcuts. Use the arrow joystick, navigation popup, function keys, and
  Neovim shortcuts in a wheel or grid.
- **File and image uploads** — attach files or paste images with upload progress
  and cancellation. Rex inserts the uploaded path into the destination terminal.
  Requires Rex API revision 11 or newer.
- **Port forwarding** — open remote TCP services in your phone’s browser, with
  automatic reconnection and background forwarding. Requires Rex API revision 14
  or newer.
- **Activity and notifications** — track working tasks, finished tasks and
  requests for attention. Unread dots identify tabs and floating panes with
  new activity, with optional background alerts.
- **Display options** — light, dark and system themes, a compact top bar that
  can follow the keyboard, immersive mode, program icons and frosted overlays.

See the [Android guide](rexling-android/README.md) for more details.

## Project status and license

Rexling is an independent, unofficial client maintained on a **best-effort basis**.
Compatibility with future Rex versions and ongoing support are not guaranteed.
The app is provided **AS IS**, under the terms of the license.

Copyright 2026 Shulhi Sapli and contributors. Project code is licensed under
[Apache License 2.0](LICENSE). Third-party dependencies and assets retain their
own terms, listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
