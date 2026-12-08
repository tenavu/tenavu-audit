#!/usr/bin/env bash
# Keeps this repository's copies of tenavu-contract files equal to one pinned commit.
#
# Why: the vectors and schemas the tests run must be the contract's own, and the build must not
# need the network.
#
# Usage: scripts/contract-files.sh check  <tenavu-contract checkout>   compare the copies
#        scripts/contract-files.sh update <tenavu-contract checkout>   copy again and rewrite checksums
# The commit is the line in src/test/resources/contract/commit. Fails when a copy differs or
# when the commit is unknown.
set -euo pipefail

mode=${1:-}
contract=${2:-}
[[ ($mode == check || $mode == update) && -d $contract ]] || {
  echo "usage: $0 check|update <tenavu-contract checkout>" >&2
  exit 2
}

cd "$(dirname "$0")/.."
pinned=src/test/resources/contract
commit=$(tr -d '[:space:]' < "$pinned/commit")
git -C "$contract" cat-file -e "$commit^{commit}"

# "<contract path> <copy>": the event's schema and the vectors this connector's tests run.
files=$(
  for path in schemas/log-event.schema.json vectors/vectors.schema.json \
    vectors/masking/floor.json vectors/masking/attributes.json \
    vectors/trace-points/fields.json; do
    echo "$path $pinned/$path"
  done
)

status=0
while read -r path copy; do
  if [[ $mode == update ]]; then
    mkdir -p "$(dirname "$copy")"
    git -C "$contract" show "$commit:$path" > "$copy"
  elif ! git -C "$contract" show "$commit:$path" | cmp -s - "$copy"; then
    echo "differs from $commit: $copy" >&2
    status=1
  fi
done <<< "$files"

# The checksums, so a copy cannot be edited or dropped unnoticed.
sums=$(while read -r _ copy; do [[ -f $copy ]] && shasum -a 256 "$copy"; done <<< "$files")
if [[ $mode == update ]]; then
  echo "$sums" > "$pinned/files.sha256"
elif ! diff <(echo "$sums") "$pinned/files.sha256" > /dev/null; then
  echo "differs: $pinned/files.sha256" >&2
  status=1
fi

[[ $status == 0 ]] && echo "contract files: $mode ok at $commit"
exit $status
