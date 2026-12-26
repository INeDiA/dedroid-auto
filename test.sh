#!/bin/sh
# Prove della logica pura: basta un JDK, senza SDK Android.
set -e
cd "$(dirname "$0")"
rm -rf out/test && mkdir -p out/test
java -m jdk.compiler/com.sun.tools.javac.Main -encoding utf-8 -d out/test src/local/leggimessaggi/Choice.java test/local/leggimessaggi/ChoiceTest.java
java -cp out/test local.leggimessaggi.ChoiceTest
