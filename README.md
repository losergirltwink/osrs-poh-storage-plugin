# POH Tracker

A RuneLite plugin that reads what's stored in your Player-Owned House — S.T.A.S.H. unit
built-status and Costume Room contents (Treasure Chest, Armour Case, Magic Wardrobe, Cape Rack,
Fancy Dress Box, Toy Box) — and optionally exports it so a group can see it without having to log
in and check in person.

It was built for a group ironman team that needed visibility into what's stashed in one player's
POH (the group's "banker"), since [group ironmen tracker](https://github.com/christoabrown/group-ironmen-tracker)
doesn't cover POH storage. That said, nothing about it is GIM-specific — it works the same way for
any account, solo or grouped. It's entirely read-only: it never adds menu options, sends game
actions, or touches anything other players can see.

## What it tracks

- **S.T.A.S.H. units** — built/not-built status for all 119 units.
- **Costume Room** — the item names currently stored in each of the six containers.

It does **not** currently track STASH filled-status (only built-status) — see `CLAUDE.md` for why.

## Getting your data out

Two independent, opt-in ways to see the tracked data outside the game client:

### CSV export (no setup required)

Enabled by default. Every time tracked contents change, the plugin writes two files to your
RuneLite folder:

- `~/.runelite/poh-tracker/stash-units.csv`
- `~/.runelite/poh-tracker/costume-room.csv`

You can open these directly, import them into a spreadsheet (File > Import in Google Sheets or
Excel), or hand them to your group however you like. This never leaves your machine.

### Webhook sync to a Google Sheet (opt-in, off by default)

Sends the same data to a webhook URL you configure, intended for a Google Apps Script Web App
bound to a Sheet, so the data updates live for anyone with access to that Sheet. This submits your
IP address to whatever server you point it at, so it's disabled by default and RuneLite will show
a warning the first time you enable it.

**Setup:**

1. Create (or open) the Google Sheet you want the data written to.
2. In the Sheet, go to **Extensions > Apps Script**. Delete the boilerplate code and paste in the
   full contents of [`google-apps-script/Code.gs`](google-apps-script/Code.gs) from this repo.
3. *(Recommended)* In the Apps Script editor, go to **Project Settings** (gear icon) **> Script
   Properties**, and add a property named `SHARED_SECRET` with a value only your group knows. This
   is the only thing protecting the Sheet — anyone who has the webhook URL and knows the secret
   can write to it, and anyone who has the URL *without* a secret configured can write to it
   regardless, so treat the URL itself as sensitive too.
4. **Deploy > New deployment**, type **Web app**, execute as **Me**, who has access **Anyone**
   (Apps Script requires "Anyone" for the plugin to POST to it without a Google login flow — this
   does not mean your Sheet's contents are public, only that the endpoint doesn't require a Google
   sign-in to receive requests). Click Deploy and authorize the permissions prompt.
5. Copy the deployment URL (ends in `/exec`).
6. In RuneLite's POH Tracker config: turn on **Enable webhook sync**, paste the URL into
   **Webhook URL**, and paste your secret (if you set one) into **Webhook shared secret**.

Each sync sends your full current state (not a diff), so the Sheet is fully rewritten every time —
nothing needs to be cleared manually. If you ever need to rotate the secret, generate a new random
one (e.g. `openssl rand -hex 32`) and update it in both places.

## Configuration reference

| Setting | Default | Notes |
|---|---|---|
| Enable CSV export | On | Local file writes only, no network. |
| Enable webhook sync | Off | Requires accepting the IP-exposure warning. |
| Webhook URL | *(empty)* | Your Apps Script deployment URL. |
| Webhook shared secret | *(empty)* | Optional; must match the Sheet's `SHARED_SECRET` script property if set. |

## Running from source / development

This plugin isn't (yet) on the Plugin Hub, so to use it you run it from source in a RuneLite
developer client:

```
git clone git@github.com:losergirltwink/osrs-poh-storage-plugin.git
cd osrs-poh-storage-plugin
./gradlew run
```

This launches a real RuneLite client with the plugin loaded. Log in with your account following
RuneLite's [Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts)
instructions if you use a Jagex account rather than a legacy RuneScape login.

See `AGENTS.md` for coding guidelines and `CLAUDE.md` for the current project state, known
findings, and open TODOs if you're contributing.

## License

BSD-2-Clause — see [`LICENSE`](LICENSE).
