#!/bin/bash
# Measures the server memory one browser session holds for a page with N components.
#
#   ./measure.sh webforj [N]      (default N = 5000)
#   ./measure.sh product-x [N]
#   WEBFORJ_VERSION=26.03 ./measure.sh webforj      (another webforJ version; default is the one in webforj/pom.xml)
#
# Needs a JDK (java, jcmd) and Maven on the PATH, and a browser.
set -e
APP="$1"; N="${2:-5000}"
case "$APP" in
  webforj) PORT=8080; BUILD="mvn -q package -DskipTests ${WEBFORJ_VERSION:+-Dwebforj.version=$WEBFORJ_VERSION}" ;;
  product-x) PORT=8081; BUILD="mvn -q package -DskipTests" ;;
  *) echo "usage: ./measure.sh webforj|product-x [N]"; exit 1 ;;
esac
cd "$(dirname "$0")"
OUT="$PWD/out"; mkdir -p "$OUT"

if curl -s -o /dev/null "http://localhost:$PORT/"; then
  echo "Port $PORT is already in use. Stop whatever runs there and start again."; exit 1
fi

echo "Building $APP ..."
(cd "$APP" && $BUILD)
JAR=$(ls "$APP"/target/*.jar | grep -v original | head -1)

echo "Starting $JAR on port $PORT ..."
java -Xms1g -Xmx1g -jar "$JAR" --server.port=$PORT > "$OUT/$APP.log" 2>&1 &
PID=$!
trap 'kill $PID 2>/dev/null' EXIT
for i in $(seq 1 240); do curl -s -o /dev/null "http://localhost:$PORT/empty" && break; sleep 0.5; done
PAGE="http://localhost:$PORT/"; [ "$N" != 5000 ] && PAGE="http://localhost:$PORT/?n=$N"

histogram() { jcmd $PID GC.class_histogram > "$1"; }   # runs a full GC first, so it counts live objects only

echo
echo "1. Open  http://localhost:$PORT/empty  in a browser tab and wait until \"Empty page\" is shown."
read -r -p "   Then press Enter here. " _
histogram "$OUT/$APP-before.txt"

echo
echo "2. Open  $PAGE  in a NEW tab, wait until the $N components are shown, keep the tab open."
read -r -p "   Then press Enter here. " _
histogram "$OUT/$APP-after.txt"

awk -v n="$N" -v app="$APP" '
  function group(c) {
    if (c ~ /^com\.basis\./) return "bbj"
    if (c ~ /^com\.webforj\./) return "webforj"
    if (c ~ /^(java|javax|jdk|sun)\./ || c ~ /^\[+([A-Z]$|L(java|javax|jdk|sun)\.)/) return "java"
    return app == "product-x" ? "framework" : "java"
  }
  FNR == NR { if ($1 ~ /^[0-9]+:$/) { b[$4] = $3; bi[$4] = $2 } if ($1 == "Total") tb = $3; next }
  $1 ~ /^[0-9]+:$/ { d[$4] = $3 - b[$4]; di[$4] = $2 - bi[$4]; if (d[$4] > 0) g[group($4)] += d[$4] }
  $1 == "Total" { ta = $3 }
  function list(title, name, max,   k, cmd) {
    if (g[name] == 0) return
    printf "\n%s\n   bytes   count   class\n", title
    cmd = "sort -rn | head -" max
    for (k in d) if (d[k] / n >= 1 && group(k) == name) printf "%8.0f %7.2f   %s\n", d[k] / n, di[k] / n, k | cmd
    close(cmd)
  }
  END {
    printf "\n==================================================================\n"
    printf " RESULT: %s, %d components, one browser session\n", app, n
    printf "==================================================================\n"
    printf " Server memory held by the page : %6.1f MB\n", (ta - tb) / 1048576
    printf " Per component                  : %6.0f bytes\n", (ta - tb) / n
    printf "\n WHERE IT IS (bytes per component, by the class of the object)\n"
    if (g["bbj"] > 0)     printf "   BBj classes                       : %6.0f\n", g["bbj"] / n
    if (g["webforj"] > 0) printf "   webforJ classes                   : %6.0f\n", g["webforj"] / n
    if (g["framework"] > 0) printf "   Framework classes                 : %6.0f\n", g["framework"] / n
    printf "   Java maps, lists, strings, other  : %6.0f\n", g["java"] / n
    printf "   (the Java objects are owned by the classes above; the heap dump shows by which)\n"
    printf "\n Per component = bytes and number of objects for ONE component.\n"
    list(" BBj CLASSES", "bbj", 25)
    list(" webforJ CLASSES", "webforj", 10)
    list(" FRAMEWORK CLASSES", "framework", 15)
    list(" JAVA CLASSES", "java", 12)
  }' "$OUT/$APP-before.txt" "$OUT/$APP-after.txt" | tee "$OUT/$APP-result.txt"
echo
echo "Histograms and result are in $OUT"
echo "The app is still running (process $PID). For a heap dump:  jcmd $PID GC.heap_dump $OUT/$APP.hprof"
read -r -p "Press Enter to stop the app. " _
