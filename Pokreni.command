#!/bin/zsh
cd "${0:A:h}" || exit 1
runtime="/Applications/IntelliJ IDEA.app/Contents/jbr/Contents/Home/bin/java"
if [[ -x "$runtime" ]]; then
    exec "$runtime" -jar Dolina.jar
fi
exec java -jar Dolina.jar
