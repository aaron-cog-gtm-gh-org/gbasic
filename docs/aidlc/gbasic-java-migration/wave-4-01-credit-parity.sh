#!/usr/bin/env bash
set -eu

root="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
scratch="$(realpath "${1:?provide an existing scratch directory outside the checkout}")"
case "$scratch/" in "$root/"*) echo "scratch must be outside the checkout" >&2; exit 2;; esac
test -d "$scratch"
classes="$root/java/target/classes"
pkg=org.gbasic.migration.examples.credit_cookbook
work="$(mktemp -d "$scratch/standalone.XXXXXXXX")"
cd "$root"

compare() {
    local stem="$1" cls="$2" tz="$3" native_status=0 java_status=0
    local name="$work/$stem.${tz//\//_}" source="examples/credit_cookbook/$stem.bas"
    TZ="$tz" GBASIC_PATH=stdlib ./gbasic "$source" </dev/null \
        > "$name.native.stdout" 2> "$name.native.stderr" || native_status=$?
    (
        cd "$work"
        TZ="$tz" env -u JDK_JAVA_OPTIONS java -cp "$classes" "$pkg.$cls" </dev/null
    ) > "$name.java.stdout" 2> "$name.java.stderr" || java_status=$?
    printf '%s\n' "$native_status" > "$name.native.status"
    printf '%s\n' "$java_status" > "$name.java.status"
    for channel in stdout stderr status; do
        diff -u "$name.native.$channel" "$name.java.$channel"
    done
    diff -u "${source%.bas}.out" "$name.native.stdout"
    diff -u /dev/null "$name.native.stderr"
    test "$native_status" -eq 0
    printf '%s %s: stdout/stderr/status match (%s/%s)\n' "$stem" "$tz" "$native_status" "$java_status"
}

compare 01_the_status_table Example01TheStatusTable UTC
compare 02_delinquency Example02Delinquency UTC
compare 02_delinquency Example02Delinquency America/New_York
compare 02_delinquency Example02Delinquency Asia/Kolkata
compare 03_migration Example03Migration UTC
compare 04_roll_rates Example04RollRates UTC
compare 05_vintage Example05Vintage UTC
compare 06_losses Example06Losses UTC
printf 'Separate parity captures: %s\n' "$work"
