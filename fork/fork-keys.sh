#!/usr/bin/env bash
# Wpisuje klucz wydania forka (druga linia release/minisign.pub) we wszystkie jego kopie:
#   quickstart.sh  MDM_RELEASE_PUBKEY_DEFAULT="..."
#   DEPLOY.md      minisign -V ... -P <klucz> w sprawdzanym bloku instalacyjnym
# i kończy błędem, gdy któraś kopia po podmianie nadal się różni. Te same kopie porównuje test T0
# scripts/release-manifest-check.sh. Uruchamiaj z dowolnego katalogu: fork/fork-keys.sh
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
cd "$root"

die() { echo "fork-keys: $*" >&2; exit 1; }

for f in release/minisign.pub quickstart.sh DEPLOY.md; do
  [ -f "$f" ] || die "brak pliku $f (skrypt musi leżeć w katalogu fork/ repozytorium)"
done

key=$(sed -n 2p release/minisign.pub | tr -d '\r')
# Klucz publiczny minisign: 56 znaków base64. Znaki | i & zepsułyby wyrażenia sed poniżej.
printf '%s' "$key" | grep -Eqx '[A-Za-z0-9+/]{56}' \
  || die "druga linia release/minisign.pub nie wygląda na klucz minisign: '$key'"

sed -i -E "s|^(MDM_RELEASE_PUBKEY_DEFAULT=\")[^\"]*(\")|\1${key}\2|" quickstart.sh
sed -i -E "s|(minisign -V -m \"\\\$d/manifest\.json\" -P )[^ ]+|\1${key}|" DEPLOY.md

in_quickstart=$(sed -n 's/^MDM_RELEASE_PUBKEY_DEFAULT="\([^"]*\)".*/\1/p' quickstart.sh)
in_deploy=$(grep -oE 'minisign -V -m "\$d/manifest\.json" -P [^ ]+' DEPLOY.md | sed 's/.* -P //')

[ "$in_quickstart" = "$key" ] \
  || die "quickstart.sh: MDM_RELEASE_PUBKEY_DEFAULT to '$in_quickstart', a nie klucz forka (zmienił się format linii?)"
[ "$in_deploy" = "$key" ] \
  || die "DEPLOY.md: klucz po -P to '$in_deploy', a nie klucz forka (zmienił się blok instalacyjny?)"

echo "fork-keys: klucz $key jest w quickstart.sh i DEPLOY.md"
git status --short -- quickstart.sh DEPLOY.md
