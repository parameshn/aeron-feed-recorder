#!/usr/bin/env sh
# Compiles and tests the replay logic with only a JDK (17+). Does not touch Aeron.
set -eu
cd "$(dirname "$0")"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --release 17 -Xlint:all -Werror -d "$out" src/main/java/feed/core/*.java src/test/java/feed/SelfTest.java
java -cp "$out" feed.SelfTest
