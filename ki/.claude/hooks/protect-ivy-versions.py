#!/usr/bin/env python3
"""PreToolUse-Hook: schuetzt die festgelegte Axon-Ivy-Version in .devcontainer/devcontainer.json.

Gesperrt wird jede Aenderung, nach der die Datei nicht mehr genau diese Werte enthaelt:
  - Engine:   https://developer.axonivy.com/permalink/14.0.0/axonivy-engine-slim.zip
  - Designer: axonivy.vscode-designer-14@140.0.2026092511

Edit/Write/MultiEdit: das Ergebnis der Aenderung wird geprueft (andere Aenderungen bleiben erlaubt).
Bash: schreibende Befehle auf devcontainer.json werden gesperrt (Lesen bleibt erlaubt).
"""
import json
import os
import re
import sys

ENGINE_VERSION = "14.0.0"
DESIGNER_PIN = "axonivy.vscode-designer-14@140.0.2026092511"
TARGET = os.path.join(".devcontainer", "devcontainer.json")


def deny(reason: str) -> None:
    print(json.dumps({
        "hookSpecificOutput": {
            "hookEventName": "PreToolUse",
            "permissionDecision": "deny",
            "permissionDecisionReason": reason,
        }
    }))
    sys.exit(0)


def is_target(path: str) -> bool:
    return bool(path) and os.path.normpath(path).endswith(TARGET)


def check_content(content: str) -> str | None:
    engines = re.findall(r"axonivy\.com/permalink/([^/\"]+)/", content)
    designers = re.findall(r"axonivy\.vscode-designer-14@[^\"\s]*", content)
    if not engines or any(v != ENGINE_VERSION for v in engines):
        return f"Engine-Version muss {ENGINE_VERSION} bleiben (gefunden: {engines or 'keine'})."
    if not designers or any(d != DESIGNER_PIN for d in designers):
        return f"Designer-Extension muss {DESIGNER_PIN} bleiben (gefunden: {designers or 'keine'})."
    return None


def main() -> None:
    data = json.load(sys.stdin)
    tool = data.get("tool_name", "")
    inp = data.get("tool_input", {}) or {}
    prefix = "Gesperrt durch Hook protect-ivy-versions: "

    if tool in ("Edit", "Write", "MultiEdit"):
        path = inp.get("file_path", "")
        if not is_target(path):
            return
        if tool == "Write":
            new = inp.get("content", "")
        else:
            try:
                with open(path, encoding="utf-8") as f:
                    new = f.read()
            except OSError:
                return
            edits = inp.get("edits") if tool == "MultiEdit" else [inp]
            for e in edits or []:
                old, rep = e.get("old_string", ""), e.get("new_string", "")
                new = new.replace(old, rep) if e.get("replace_all") else new.replace(old, rep, 1)
        problem = check_content(new)
        if problem:
            deny(prefix + problem + " Die Versionen von Engine und Designer duerfen nicht geaendert werden.")
        return

    if tool == "Bash":
        cmd = inp.get("command", "")
        if not re.search(r"devcontainer\.json", cmd):
            return
        writes = re.search(
            r"(sed\s+[^|;&]*-i|perl\s+[^|;&]*-i|>\s*\S*devcontainer\.json|\btee\b|\bmv\b|\bcp\b|\brm\b|"
            r"\btruncate\b|\bdd\b|inplace|open\([^)]*['\"][wa]|write_text|writeFile|\bed\b|\bex\b)",
            cmd,
        )
        if writes:
            deny(prefix + "Schreibender Shell-Befehl auf .devcontainer/devcontainer.json. "
                 "Die Versionen von Engine und Designer duerfen nicht geaendert werden.")


if __name__ == "__main__":
    main()
