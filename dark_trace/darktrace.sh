#!/usr/bin/env bash
# Usage: ./darktrace.sh build | run | import [file] [--force]
set -e
cd "$(dirname "$0")"

build() {
  rm -rf out && mkdir out
  javac -encoding UTF-8 -d out -cp "lib/*" $(find src -name '*.java')
  cp -r resources/. out/
  echo "Build OK -> out/"
}

case "$1" in
  build)  build ;;
  run)    [ -d out ] || build; java -cp "out:lib/*" DarkTrace ;;
  import) shift; [ -d out ] || build; java -cp "out:lib/*" wordlist.Import "$@" ;;
  *) echo "Usage: $0 build | run | import [file] [--force]"; exit 1 ;;
esac
