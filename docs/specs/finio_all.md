# finio_all

## 1. Identity & Role

- **Source:** [`stdlib/finio_all.bas`](../../stdlib/finio_all.bas) (lines 1–55)
- **Target Java class:** `org.gbasic.migration.stdlib.FinioAll`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`)
- **Domain:** Single canonical registry list of all built-in `finio` format adapters (`nacha`, `camt053`, `bai2`, `ofx`, `pain001`), preventing call-site drift.
- **Callers:** `tests/run_finio_registry.sh`, `tests/finio/registry_test.bas`, downstream archive sweep / watch programs.
- **Callees:** `stdlib/finio.bas` (`finio.registry`), `stdlib/finio_nacha.bas`, `stdlib/finio_camt.bas`, `stdlib/finio_bai2.bas`, `stdlib/finio_ofx.bas`, `stdlib/finio_pain001.bas` → `Finio`, `FinioNacha`, `FinioCamt`, `FinioBai2`, `FinioOfx`, `FinioPain001`.

## 2. Entry Contract

Exported library functions:
1. `adapters()` (`35–41`) → `List<Finio.Adapter>` of all 5 adapters in exact canonical order.
2. `registry()` (`43–45`) → `Finio.Registry` constructed by `Finio.registry(adapters())`.
3. `ids()` (`48–54`) → `List<String>` of adapter `id` values in the exact order returned by `adapters()`.

No parameters, no mutable shared state, no side effects.

## 3. Files, Keys & Record Layouts

No files or I/O. Returns fresh lists / `Finio.Registry` wrapping the 5 `Finio.Adapter` instances:
1. `FinioNacha.adapter()` (`id = "aba.nacha"`)
2. `FinioCamt.adapter()` (`id = "iso20022.camt053"`)
3. `FinioBai2.adapter()` (`id = "bai2"`)
4. `FinioOfx.adapter()` (`id = "ofx"`)
5. `FinioPain001.adapter()` (`id = "iso20022.pain001"`)

## 4. Precision, Date & Quirk Notes

- **Canonical adapter order (`36–40`):** `aba.nacha`, `iso20022.camt053`, `bai2`, `ofx`, `iso20022.pain001`. Order must be preserved because `Finio.identify` and `FinioRegistry.all` iterate in list order.
- Each call to `adapters()` returns a fresh list (copy semantics) so caller mutations cannot corrupt subsequent calls.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `FA-R01` | `35–41` | `adapters()` | Returns `[FinioNacha.adapter(), FinioCamt.adapter(), FinioBai2.adapter(), FinioOfx.adapter(), FinioPain001.adapter()]`. | 5-element `List<Finio.Adapter>` in exact order. |
| `FA-R02` | `43–45` | `registry()` | Returns `Finio.registry(adapters())`. | `Finio.Registry` registering all 5 adapters. |
| `FA-R03` | `48–54` | `ids()` | Iterates `adapters()`, collects `a.id()` into `out`. | `["aba.nacha", "iso20022.camt053", "bai2", "ofx", "iso20022.pain001"]`. |

## 6. External Calls & Error Propagation

- Delegates to `FinioNacha.adapter()`, `FinioCamt.adapter()`, `FinioBai2.adapter()`, `FinioOfx.adapter()`, `FinioPain001.adapter()`, and `Finio.registry(List)`.
- No local error branches; any upstream error propagates unchanged.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `FA-V01` | `FA-R01`, `FA-R03` | Call `FinioAll.adapters()` and `FinioAll.ids()`. | 5 adapters; `ids()` equals `["aba.nacha", "iso20022.camt053", "bai2", "ofx", "iso20022.pain001"]`, matching native `./gbasic` caller. |
| `FA-V02` | `FA-R02` | Call `FinioAll.registry()` and lookup each adapter ID via `Finio.findAdapter`, plus `FinioRegistry.all(FinioAll.adapters())`. | All 5 adapters resolvable; `FinioRegistry.all` returns 10 entries across 6 families matching `tests/run_finio_registry.sh`. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–24`, `47` are comments. No dead code, no open questions.
