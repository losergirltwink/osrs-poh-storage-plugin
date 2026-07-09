@AGENTS.md

# POH Tracker — Project State & Findings

Repo: git@github.com:losergirltwink/osrs-poh-storage-plugin.git (branch `main`).
Package: `com.losergirltwink.pohtracker`. Config group: `poh-tracker`.

Goal: read-only tracking of Player-Owned House storage (STASH units + Costume Room), exportable
locally as CSV (on by default) and optionally synced to a Google Sheet via webhook (opt-in). Built
for a group ironman team's need for visibility into the group's "banker" account's POH storage,
but nothing about it is GIM-specific -- works the same for any account. Deliberately independent
from christoabrown/group-ironmen-tracker (which doesn't cover POH).

## STASH units (`stash/StashUnitTracker.java`)

- Built status comes from `net.runelite.api.ScriptID.WATSON_STASH_UNIT_CHECK` (1479),
  called **per unit** (not one bitpacked call for all units): `client.runScript(WATSON_STASH_UNIT_CHECK,
  objectId, 0, 0, 0)`, then read `client.getIntStack()[0] == 1`. Looped over all 119 units on
  login and after the "You build a STASH unit." chat message, deferred to the next game tick.
- Reuses `net.runelite.client.plugins.cluescrolls.clues.emote.STASHUnit` (the 119-unit enum
  RuneLite's own Clue Scroll plugin uses) rather than a hand-copied list, since Jagex adds new
  STASH units periodically and a hand-copied list would silently drift stale. Tradeoff: couples
  us to an internal (not a published-stable API) class in another bundled plugin — if RuneLite
  ever refactors/removes it, this breaks at compile time, not silently at runtime.
- **Not implemented**: filled status. The script only reliably reports built state. Filled status
  needs parsing Watson's noticeboard widget, and the group ID an older reference plugin used (493)
  is unconfirmed against the current client — needs live verification with the Widget Inspector
  before implementing.
- Live-tested and confirmed correct (6/119 built, matched the account's real state).

## Costume Room (`costumeroom/CostumeRoomTracker.java`, `CostumeRoomContainer.java`)

- All six containers (Treasure Chest, Armour Case, Magic Wardrobe, Cape Rack, Fancy Dress Box,
  Toy Box) open the **same shared widget interface**: `InterfaceID.PohCostumes` (group 675) /
  `PohCostumesSide` (group 674). The client only differs in which container's contents to show
  based on which piece of furniture was clicked — there's no widget-side signal for "which
  container is this," so we track it ourselves: `onMenuOptionClicked` matches the clicked game
  object's ID (from `ObjectID.POH_COS_ROOM_*` gameval constants, one set per container, mapped via
  `OBJECT_ID_TO_CONTAINER`) and remembers it as `pendingContainer` until the next matching widget
  load consumes it.
- Item slots live in `InterfaceID.PohCostumes.ITEMS`'s **dynamic children** — NOT
  `ITEMS_CONTAINER` (which turned out to hold only 2 non-item decoration children). Confirmed by
  dumping static/dynamic/nested children of both against a real chest with known contents.
- The widget renders a slot for **every item the container could ever hold**, not just what's
  stored — unowned slots share the same `itemId` as owned ones but are greyed out via
  `getOpacity()` (0 = owned/fully rendered, ~140 = unowned placeholder). Filtering on `itemId > 0`
  alone overcounts massively (one test returned 141 vs. an actual ~24); the fix is
  `itemId > 0 && opacity == 0`.
- `ATTRIBUTION_WINDOW_TICKS = 15`: opening a container plays a multi-second animation before the
  browsing widget actually loads, so a tight 1-tick window (the original assumption) dropped
  every real attempt. 15 ticks (~9s) comfortably covers the observed 3-5s delay.
- Live-tested and confirmed correct for all six: Treasure Chest 24, Armour Case 41, Magic
  Wardrobe 22, Cape Rack 1, Fancy Dress Box 22, Toy Box 127.

## CSV export (`csv/CsvExportManager.java`)

- Added as a dependency-free alternative/complement to the webhook, since it needs no external
  service at all -- just local file I/O, so no opt-in warning is required (only 3rd-party-server
  toggles need one).
- `PohTrackerConfig.csvExportEnabled()` defaults to **true** (local-only, no privacy/consent
  concern). Writes `stash-units.csv` and `costume-room.csv` to `RuneLite.RUNELITE_DIR/poh-tracker/`
  every time the trackers report a change, same trigger point as the webhook sync
  (`PohTrackerPlugin.onGameTick`).
- Disk writes happen on a dedicated single-thread `ExecutorService`, never the client thread;
  `shutdown()` calls `shutdownNow()` from `PohTrackerPlugin.shutDown()`.
- Live-tested: confirmed correct item names and counts written for Treasure Chest (24) matching
  the account's known contents.

## Webhook sync (`webhook/`)

- `PohTrackerConfig.webhookEnabled()` is off by default with the required 3rd-party-server
  warning; `webhookUrl()` and optional `webhookSecret()` (sent in the payload so the receiving
  script can reject unauthenticated requests -- the webhook URL itself has no auth).
- `WebhookSyncManager.sync()` builds a `PohSyncPayload` (player name, timestamp, secret, STASH
  built-status map, costume room item-name map -- item names resolved via `ItemManager` at
  payload-build time, not stored as names in the trackers themselves) and POSTs it via
  `OkHttpClient.enqueue()` only when the serialized JSON differs from the last payload sent. In
  practice this dedup rarely triggers since the payload always includes a fresh timestamp.
- `google-apps-script/Code.gs` is the receiver: clears and rewrites the `STASH Units` /
  `Costume Room` sheets in full on every sync (simple and correct since the plugin always sends
  full current state, not a diff), and checks the shared secret against a Script Property if one
  is configured.
- **Apps Script always returns HTTP 200**, even for its own application-level errors (e.g.
  `{"status":"error","message":"invalid secret"}`) -- checking only the HTTP status code is not
  enough to detect a rejected sync. `onResponse` logs the full response body at debug level (not
  just a success/failure boolean) specifically so this class of silent failure is visible in the
  client log.
- **Live-tested end-to-end and confirmed working** against a real Google Sheet + Apps Script Web
  App deployment: all six Costume Room containers and STASH built-status resynced successfully
  (`{"status":"ok"}`), matching the same known-good counts as the local CSV/live-account tests.
- Current test deployment intentionally runs with **no shared secret enforced** (Script Property
  left unset) -- user's explicit choice for now, acceptable for a small private group sharing an
  unlisted `/exec` URL. Revisit before wider distribution.

## Known open items / flags

- STASH filled-status and the Watson noticeboard widget group ID (see above).
- No Plugin Hub icon.png yet -- needed before actual Hub submission, not before local testing.
- "No exposing player information over HTTP" (Jagex/Hub restriction) reads like it could cover
  this whole feature; resolved by precedent (DinkPlugin and other opt-in, self-reported,
  own-account-only webhook plugins are accepted) rather than certainty -- worth a final check
  against current Hub review policy before submitting.
- Webhook shared-secret is currently unenforced (see above) -- fine for now, but if the sheet is
  ever shared more widely, set `SHARED_SECRET` in Apps Script Script Properties and match it in
  the plugin's "Webhook shared secret" config field.
- **Multi-player support is not implemented and will actively break today.** `Code.gs`'s
  `writeStashSheet`/`writeCostumeRoomSheet` unconditionally `sheet.clear()` the *entire* sheet and
  rewrite it from the single incoming payload -- if two different group members' plugin instances
  sync to the same Sheet, each sync wipes out the other player's rows. Since the actual use case is
  a group (not a solo player), this needs fixing before more than one person points their plugin at
  the same Sheet: either key rows by `payload.player` and only clear/replace that player's rows
  (leaving others intact), or write each player to their own tab.
- **Spreadsheet format/usability needs work for the "group storage" use case.** Right now the
  Costume Room sheet is a flat, unfiltered item-name dump with no way to distinguish "worth
  tracking for the group" from noise. Known gaps to address:
  - No filtering of holiday/event items or untradeables -- for a "pure GIM group storage" view
    (i.e. what's actually usable/tradeable within the group), there should be a config option to
    exclude these rather than listing every stored item indiscriminately.
  - No indication of item quantity, only presence (matters for stackables if any end up in scope).
  - No sorting/grouping, frozen header row, or column widths set by the receiver script -- the
    sheet is currently just whatever `appendRow`/`setValues` happens to produce.
  - No distinction in the sheet between "last synced at X" (global) vs. "this specific item/unit
    hasn't changed since Y" -- every row currently gets the same sync timestamp, which makes it
    hard to tell what's stale vs. freshly changed at a glance.

## Dev/testing workflow notes

- `./gradlew run` launches a real dev-mode RuneLite client with this plugin loaded from source.
- This environment is WSL2: the official Windows RuneLite launcher and this WSL dev client use
  **separate** `.runelite` profile directories. To log in with a Jagex account here: on Windows,
  run `RuneLite (configure)`, add `--insecure-write-credentials` to Client arguments, log in
  normally via the launcher (writes `credentials.properties` into the Windows `.runelite`), then
  copy that file into the WSL side's `~/.runelite/credentials.properties` (chmod 600) before
  running `./gradlew run` here.
