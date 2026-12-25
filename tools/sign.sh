#!/usr/bin/env bash
# Signs an APK with Toybox's key and checks that it took: tools/sign.sh <unsigned.apk> <signed.apk> [signing-lineage]
#
# Reads the key from TOYBOX_KEYSTORE_B64, TOYBOX_KEYSTORE_PASSWORD, TOYBOX_KEY_ALIAS and TOYBOX_KEY_PASSWORD.
# Signing happens here, after Gradle is done, so no build plugin or library ever runs with the key in reach.
set -euo pipefail

unsigned=$1 signed=$2 lineage=${3:-}

# Toybox's signing certificate. Installed copies only update to the same key, so anything else is a mistake.
expected=${EXPECTED_SIGNER:-ef936b3370070d12f719e4bffffead3d0ec473c7d574c13d8832073cce798015}

if [ -z "${TOYBOX_KEYSTORE_B64:-}" ]; then echo "::error::the TOYBOX_KEYSTORE_B64 secret is not set"; exit 1; fi
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
printf '%s' "$TOYBOX_KEYSTORE_B64" | base64 -d > "$work/release.jks"
apksigner=$(find "$ANDROID_HOME/build-tools" -name apksigner -type f | sort -V | tail -n 1)

# A game first released with another key carries that key's proof that it handed over to Toybox's.
# Only signature scheme v3 can hold the proof; every device Toybox supports reads it.
handover=()
if [ -n "$lineage" ] && [ -f "$lineage" ]; then
  handover=(--lineage "$lineage" --rotation-min-sdk-version 28 --v1-signing-enabled false --v2-signing-enabled false)
fi

"$apksigner" sign --ks "$work/release.jks" --ks-key-alias "$TOYBOX_KEY_ALIAS" \
  --ks-pass env:TOYBOX_KEYSTORE_PASSWORD --key-pass env:TOYBOX_KEY_PASSWORD "${handover[@]}" \
  --out "$signed" "$unsigned"

signer=$("$apksigner" verify --print-certs "$signed" | sed -nE 's/.*certificate SHA-256 digest: //p' | sort -u)
if [ "$signer" != "$expected" ]; then
  rm -f "$signed"
  echo "::error::signed by $signer, expected $expected"
  exit 1
fi
