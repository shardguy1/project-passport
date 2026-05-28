# Project Passport

**Project Passport** is a two-part solution (Paper plugin + Fabric mod) that lets server administrators verify which mods a player has installed.

The client mod automatically sends its mod list to the server on join, and the server can display that list (with blacklist highlighting) using either a chest GUI or a custom client-side GUI.

---

# 🧩 Components

| Component           | Environment           | Target Version                |
| ------------------- | --------------------- | ----------------------------- |
| **Passport Plugin** | Paper / Purpur server | **26.1.2** (Minecraft 1.21.1) |
| **Passport Mod**    | Fabric client         | Minecraft **1.21.1**          |

Both communicate via the custom plugin channels:

* `passport:query`
* `passport:open_gui`

---

# 📦 Plugin (Server-side)

## Features

* Receive and store mod lists from connecting players.
* Enforce a mod requirement: kick players who do not send a mod list within a configurable timeout.
* Display a player’s mods via `/mods` command:

  * **Console**: plain text list.
  * **In-game**: either a chest GUI (paged) or a custom client-side GUI (if the target player also has the Fabric mod).
* Blacklist detection — mark certain mod IDs or names (e.g. `wurst`, `meteor`) with a red `[!]`.
* Whitelist players (by username) who bypass the mod requirement.

---

## Commands

| Command          | Permission            | Description                 |
| ---------------- | --------------------- | --------------------------- |
| `/mods`          | *(none – self)*       | Show your own mods.         |
| `/mods <player>` | `passport.viewothers` | Show another player’s mods. |

---

## Configuration (`plugins/Passport/HNC/config.yml`)

```yaml
# Keywords that trigger blacklist marking (case-insensitive substring)
blacklisted-keywords:
  - wurst
  - meteor

# Require clients to send their mod list within the timeout?
require-mod-to-join: false

# Seconds to wait before kicking a player who hasn't sent a mod list
mod-timeout-seconds: 10

# GUI type: CHEST (default paged inventory) or CUSTOM (client-side GUI)
gui-type: CHEST

# Players who are exempt from the mod requirement (case-insensitive)
whitelisted-players:
  - Notch
  - Dinnerbone
```

---

## Installation (Plugin)

1. Place the `Passport-<version>.jar` into your server’s `plugins/` folder.
2. Restart the server (or use a plugin manager like PlugMan).
3. Edit the configuration file and reload with `/passport reload` (if implemented) or restart.

> **Note:**
> For the `CUSTOM` GUI type to work, the **target player** must also have the Passport Fabric mod installed. Otherwise, the server falls back to the chest GUI.

---

# 🧵 Mod (Client-side – Fabric)

## Features

* On join, automatically sends a JSON list of all installed Fabric mods (ID + name) to the server.
* Listens for the custom GUI packet (`passport:open_gui`) and opens a client-side screen showing another player’s mod list.
* Works alongside any other Fabric mods — no performance impact.

---

## Requirements

* Minecraft `1.21.1`
* Fabric Loader `0.16.9` or later
* Fabric API `0.102.0+1.21.1`

---

## Installation (Mod)

1. Download the `passport-<version>.jar` (Fabric version).
2. Place it in your `mods/` folder alongside Fabric API.
3. Launch the game with the Fabric profile.

---

# ⚙️ How It Works (Client)

```text
Player joins server
    ↓
Mod sends payload on 'passport:query' channel
    ↓
Server stores mod list
    ↓
Admin runs /mods <player>
    ↓
Server sends 'passport:open_gui' packet to the requesting client
    ↓
Client opens a custom screen (ModListScreen) showing target's mods
```

---

# 🖥️ Client-side GUI (ModListScreen)

## Features

* Displays up to 15 mods per page.
* Green text = allowed mods.
* Red text = blacklisted mods (based on server rules).
* Paging buttons:

  * Previous
  * Next
  * Done (close screen)

---

# 🔧 Building from Source

The project is a multi-module Gradle build:

```text
Project Passport/
├── paper-plugin/      # Server plugin (Paper 26.1.2)
├── fabric-mod/        # Client mod (Minecraft 1.21.1)
└── build.gradle       # Root settings
```

---

## Build the Entire Project

```bash
git clone https://github.com/shardguy1/project-passport.git
cd project-passport
./gradlew clean build
```

### Artifacts

* Plugin:
  `paper-plugin/build/libs/Passport-<version>.jar`

* Mod:
  `fabric-mod/build/libs/Passport-<version>.jar`

---

# 🔁 Compatibility & Protocol

The communication protocol is intentionally **version-agnostic** as long as the channel names and JSON format remain unchanged.

* Plugin version `26.1.2` works with the Fabric mod for Minecraft `1.21.1`.
* Updating the server to a newer Paper build for Minecraft `1.21.1` requires no changes.
* For future Minecraft updates:

  * The plugin can likely remain unchanged.
  * The Fabric mod may require updated mappings and networking API adjustments.

---

# 📄 License

MIT — feel free to use, modify, and distribute.

---

# 👥 Authors

* Shardguy — initial work

---

# 🙏 Acknowledgements

Special thanks to the Fabric and Paper communities for their excellent APIs.
