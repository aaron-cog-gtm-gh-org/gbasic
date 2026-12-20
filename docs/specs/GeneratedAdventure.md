# GeneratedAdventure — Wave 0, examples/bag/generated_adventure.bas

## Identity, entry and storage

Top-level call at 324 supplies the title and three ordered lists (304–322)
to the interactive engine (159–302); no command-line arguments or files.
Bag emits the equivalent engine and builders. References are to
`examples/bag/generated_adventure.bas`. The engine takes a string and three
read-only lists (working lists are replaced, not written back to callers).
Ordered records: area (1–3) has numeric id, name, description, six numeric
exits N/S/E/W/up/down; zero means no exit. Item (5–7) has numeric id, name,
description, numeric location, boolean portable, examine text and use text.
Trigger (9–11) contains numeric item and area IDs, action text, source area ID,
direction text, destination ID and message. No date or precision rules.

## Rules and branches

| Rule | Lines | Trigger and effect |
|---|---|---|
| GA1 | 13–39 | Scan by exact area ID or item name, returning first zero-based index, or nothing. Carrying means numeric ID found in inventory. |
| GA2 | 41–115 | Resolve six exact direction names, otherwise zero; rebuild all matching area IDs with just the specified direction changed, or all matching item IDs with a new location. No change for unrecognized direction or absent ID. |
| GA3 | 117–157 | Missing area prints `You are nowhere.`. Otherwise print area name, description and descriptions of items here in list order. Empty inventory has its own message; otherwise for each carried ID, append every matching item name in item order and join with comma-space. |
| GA4 | 159–199 | Start at ID 1 with empty inventory; print title, blank, description; prompt `>`, trim and lowercase, split and skip no-word lines. Noun takes at most words 2 and 3, without aliases. `go` uses noun as direction; cardinal or vertical verbs use themselves. Help, look and inventory are handled. |
| GA5 | 200–232 | Take a known portable item at current location; append its ID, set matching item locations to -1, print `Taken.`; any failure prints `You cannot take that.`. Drop a carried recognized ID; remove first inventory match, set location to current room, print `Dropped.`; failure prints `You are not carrying that.`. |
| GA6 | 233–250 | Examine: unknown or visible item with empty examine text prints `You see nothing special.`. A known item not here or carried prints `You do not see that here.`; available nonempty examine text prints verbatim. |
| GA7 | 251–281 | Use: unknown → `You cannot use that.`; not carried → `You are not carrying that.`. Otherwise apply every trigger matching item ID and current area in original order, printing each message. Action is not consulted; destination zero closes. If no match prints item use text, or `Nothing happens.` if empty. |
| GA8 | 282–302 | Any nonempty direction resolves active area's exit. Zero prints `You cannot go that way.`; otherwise change area and describe. Quit prints `Goodbye.`; any remaining unhandled command prints `I do not understand that command.`. |
| GA9 | 304–324 | Seed Cellar (1) north to Garden (2), Garden south to Cellar, Tunnel (3) south to Garden. Brass key is portable at Cellar. Using it in Garden sets Garden north to Tunnel, with message `The key turns. The gate opens.`. |

## External calls and errors

Only builtins; no imports or traps. End of stdin is nothing and the trim
modifier rejects it. If a project points to a nonexistent area, the next
description says nowhere; a subsequent move indexes with the missing area
lookup's nothing rather than treating it as a closed exit.

## Test seeds

| Rules | Input | Expected |
|---|---|---|
| GA1–GA9 | `take key; examine brass key; use brass key; take brass key; use brass key; north; north; use brass key extra; north; inventory; drop brass key; drop brass key; quit` (semicolons are newlines) | Unknown alias rejected; examine text; not carried; taken; nothing happens in Cellar; Garden; closed gate; two-word noun matches and opens gate; Tunnel; inventory names key; drop succeeds then refuses; goodbye. |
| GA2, GA3, GA6–GA8 | Inject two matching triggers with destination 3 then 0; attempt exit after using | Both messages print; last matching trigger wins and direction is closed. |

No dead branches in play for arbitrary projects; the bundled project cannot
exercise immovable items or nonempty fallback use text.
