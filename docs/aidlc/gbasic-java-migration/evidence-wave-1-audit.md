# Evidence: gbasic-java-migration — Wave 1 independent parity audit

## Summary and traceability

This change adds only the Wave 1 independent parity audit report, `docs/audit/wave-1.md`, and this evidence file. No production code, test, BASIC source or golden changes. First pass: `56c99d41`, the PR #46 merge. Re-audit after remediation: `dc9f5fde`, the tip of `devin/1797735878-java-migration`, which contains `56c99d41` (PR #46, Stats sources) and was merged into this branch normally as `2cbbce3d`. Fourth re-audit at `48b7d0f3` (merged as `9b35599b`): PASS WITH GAPS. F1–F6 and F9–F13 are resolved, and F7, F8 and F11 are accepted and documented. The shared `GbNumber.pow` change matches native in 51 direct cases and regresses nothing. The gaps are one untested live-provider path and 12 suite-only libraries. Wave 0 comparison base: `0d3206c3`. Branch `devin/1797749273-wave-1-audit`. Risk: low (documentation only).

## Verification

| Check | Observed result |
|---|---|
| Build and tests | `cd java && mvn -B verify` at `48b7d0f3`: 1128 tests, 0 failures, 0 errors, 0 skipped. Native `make -j8` succeeded (`1.0.0-rc1+9b35599b`). |
| Parity evidence | See `docs/audit/wave-1.md`. It covers all 60 Wave 1 executables (native vs Java, stdout/stderr/exit), the 58 goldens, the 4 `persist_store_test` modes, the F1–F13 re-verification and the shared `GbNumber.pow` probe, the 12 refusal subprocesses with exit codes, and the new Finance and Fake probes, with every repro inlined. |
| Coverage | Not applicable: no code changed. |
| Data handling | `scan_diff.py --base origin/devin/1797735878-java-migration` reports 10 "card number" hits, all false positives. They are Luhn-valid digit runs in numeric results and limits, not card numbers: the native rate `0.005000019116536995` (this file's line 14 and `docs/audit/wave-1.md` lines 59 and 68), the `nper` result `149.99999999999753` (this file's line 14 and the report's line 102), `9223372036854775807` / `-9223372036854775807` (int64 limits, report line 317), and a Fake `lognormal` value (report line 319). The report quotes only synthetic data: repository fixtures, probe inputs and generated `fake` values. |
| Security | Not applicable: documentation only. `snyk`, `semgrep` and `gitleaks` CLIs are not installed. A manual diff review found no secrets, URLs with credentials or personal data. |
| Design/accessibility | Not applicable: no UI. |

## Risk and rollback

The change is documentation only. To roll back, revert the commit.

## AI disclosure

Devin (AI) wrote this audit as an independent auditor. It did not write the migration code. Human review is required before merge.
