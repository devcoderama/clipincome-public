#!/bin/sh
# Build ClipIncome release — pola lingkungan sama dengan build-subsenpai.sh.
# Anon key Supabase dibaca dari ~/workspace/mac-muse-dashboard/.env dan
# disuntikkan via -P; tidak pernah ditulis di source/repo.
set -e
export JAVA_HOME="$HOME/workspace/android-build/jdk-17"
export ANDROID_HOME="$HOME/workspace/android-build/android-sdk"
export GRADLE_USER_HOME="$HOME/workspace/android-build/gradle-home-subsenpai"
export GRADLE_OPTS="-Djava.net.preferIPv4Stack=true"
export JAVA_TOOL_OPTIONS="-Djava.net.preferIPv4Stack=true"

# gradle.properties di GRADLE_USER_HOME berisi alamat proksi sesi; tulis ulang
# dari env saat ini (pola build-subsenpai.sh).
python3 - "$GRADLE_USER_HOME/gradle.properties" <<'PYEOF'
import os
import sys
from urllib.parse import urlparse

u = urlparse(os.environ.get("https_proxy", ""))
trust = os.path.expanduser("~/workspace/android-build/truststore.p12")
lines = [
    f"systemProp.http.proxyHost={u.hostname}",
    f"systemProp.http.proxyPort={u.port}",
    f"systemProp.https.proxyHost={u.hostname}",
    f"systemProp.https.proxyPort={u.port}",
    f"systemProp.http.proxyUser={u.username or ''}",
    f"systemProp.https.proxyUser={u.username or ''}",
    f"systemProp.http.proxyPassword={u.password or ''}",
    f"systemProp.https.proxyPassword={u.password or ''}",
    f"systemProp.javax.net.ssl.trustStore={trust}",
    "systemProp.javax.net.ssl.trustStorePassword=changeit",
    "systemProp.http.nonProxyHosts=127.0.0.1|localhost",
    "systemProp.https.nonProxyHosts=127.0.0.1|localhost",
    "systemProp.java.net.preferIPv4Stack=true",
    "org.gradle.jvmargs=-Djava.net.preferIPv4Stack=true -Xmx2g",
]
open(sys.argv[1], "w").write("\n".join(lines) + "\n")
PYEOF

# Maven relay harus hidup (404 = hidup).
code=$(curl -s -m 5 http://127.0.0.1:8901/ -o /dev/null -w '%{http_code}' || true)
if [ "$code" = "000" ]; then
  echo "maven relay mati, menyalakan..."
  nohup python3 "$HOME/workspace/android-build/maven-relay.py" > /tmp/maven-relay.log 2>&1 &
  sleep 2
fi

set -a
. "$HOME/workspace/mac-muse-dashboard/.env"
set +a

SIGN="$HOME/workspace/android-build/signing"
cd "$HOME/workspace/clipincome-public/android"
"$HOME/workspace/android-build/gradle-8.7/bin/gradle" "${TASK:-assembleRelease}" --no-daemon \
    -PapiUrl=https://clipincome-public-smilans-projects.vercel.app \
    -PreleaseStoreFile="$SIGN/clipincome-public.jks" \
    -PreleaseStorePassword="$(cat "$SIGN/clipincome-public.pass")" \
    -PreleaseKeyAlias=clipincomepublic \
    -PreleaseKeyPassword="$(cat "$SIGN/clipincome-public.pass")" \
    "$@"
