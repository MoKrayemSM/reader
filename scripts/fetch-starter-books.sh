#!/usr/bin/env bash
# Fetch short public-domain books from Project Gutenberg for the bundled starter
# library. Per PLAN.md §7.1 we NEVER generate literary text in-model — we curl the
# real texts and strip Gutenberg's legal header/footer with awk. Idempotent.
#
# Output: native/app/src/main/assets/books/<slug>.txt  +  books.json manifest.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
OUT_DIR="$SCRIPT_DIR/../native/app/src/main/assets/books"
mkdir -p "$OUT_DIR"

# slug | gutenberg-id | title | author   (short works keep the APK small)
BOOKS=(
  "the-yellow-wallpaper|1952|The Yellow Wallpaper|Charlotte Perkins Gilman"
  "the-metamorphosis|5200|The Metamorphosis|Franz Kafka"
  "aesops-fables|11339|Aesop's Fables|Aesop"
)

strip_boilerplate() {
  # Keep only the text between the START and END markers; if markers are missing,
  # pass the file through unchanged.
  awk '
    /\*\*\* *START OF (THE|THIS) PROJECT GUTENBERG/ { inbody=1; next }
    /\*\*\* *END OF (THE|THIS) PROJECT GUTENBERG/   { inbody=0 }
    inbody { print }
    END { }
  ' "$1"
}

MANIFEST="$OUT_DIR/books.json"
echo "[" > "$MANIFEST"
first=1

for entry in "${BOOKS[@]}"; do
  IFS='|' read -r slug id title author <<< "$entry"
  dest="$OUT_DIR/$slug.txt"
  if [ ! -s "$dest" ]; then
    echo "==> Fetching $title (gutenberg $id)..."
    raw="$(mktemp)"
    # Try the canonical cache path, then the older /files/ path.
    if ! curl -fSL "https://www.gutenberg.org/cache/epub/$id/pg$id.txt" -o "$raw" 2>/dev/null; then
      curl -fSL "https://www.gutenberg.org/files/$id/$id-0.txt" -o "$raw"
    fi
    # Normalize CRLF -> LF, strip the legal boilerplate.
    tr -d '\r' < "$raw" | awk '
      /\*\*\* *START OF (THE|THIS) PROJECT GUTENBERG/ { inbody=1; next }
      /\*\*\* *END OF (THE|THIS) PROJECT GUTENBERG/   { inbody=0 }
      inbody { print }
    ' > "$dest"
    rm -f "$raw"
    if [ ! -s "$dest" ]; then
      echo "ERROR: $slug came out empty (marker mismatch?)." >&2
      rm -f "$dest"
      exit 1
    fi
  else
    echo "==> $title already present, skipping."
  fi
  words=$(wc -w < "$dest" | tr -d ' ')
  bytes=$(wc -c < "$dest" | tr -d ' ')
  echo "    $slug: $words words, $bytes bytes"
  [ $first -eq 0 ] && echo "," >> "$MANIFEST"
  first=0
  printf '  {"slug":"%s","title":"%s","author":"%s","wordCount":%s}' \
    "$slug" "$title" "$author" "$words" >> "$MANIFEST"
done

printf '\n]\n' >> "$MANIFEST"
echo "==> Manifest written: $MANIFEST"
cat "$MANIFEST"
echo "STARTER_BOOKS_DONE"
