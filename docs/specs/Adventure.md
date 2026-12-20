# Adventure — Wave 0, examples/adventure/adventure.bas

## Identity, entry, and data

The top-level call to `play()` (380) starts an independent console session,
ignores command-line arguments, and takes one text command per prompted line.
There are no imported libraries, files, external commands, or persistent globals.
Source line references below are to `examples/adventure/adventure.bas`.

Ordered rooms (1–12, 284–294) contain name, lit and dark descriptions, four
named exits (empty string means absent), and whether descriptions require light.
Cellar → north hall; hall → N library, S cellar, E kitchen, W garden;
library → S hall, E study; kitchen → W hall; garden → N tunnel, E hall;
study → W library; tunnel → S garden. Only library and study require light.
Items (14–22, 296–302) contain name, location, room description, reading text,
and light flag: lamp in cellar; brass key in kitchen; note in study. Only the
note requires light and has reading text. Carried items have location
`inventory` and names also appear in the insertion-ordered inventory.
No numeric computation or date conversion is involved.

## Rules and branches

| Rule | Lines | Condition and observable effect |
|---|---|---|
| AD1 | 24–67 | First room/item match by exact name; absent search yields nothing. Inventory membership controls light through the literal name lamp. Destination lookup is a dynamic record key, so `go name` stays in the current room, and `go description`/ `go needs_light` can move to a value with no room. An unknown property becomes an empty destination. Update every item of a given name and return the resulting array. `item_is_here` separately tests a first-match location but has no caller. |
| AD2 | 68–97, 316–326 | Prompt `>` without a newline; trim and lowercase, skip empty line, split on whitespace, use first word as verb and join all remaining words with one space as noun. Noun `key` becomes `brass key`. Only the four cardinal verbs and `go` with a nonempty noun set direction. |
| AD3 | 99–111, 330–339 | Help prints command usage; inventory prints either `You are carrying nothing.` or the ordered comma-space-joined names after `You are carrying: `. Look redisplays the current room. |
| AD4 | 113–152 | Absent room prints `You are nowhere.`; if dark without lamp, print only its dark description. Otherwise print the lit description; in garden append open/locked gate status; then print each item at that location that does not need absent light. The assignment to `nothing_to_show` has no reader. |
| AD5 | 154–188, 343–347 | Take: absent name → `You cannot take that.`; wrong location → `You do not see a ITEM here.`; a present dark item without lamp → `It is too dark to find the ITEM.`. Otherwise append inventory, relocate item, print `Taken.`; each path returns items and inventory. |
| AD6 | 190–207, 348–352 | Drop: absent name in inventory → `You are not carrying that.`; otherwise remove first inventory match, relocate to current room, print `Dropped.`, return items and inventory. |
| AD7 | 209–234, 340–342 | Read: missing item or empty text → `There is nothing useful to read.`; existing item must be here or carried, otherwise the same visibility message as take. Existing available dark item without lamp → `It is too dark to read here.`; otherwise print its text. |
| AD8 | 236–282, 359–367 | Absent room / no exit ordinarily prints `You cannot go that way.`; any missing exit in tunnel instead prints `The collapsed tunnel blocks the way.`. Locked garden north without key prints `The iron gate is locked.`; with key announces `The brass key turns. The gate opens.` and permanently unlocks the gate. On success move and describe destination, even when moving in darkness. |
| AD9 | 304–315, 327–329, 353–378 | Start in cellar with no possessions and gate locked; print title, blank line and initial description. Quit prints `Goodbye.` and ends the loop; unknown command prints `I do not understand that command.`. |

## External calls and error propagation

`input` returning nothing at EOF is distinct from a blank string. The string
trim modifier rejects it; there is no error trap. All display lines use
`print`; there is no command echo in a piped session.

## Test seeds

| Rules | Input | Expected |
|---|---|---|
| AD1–AD9 | Replay stdin defined by `tests/run_examples.sh:536` | Byte-for-byte `examples/adventure/adventure.out`. |
| AD2, AD4–AD9 | `  NORTH `, `north`, `east`, `take note`, `read note`, `read lamp`, `drop note`, `take absent`, `go`, `quit` | Hall, dark library and study; separate dark take/read refusals, missing-room-item read refusal, drop refusal, nonexistent item refusal, unknown command, goodbye. |
| AD8 | `north`, `west`, `north`, `east`, `east`, `take key`, `west`, `west`, `north`, `north`, `south`, `quit` | First gate refuses; after key it opens, tunnel north is collapsed, returning shows the gate open. |
| AD2 | Empty stdin | Initial display and one prompt, then trim refusal. |

No unresolved dynamic calls; helper `item_is_here` is unused.
