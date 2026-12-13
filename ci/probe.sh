#!/usr/bin/env bash
# Writes member signatures of the classes listed in ci/probe.txt (development aid).
set -u
CP=$(./gradlew -q printClasspath | sed -n 's/^CP=//p')
mkdir -p ci-out
: > ci-out/api.txt
while read -r cls; do
  [ -n "$cls" ] && javap -p -classpath "$CP" "$cls" >> ci-out/api.txt 2>&1
done < ci/probe.txt
: > ci-out/classes.txt
for jar in $(echo "$CP" | tr ':' '\n' | grep -E 'minecraft|fabric-' ); do
  unzip -Z1 "$jar" 2>/dev/null | grep -E '\.class$' | grep -vE '\$' >> ci-out/classes.txt
done
sort -u -o ci-out/classes.txt ci-out/classes.txt
