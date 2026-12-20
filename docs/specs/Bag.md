# Bag — Wave 0, examples/bag/bag.bas

## Identity, entry and storage

Top-level `main()` (505) reads a prompted console and ignores command-line
arguments. It maintains a project title and ordered lists of areas, items
and triggers; no imports or shared globals. File references below are to
`examples/bag/bag.bas`. Area, item and trigger records (1–37) have the
same fields as in [GeneratedAdventure](GeneratedAdventure.md). Parameters
are values; routines return replacement lists/projects rather than changing
the caller's arguments. Choice 7 writes runnable gBASIC source; choice
9 writes an encoded project record to a path supplied on stdin.

The .bag text form is compact `encode` data: ordered title, areas, items,
triggers, with fields in constructor order. `examples/bag/sample.bag` is
an existing fixture. Load accepts the structure decoded by `decode`; it
does not explicitly validate IDs, topology, field shapes, or action names.
Numeric inputs use the gBASIC number modifier (zero is not special for
coercion); display/generation use its string conversion. There is no
locking, indexing of file records, or date calculation.

## Rules and branches

| Rule | Lines | Trigger and effect |
|---|---|---|
| BG1 | 39–110 | Area helper finds first matching exact ID or nothing. Direction helper handles N/S/E/W/up/down, otherwise 0. Exit replacement preserves all records except for matching ID and recognized direction. These helpers are not called by the menu. |
| BG2 | 112–170 | List choice prints a distinct empty-list line or traverses in order. Areas print ID/name, indented description and six slash-delimited exits; items print ID/name/location and indented description; triggers use one-based display position and print use item/area, action/direction, source and destination, then indented message. |
| BG3 | 172–187 | Add area prints new ID (count + 1), trims name and description, reads six numeric destinations in N/S/E/W/up/down order, appends and announces. |
| BG4 | 189–207 | Add item uses ID count + 1, trims name, room description, examine and use text, reads numeric starting ID, portable only if trimmed lowered answer is y or yes; append and announce. |
| BG5 | 209–223 | Add trigger prompts item ID, area ID, action, from-area ID, direction, destination, and message. Trim strings and lowercase action and direction without validation; append and announce. |
| BG6 | 225–249 | Write (truncate) engine text first, then append all engine functions. It mirrors GeneratedAdventure's execution; record constructors are compact. |
| BG7 | 250–325 | Append builder functions containing each ordered record, quoting every text field and emitting numbers/boolean as gBASIC tokens. Finish with quoted title and a play invocation. Choice 7 overwrites `examples/bag/generated_adventure.bas` relative to CWD, prints generated path and title on success. |
| BG8 | 327–358 | Prompt save filename; blank cancels. Otherwise encode whole project, write, print path on true or generic refusal on false; trapped write/encoding failure prints its message, clears and returns false. |
| BG9 | 360–397 | Prompt load filename; blank cancels with unsuccessful old project. Otherwise read then decode, copy four fields in order, report path and title with ok=true. Trapped error prints message and returns ok=false; caller does not adopt any partly filled result. |
| BG10 | 399–428 | Menu includes current title and choices 1–10. Demo adds Cellar/Garden/Tunnel with brass key and matching north-opening trigger, and changes title to The Lantern Room. |
| BG11 | 430–505 | Start empty under Untitled BAG Adventure; only trimmed case-folded y/yes loads demo. Repeatedly show menu, trim choice and dispatch 1–7, 9–10 as above; 8 prints goodbye and exits; anything else prints unknown choice. Save/load also have outer clear-and-continue traps; load adopts data only on ok. |

## Calls and errors

Source helpers and builtins only. No transport or processes are launched;
generated code is written, not executed. An uncaught generation failure
stops the program. The EOF value is nothing, not a blank line; the string
modifier refuses it. Save and load have the nested traps in BG8–BG11.

## Test seeds

| Rules | Input | Expected |
|---|---|---|
| BG2, BG10–BG11 | No demo; list each kind, enter an unknown choice, then 8 | Three empty-list messages, unknown choice, goodbye. |
| BG2–BG5 | No demo; add one area with all zero exits, one nonportable item in it and one trigger, then list | IDs start at one; all six exits print 0; action and direction lowercase; trigger shown with position 1. |
| BG6–BG7, BG10 | Yes to demo, generate into disposable CWD with examples/bag directory | File contains runnable engine plus demo seed and announcement includes exact relative path and title. |
| BG8–BG9 | Load checked-in sample; save to writable scratch path; cancel a save; load missing file | Encoded project preserves sample's fields and ordering; cancel message; failed load keeps sample title. |

Unused area helper chain BG1 does not alter gameplay or generation.
