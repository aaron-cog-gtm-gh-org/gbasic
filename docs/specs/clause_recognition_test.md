# clause_recognition_test

## 1. Identity & Role

`examples/clause_recognition_test.bas` · Wave 1 · CLI parser-regression demonstration, with `examples/libs/clause_probe.bas` loaded at 45.

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

The file reference at 141 is constructed and queried for its name only; no file is opened or changed.

## 4. Precision, Date & Quirk Notes

All arithmetic is integral. Comparisons and string concatenation render booleans lowercase. Parenthesized expressions are translated as expressions, not by implementing a Java parser.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/clause_recognition_test.bas:23–42` | On local call | caseless compares lowercased operands; wrap compares left+a+b to right; same_file returns record regardless of its one argument; ret_compare tests a-b>0; two_args returns its second argument. | Values feed the conditional/output sites below. |
| R02 | `examples/clause_recognition_test.bas:47–62` | a=5, b=2 | Print class A heading; if a-b>0 print if line; initialize n=0 and loop only if a-b>99. | if and while ok; loop body not executed for fixture. |
| R03 | `examples/clause_recognition_test.bas:64–85` | Always | Use a-b>0 after return, print, assignment, concatenation, argument comma and opening parenthesis. | true at each site, with exact labels from source. |
| R04 | `examples/clause_recognition_test.bas:95–97` | a>0 | Print bare ident line. | bare ident   ok. |
| R05 | `examples/clause_recognition_test.bas:99–117` | Each result equals record | Call ClauseProbe.kind(1), function-valued holder.m(1), then same_file(1). | Class B heading and qualified/method/same file ok lines. |
| R06 | `examples/clause_recognition_test.bas:119–134` | Each result equals record | Call the source's qualified kind at all three sites (despite their labels); pass 1, q and the return of one(1). | All three unqual labels print ok. |
| R07 | `examples/clause_recognition_test.bas:139–153` | Always | Print heading; produce file reference and test name type; trim hi; split a,b,c by comma and one LF two by LF. | true, [hi], 3, 2 under source labels. |
| R08 | `examples/clause_recognition_test.bas:155–163` | Caseless name equals joe barnes; then always | Print compare ok; replace zero-based array element 0 with trimmed "  x  ". | compare ok and index target ok=[x]. |
| R09 | `examples/clause_recognition_test.bas:165–180` | Each wrapped value equals comparison rhs | Append L and T, L,R and T, A\"B and T, respectively, to x. | Heading and three lens ok lines; comma and quote remain literal. |

## 6. External Calls & Error Propagation

Only external calls are ClauseProbe.kind/one; local helpers occur at 23–42. No runtime error traps.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | On local call; literals in rule | Values feed the conditional/output sites below. |
| V02 | R02 | a=5, b=2; literals in rule | if and while ok; loop body not executed for fixture. |
| V03 | R03 | Always; literals in rule | true at each site, with exact labels from source. |
| V04 | R04 | a>0; literals in rule | bare ident   ok. |
| V05 | R05 | Each result equals record; literals in rule | Class B heading and qualified/method/same file ok lines. |
| V06 | R06 | Each result equals record; literals in rule | All three unqual labels print ok. |
| V07 | R07 | Always; literals in rule | true, [hi], 3, 2 under source labels. |
| V08 | R08 | Caseless name equals joe barnes; then always; literals in rule | compare ok and index target ok=[x]. |
| V09 | R09 | Each wrapped value equals comparison rhs; literals in rule | Heading and three lens ok lines; comma and quote remain literal. |

## 8. Open Questions, Dead Code & Risks

86–90 and 135–137 describe separate negative parser fixtures, not exercised by this entry point. The exact rendering is in `examples/clause_recognition_test.out`.
