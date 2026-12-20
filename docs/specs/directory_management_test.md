# directory_management_test

## Identity & role
Wave 0, `examples/directory_management_test.gb` → `org.gbasic.migration.examples.DirectoryManagementTest`. Standalone exercise of string vs directory-reference forms, no callers or imports.

## Entry contract
No arguments or global inputs. Working-directory-relative paths; normal exit 0, uncaught I/O errors exit nonzero.

## Files, keys & record layouts
No record I/O. `examples` must exist; targets only its child `phase2_directory_management_test`.

## Precision, date & quirks
Bare `make_dir` does not create missing parents or accept an existing directory. `delete` on a directory is nonrecursive. Boolean prints are lowercase followed by LF.

## Exhaustive business rules & branches
| Rule | Source | Trigger | Operation | Observable |
|---|---|---|---|---|
| DM-R01 | examples/directory_management_test.gb:1–4 | Entry | Bind path string and directory reference; create via string | Prints `true`; existing target or absent parent raises instead |
| DM-R02 | examples/directory_management_test.gb:5 | First create succeeds | Delete via directory reference | Prints `true`, target absent |
| DM-R03 | examples/directory_management_test.gb:6–7 | First delete succeeds | Create via reference, delete via string | Prints `true` twice, target absent |

## External calls & error propagation
`make_dir`, `delete`, and `print`; no catch or retry. An I/O refusal is located at the failed call (file operation 1004), and the failed call is not printed.

## Test-vector seed table
| Vector | Rules | Seed | Expected |
|---|---|---|---|
| DM-V01 | R01–R03 | Parent exists, child absent | Tracked golden (four `true` lines) and no child |
| DM-V02 | R01 | Child exists with sentinel inside | No stdout; line 4 create error, sentinel survives |
| DM-V03 | R01 | No parent | No stdout; line 4 create error, no parents created |

## Open questions, dead code & risks
No dead code. External changes between calls can cause a failure with partial stdout; no rollback is declared.
