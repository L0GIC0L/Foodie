#!/usr/bin/env bash
# Looks for preset websites that are gone. Many chains turn scripts away (403 and the like), which says nothing about
# the page, so only "not found", "gone" and a name or server that does not answer count.
set -uo pipefail
file="$(dirname "$0")/../android/app/src/main/java/com/foodie/app/data/Presets.kt"

look() {
  local code
  code=$(curl -sL -o /dev/null -w '%{http_code}' --max-time 25 --retry 1 --compressed \
    -A 'Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0 Mobile Safari/537.36' "$1")
  case $? in 6|7) code=unreachable ;; esac
  case $code in
    404|410|unreachable) echo "DEAD $code $1" ;;
    2*) echo "ok $1" ;;
    *) echo "unclear $code $1" ;;
  esac
}
export -f look

result=$(grep -v '^ *//' "$file" | grep -oE 'https?://[^"]+' | sort -u | xargs -P 8 -I{} bash -c 'look "$1"' _ {})
sort <<<"$result"
! grep -q '^DEAD' <<<"$result"
