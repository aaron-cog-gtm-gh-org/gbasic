# Evidence: gbasic-java-migration — Wave 1 independent parity audit

## Summary and traceability

This change adds only the Wave 1 independent parity audit report, `docs/audit/wave-1.md`. No production code, test, BASIC source or golden changes. Audited revision: `56c99d41`, the tip of `devin/1797735878-java-migration`, which contains `2d508baa` and PR #46. Wave 0 comparison base: `0d3206c3`. Branch `devin/1797749273-wave-1-audit`. Risk: low (documentation only).

## Verification

| Check | Observed result |
|---|---|
| Build and tests | `cd java && mvn -B verify`: 1114 tests, 0 failures, 0 errors, 0 skipped. Native `make -j8` succeeded (`1.0.0-rc1+56c99d41`). |
| Parity evidence | See `docs/audit/wave-1.md`. It covers all 60 Wave 1 executables (native vs Java, stdout/stderr/exit), the 58 goldens, and the disposable library probes, with every repro inlined. |
| Coverage | Not applicable: no code changed. |
| Data handling | `scan_diff.py` on this branch: see below. The report quotes only synthetic data: repository fixtures and generated `fake` values in the 555-01xx phone range. |
| Security | Not applicable: documentation only. `snyk`, `semgrep` and `gitleaks` CLIs are not installed. A manual diff review found no secrets, URLs with credentials or personal data. |
| Design/accessibility | Not applicable: no UI. |

## Risk and rollback

The change is documentation only. To roll back, revert the commit.

## AI disclosure

Devin (AI) wrote this audit as an independent auditor. It did not write the migration code. Human review is required before merge.
