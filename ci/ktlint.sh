#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
mkdir -p .tools
ktlint_jar=".tools/ktlint-1.7.1.jar"
if [[ ! -f "$ktlint_jar" ]]; then
    curl --fail --location --retry 3 \
        https://repo.maven.apache.org/maven2/com/pinterest/ktlint/ktlint-cli/1.7.1/ktlint-cli-1.7.1-all.jar \
        --output "$ktlint_jar.tmp"
    mv "$ktlint_jar.tmp" "$ktlint_jar"
fi
java -jar "$ktlint_jar" "$@" 'androidApp/**/*.kt' 'desktopApp/**/*.kt' 'shared/**/*.kt'
