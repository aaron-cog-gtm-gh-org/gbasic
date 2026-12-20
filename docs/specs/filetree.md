# filetree — wave 0

## Identity, entry contract and records

Source: `stdlib/filetree.bas:4-32`. Headless directory browser model; an example caller is `examples/filetree_test.bas:9-27`. No module loads or globals. `scan(path, expanded)` takes a directory spelling and an array of open path strings; `flatten(nodes)`, `visible_count(nodes)`, and `dump(nodes)` take node arrays. Arguments are read-only and results are values. Node fields in order: name, path, kind (`dir` or `file`), expanded (boolean), children (array). Row fields in order: name, path, kind, depth (exact integer), expanded. Filesystem entries are read, never changed; neither timestamps nor file contents are read.

## Exact rules

| Rule | Source | Trigger and outcome |
|---|---|---|
| F1 | stdlib/filetree.bas:45-65 | Make a directory reference (interior NUL raises before the handler) and call `list`; on a listing error clear it and use no entries. Only type `folder` goes in the folder bucket; every other listed name goes in the file bucket. Sort each bucket by name, case-sensitive. File status follows links when determining directory type; dangling links remain listed as nonfolders. |
| F2 | stdlib/filetree.bas:66-88 | Emit folders first. Construct each path by literal `dir_path + "/" + name`, preserving original spelling. Recurse only on exact membership in expanded, otherwise children are empty; folder remains expanded even if its listing returns nothing. Emit files second with false and empty children regardless of membership. Each scan rereads the directory. |
| F3 | stdlib/filetree.bas:95-109 | Starting at depth zero, append a row before children and recurse at depth + 1 only for an expanded dir. Empty input or empty children add nothing. |
| F4 | stdlib/filetree.bas:112-115 | Count flattened rows, including empty and collapsed folders themselves. |
| F5 | stdlib/filetree.bas:119-140 | Two spaces per depth, then `v ` for expanded dir, `> ` for collapsed dir, otherwise two spaces. Newline joins rows, with no final newline; empty tree yields empty text. |

## Test vectors and risks

| Vector | Rules | Input | Expected |
|---|---|---|---|
| F-A | F1–F5 | `Z/`, `a/`, `A.txt`, `z.txt`; `a/k`; first collapsed then expand `a` | Directories precede files and sort separately; expansion reveals only `k`, at depth 1. |
| F-B | F1–F5 | Missing root, a regular file as root, and empty root | No nodes, zero rows, empty dump. |
| F-C | F1–F3 | Directory symlink and dangling link; trailing separator; create/remove files between scans | The directory link is a folder; dangling link is a file; path spelling keeps doubled slash; modifications appear only on the next scan. |

The older comment at stdlib/filetree.bas:21-24 describes the former builtin; the current library itself catches the listing error (lines 37-55).
