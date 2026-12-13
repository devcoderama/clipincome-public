#!/bin/sh
# Build ClipIncome Public release.
# Butuh JDK 17, Android SDK 34, Gradle 8.7.
# Keystore TIDAK ada di repo — tunjuk lewat environment:
#   CLIPINCOME_KEYSTORE=/path/key.jks CLIPINCOME_KEYSTORE_PASS=... \
#   CLIPINCOME_KEY_ALIAS=... ./build.sh
set -e
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:--Djava.net.preferIPv4Stack=true}"
cd "$(dirname "$0")/android"
GRADLE="${GRADLE:-gradle}"
"$GRADLE" "${TASK:-assembleRelease}" --no-daemon \
    -PapiUrl="${CLIPINCOME_API_URL:-https://clipincome-public.vercel.app}" \
    -PreleaseStoreFile="${CLIPINCOME_KEYSTORE:?set CLIPINCOME_KEYSTORE}" \
    -PreleaseStorePassword="${CLIPINCOME_KEYSTORE_PASS:?set CLIPINCOME_KEYSTORE_PASS}" \
    -PreleaseKeyAlias="${CLIPINCOME_KEY_ALIAS:-clipincomepublic}" \
    -PreleaseKeyPassword="${CLIPINCOME_KEY_PASS:-$CLIPINCOME_KEYSTORE_PASS}" \
    "$@"
