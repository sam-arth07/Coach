#!/usr/bin/env bash
# Creates the key that signs the Android releases and stores it on GitHub, where only the
# release workflow on master can use it. Run it once:
#
#     bash scripts/release/create_signing_key.sh
#
# Needs gh, signed in as an admin of the repository, and openssl.
#
# Back up the folder it creates and keep it private. Android only installs an update that has
# the same signature, so without this key everyone has to uninstall the app first.
# Running it again uploads the same key again. It never replaces a key with a new one.
set -euo pipefail

repo="${COACH_REPO:-sam-arth07/Coach}"
folder="${COACH_KEY_FOLDER:-$HOME/coach-release-key}"
keystore="$folder/release.p12"
password_file="$folder/password.txt"

gh auth status >/dev/null || { echo "Sign in first with: gh auth login" >&2; exit 1; }

# Only workflows running on master may read the secrets.
gh api --silent -X PUT "repos/$repo/environments/release" \
  -F "deployment_branch_policy[protected_branches]=false" \
  -F "deployment_branch_policy[custom_branch_policies]=true"
policies="repos/$repo/environments/release/deployment-branch-policies"
if ! gh api "$policies" --jq '.branch_policies[].name' | grep -qx master; then
  gh api --silent -X POST "$policies" -f name=master
fi

stored=$(gh secret list --repo "$repo" --env release)
if [ ! -f "$keystore" ]; then
  if grep -q '^RELEASE_KEYSTORE_BASE64' <<< "$stored"; then
    echo "GitHub already has a signing key, and it isn't in $folder." >&2
    echo "Copy your backup of the key there. A new key would stop installed apps from updating." >&2
    exit 1
  fi
  umask 077
  mkdir -p "$folder"
  work=$(mktemp -d)
  trap 'rm -rf "$work"' EXIT
  [ -f "$password_file" ] || openssl rand -hex 24 > "$password_file"
  openssl req -x509 -newkey rsa:4096 -sha256 -nodes -days 10000 -subj "/CN=Coach" \
    -keyout "$work/key.pem" -out "$work/cert.pem" 2>/dev/null
  openssl pkcs12 -export -name coach -inkey "$work/key.pem" -in "$work/cert.pem" \
    -passout "file:$password_file" -out "$work/release.p12"
  mv "$work/release.p12" "$keystore"
fi

base64 < "$keystore" | tr -d '\n' | gh secret set RELEASE_KEYSTORE_BASE64 --repo "$repo" --env release
tr -d '\n' < "$password_file" | gh secret set RELEASE_KEYSTORE_PASSWORD --repo "$repo" --env release

echo "Done. Back up $folder somewhere private: it holds the only copy of the key."
