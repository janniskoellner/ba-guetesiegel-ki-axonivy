#!/usr/bin/env bash
# Wendet nach jedem Container-Rebuild die Engine-Konfiguration an, die NICHT
# in der Feature-Installation (/usr/lib/axonivy-engine) enthalten ist:
#   1. PrimeFaces CSP deaktivieren (Fix fuer CspException: CSP nonce mismatch).
# Hinweis: Der HTTP-Port bleibt auf dem Engine-Standard 8080 (kein Override mehr).
# Das Port-Forwarding uebernimmt devcontainer.json ("forwardPorts": [8080]).
set -euo pipefail

IVY_YAML="/usr/lib/axonivy-engine/configuration/ivy.yaml"

# Schreiben nur, wenn die Feature-Installation die Datei erzeugt hat (Idempotent).
[ -f "$IVY_YAML" ] || exit 0

# CSP explizit deaktivieren, falls noch nicht vorhanden.
if ! grep -q "ContentSecurityPolicy" "$IVY_YAML"; then
  cat >> "$IVY_YAML" <<'EOF'

PrimeFaces:
  ContentSecurityPolicy:
    Enabled: false
EOF
fi

echo "Engine-Config angewendet (Standard-Port 8080, CSP off)."
