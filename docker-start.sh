#!/bin/sh
set -eu
if [ -n "${PG_CA_BASE64:-}" ]; then
    umask 077
    PG_CA_PATH=$(mktemp)
    export PG_CA_PATH
    printf '%s' "$PG_CA_BASE64" | base64 -d > "$PG_CA_PATH"
    unset PG_CA_BASE64
fi
exec java -Xmx100m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=1 -XX:ReservedCodeCacheSize=32m -jar app.jar
