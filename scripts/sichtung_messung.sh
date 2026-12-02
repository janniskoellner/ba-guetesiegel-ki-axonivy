#!/bin/bash
# usage: measure.sh <root>; prints TSV per ivy project (non-test)
cd "$1"
find . \( -name .ivyproject -o -name pom.xml \) -not -path '*/node_modules/*' -not -path '*/target/*' 2>/dev/null | while read f; do
  d=$(dirname "$f")
  if [ "$(basename $f)" = pom.xml ]; then grep -q '<packaging>iar' "$f" || continue; fi
  echo "$d"
done | sort -u | while read p; do
  case "$p" in *-test|*-webtest|*-product|*-tool) continue;; esac
  # skip ivy projects already listed via pom in parent dir dup
  pf=$(find "$p/process" "$p/processes" \( -name '*.p.json' -o -name '*.mod' \) 2>/dev/null)
  proc=$(printf "%s\n" "$pf" | grep -c .)
  elem=0; hum=0; sys=0
  if [ $proc -gt 0 ]; then
    all=$(printf "%s\n" "$pf" | tr '\n' '\0' | xargs -0 cat 2>/dev/null)
    elem=$(echo "$all" | grep -o '"type" *: *"[A-Za-z]*"' | grep -vc '"\(Process\|ProcessAnnotation\|Alternative\)"' )
    hum=$(echo "$all" | grep -o '"type" *: *"\(UserTask\|DialogCall\|TaskSwitchEvent\|TaskSwitchGateway\)"' | wc -l)
    sys=$(echo "$all" | grep -o '"type" *: *"\(RestClientCall\|WebServiceCall\|Database\|EMail\|ProgramInterface\|ThirdPartyProgramInterface\)"' | wc -l)
    rs=$(echo "$all" | grep -o '"type" *: *"RequestStart"' | wc -l)
  fi
  java=$(find "$p/src" -name '*.java' 2>/dev/null | wc -l)
  loc=$(find "$p/src" -name '*.java' -print0 2>/dev/null | xargs -0 cat 2>/dev/null | grep -cv '^\s*$')
  xh=$(find "$p/dialog" "$p/src_hd" -name '*.xhtml' 2>/dev/null | wc -l)
  fm=$(find "$p/dialog" "$p/src_hd" -name '*.f.json' 2>/dev/null | wc -l)
  da=$(find "$p/dataclass" "$p/dataclasses" \( -name '*.d.json' -o -name '*.ivyClass' \) 2>/dev/null | wc -l)
  rc=$(grep -c '^  [A-Za-z].*:$' "$p/config/rest-clients.yaml" 2>/dev/null); rc=${rc:-0}
  ws=$(grep -c '^  [A-Za-z].*:$' "$p/config/webservice-clients.yaml" 2>/dev/null); ws=${ws:-0}
  db=$(grep -c '^  [A-Za-z].*:$' "$p/config/databases.yaml" 2>/dev/null); db=${db:-0}
  te=$(find "${p}-test" "${p}-webtest" "${p%-demo}-test" "${p%-demos}-test" "$p/src_test" -name '*.java' 2>/dev/null | sort -u | wc -l)
  v=$(grep -A2 'ivy-project-parent\|project-build-plugin' "$p/pom.xml" 2>/dev/null | grep -o '<version>[^<]*' | head -1 | cut -d'>' -f2)
  [ -z "$v" ] && v=$(grep -o 'version="[^"]*"' "$p/.ivyproject" 2>/dev/null | head -1)
  printf "%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n" "$1/${p#./}" "$proc" "$elem" "$hum" "$sys" "${rs:-0}" "$java" "$loc" "$xh" "$fm" "$da" "$rc" "$ws" "$db" "$te|$v"
done
