#!/bin/bash
# Baut einen Prüffall und deployt ihn als eigene Applikation in die laufende Engine.
#
#   scripts/deploy.sh P01 reference   -> Applikation p01-reference (Projekt aus reference/)
#   scripts/deploy.sh P01 generated   -> Applikation p01-generated (Projekt aus generated/)
#
# Ablauf: Maven-Build (.iar) -> abhängige .iar-Projekte (z. B. Portal) einsammeln ->
# alles als <app>.zip in das Deploy-Verzeichnis der Engine kopieren -> Ergebnis anzeigen.
# Eine erneute Ausführung erzeugt eine neue Version der Applikation.
set -euo pipefail

FALL=$(echo "${1:-}" | tr 'a-z' 'A-Z'); VARIANTE="${2:-}"
REPO="$(cd "$(dirname "$0")/.." && pwd)"
CONTAINER=$(cd "$REPO" && docker compose ps -q ivy)

case "$FALL" in
  P00) REF=quick-start-tutorial;         KI=p00-pretest ;;
  P01) REF=workflow-demos;               KI=p01-beschaffungsantrag ;;
  P02) REF=workflow-demos;               KI=p02-onboarding ;;
  P03) REF=workflow-demos;               KI=p03-bestellung ;;
  P04) REF=error-handling-demos;         KI=p04-bestellabwicklung ;;
  P05) REF=portal-developer-examples;    KI=p05-urlaubsantrag ;;
  P06) REF=smart-workflow-supplier-demo; KI=p06-lieferanten-onboarding ;;
  P07) REF=kitamura;                     KI=p07-eingangsrechnung ;;
  P08) REF=pvb_rechnungseingang;         KI=p08-rechnungspruefung ;;
  *) echo "Aufruf: $0 P00..P08 reference|generated"; exit 1 ;;
esac
case "$VARIANTE" in
  reference) PROJEKT="$REPO/reference/$REF" ;;
  generated) PROJEKT="$REPO/generated/$KI" ;;
  *) echo "Variante muss 'reference' oder 'generated' sein"; exit 1 ;;
esac
[ -n "$CONTAINER" ] || { echo "Engine läuft nicht: erst 'docker compose up -d'"; exit 1; }
[ -f "$PROJEKT/pom.xml" ] || { echo "Kein Ivy-Projekt unter $PROJEKT"; exit 1; }

APP="$(echo "$FALL" | tr 'A-Z' 'a-z')-$VARIANTE"
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT

PORTAL_VERSION=14.0.2
LOGDIR="$REPO/results/measurements/build"; mkdir -p "$LOGDIR"

# Gebaut wird eine Kopie, damit das Projekt selbst unverändert bleibt (kein target/ im Repo).
# Wie in der Axon-Ivy-IDE brechen Java-Kompilierfehler den Build nicht ab (ECJ -proceedOnError):
# fehlerhafte Methoden werfen erst zur Laufzeit. Die Fehler werden im Build-Log festgehalten.
echo "Baue $PROJEKT ..."
mkdir -p "$TMP/build"; rsync -a --exclude target "$PROJEKT/" "$TMP/build/"
python3 -I - "$TMP/build/pom.xml" <<'EOF'
import sys
p = sys.argv[1]; t = open(p).read()
plug = ('<plugin><groupId>org.apache.maven.plugins</groupId><artifactId>maven-compiler-plugin</artifactId>'
        '<configuration><failOnError>false</failOnError><compilerArgs combine.children="append">'
        '<arg>-proceedOnError</arg></compilerArgs></configuration></plugin>')
t = t.replace("<plugins>", "<plugins>" + plug, 1) if "<plugins>" in t else t.replace("</project>", "<build><plugins>" + plug + "</plugins></build></project>")
open(p, "w").write(t)
EOF
(cd "$TMP/build" && mvn -B package -DskipTests > "$LOGDIR/$APP.log" 2>&1) \
  || { echo "Build fehlgeschlagen, siehe $LOGDIR/$APP.log"; exit 1; }
FEHLER=$(grep -c '^\[ERROR\] /' "$LOGDIR/$APP.log" || true)
echo "Java-Kompilierfehler: $FEHLER (Log: results/measurements/build/$APP.log)"
(cd "$TMP/build" && mvn -B -q dependency:copy-dependencies -DoutputDirectory="$TMP/deps" -DincludeScope=runtime)
cp "$TMP"/build/target/*.iar "$TMP/"
cp "$TMP"/deps/*.iar "$TMP/" 2>/dev/null || true

# Einheitliche Oberfläche für alle Applikationen: offizielles Axon Ivy Portal (Aufgabenliste, Fälle).
for a in portal portal-components; do
  [ -f "$TMP/$a-$PORTAL_VERSION.iar" ] || (cd "$TMP/build" && mvn -B -q dependency:copy \
    -Dartifact=com.axonivy.portal:$a:$PORTAL_VERSION:iar -DoutputDirectory="$TMP")
done
# Testkonfiguration des Falls (z. B. Umleitung externer Dienste auf die Attrappen in mocks/):
# cases/Pxx_*/app.yaml wird als config/app.yaml mitgeliefert und gilt für beide Varianten gleich.
APPCONF=$(ls "$REPO"/cases/"$FALL"_*/app.yaml 2>/dev/null | head -1 || true)
if [ -n "$APPCONF" ]; then mkdir -p "$TMP/config" && cp "$APPCONF" "$TMP/config/app.yaml"; echo "Testkonfiguration: ${APPCONF#$REPO/}"; fi
(cd "$TMP" && zip -q -r "$APP.zip" ./*.iar $( [ -n "$APPCONF" ] && echo config ))
echo "Projekte in $APP: $(cd "$TMP" && ls ./*.iar | xargs -n1 basename | tr '\n' ' ')"

# In den Container kopieren; die Datei muss dem Engine-Nutzer gehören, sonst wird sie ignoriert.
docker exec "$CONTAINER" rm -f "/ivy/deploy/$APP.zip.deployed" "/ivy/deploy/$APP.zip.notDeployed" \
  "/ivy/deploy/$APP.zip.deploymentLog" "/ivy/deploy/$APP.zip.deploymentError"
docker cp "$TMP/$APP.zip" "$CONTAINER:/ivy/deploy/$APP.zip"
docker exec -u root "$CONTAINER" chown ivy "/ivy/deploy/$APP.zip"

echo -n "Deploye $APP "
for _ in $(seq 1 60); do
  if docker exec "$CONTAINER" test -e "/ivy/deploy/$APP.zip.deployed"; then
    echo; echo "OK: http://localhost:8080/$APP/  (Engine Cockpit: http://localhost:8080/system/engine-cockpit)"; exit 0
  fi
  if docker exec "$CONTAINER" test -e "/ivy/deploy/$APP.zip.notDeployed"; then
    echo; echo "FEHLER beim Deployment:"; docker exec "$CONTAINER" cat "/ivy/deploy/$APP.zip.deploymentError" 2>/dev/null \
      || docker exec "$CONTAINER" tail -20 "/ivy/deploy/$APP.zip.deploymentLog"; exit 1
  fi
  echo -n "."; sleep 2
done
echo; echo "Zeitüberschreitung, siehe Engine Cockpit"; exit 1
