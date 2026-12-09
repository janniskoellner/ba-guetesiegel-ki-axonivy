#!/usr/bin/env python3
"""Globaler Hook: meldet Dateiaenderungen durch Claude gesammelt am Ende der Antwort.

Aufruf:
  report-file-changes.py collect    (PostToolUse Edit|Write|...) - merkt sich die Aenderung
  report-file-changes.py bash-pre   (PreToolUse Bash)  - sichert den Dateistand vor dem Befehl
  report-file-changes.py bash-post  (PostToolUse Bash) - vergleicht und merkt sich Aenderungen
  report-file-changes.py flush      (Stop)             - zeigt alle Aenderungen der Antwort an

Pro Aenderung: welche Datei, wo (Zeilen), wie (nachher, +) und was vorher da stand (-).
Vollstaendiges Protokoll zusaetzlich in ~/.claude/logs/file-changes.log.

Bash-Erfassung: beobachtet wird das Arbeitsverzeichnis des Befehls (bzw. dessen Git-Root,
dann ohne .gitignore-Dateien). Kleine Textdateien werden in einem Schattenordner gesichert,
damit der vorherige Inhalt gezeigt werden kann. Aenderungen ausserhalb dieses Ordners
(z. B. in /tmp) und Befehle im Hintergrund werden nicht erfasst.
"""
import datetime
import hashlib
import json
import os
import re
import subprocess
import sys
# Bewusst ohne shutil/tempfile/difflib: python3-minimal im Devcontainer hat sie nicht.

MAX_LINES = 80              # max. Zeilen in der Meldung; das Log enthaelt immer alles
MAX_FILES_PER_CMD = 30      # max. Dateien mit Diff pro Bash-Befehl
MAX_FILE_SIZE = 256 * 1024  # groessere Dateien: nur "geaendert", kein Inhalt
MAX_SHADOW = 100 * 1024 * 1024
MAX_SCAN = 20000            # Sicherheitsgrenze fuer Ordner ohne Git
SKIP_DIRS = {".git", "node_modules", "target", ".ivy", "build", "dist", "bin", "lib",
             "__pycache__", ".venv", "venv", ".gradle", ".idea", ".mvn", "worktrees"}

LOG_DIR = os.path.expanduser("~/.claude/logs")
LOG = os.path.join(LOG_DIR, "file-changes.log")
SHADOW_ROOT = os.path.join(LOG_DIR, "bash-shadow")


def safe(s):
    return re.sub(r"[^A-Za-z0-9_-]", "_", s or "unknown")


def pending_file(session_id):
    return os.path.join(LOG_DIR, f"pending-{safe(session_id)}.txt")


def claim(kind, data):
    """True nur fuer den ersten Aufruf pro Werkzeug-Aufruf und Art.

    Ist der Hook mehrfach eingetragen (global + Projekt), laufen mehrere Kopien
    parallel; nur die erste darf arbeiten, damit nichts doppelt gemeldet wird.
    """
    os.makedirs(LOG_DIR, exist_ok=True)
    key = safe(data.get("tool_use_id") or "")
    if not key:
        return True
    try:
        os.close(os.open(os.path.join(LOG_DIR, f"claim-{kind}-{key}"),
                         os.O_CREAT | os.O_EXCL | os.O_WRONLY))
        return True
    except FileExistsError:
        return False


def remember(session_id, kind, path, tool, lines):
    """kind: geaendert | neu angelegt | geloescht | hinweis. Log: voller Diff; Pending: strukturiert."""
    stamp = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    header = f"Hinweis [{tool}]" if kind == "hinweis" else f"Datei {kind} [{tool}]: {path}"
    os.makedirs(LOG_DIR, exist_ok=True)
    with open(LOG, "a", encoding="utf-8") as f:
        f.write(f"\n=== {stamp} " + "\n".join([header] + lines) + "\n")
    entry = {"kind": kind, "path": path, "tool": tool, "lines": lines}
    with open(pending_file(session_id), "a", encoding="utf-8") as f:
        f.write(json.dumps(entry, ensure_ascii=False) + "\x1e")  # Trenner zwischen Aenderungen


# ---------- Edit / Write ----------

def diff_from_patch(patch):
    out = []
    for h in patch or []:
        out.append(f"@@ Zeile {h.get('oldStart')} (vorher {h.get('oldLines')} Z.) -> "
                   f"Zeile {h.get('newStart')} (nachher {h.get('newLines')} Z.) @@")
        out.extend(h.get("lines", []))
    return out


def diff_texts(old, new):
    # Bewusst ohne difflib: python3-minimal im Devcontainer hat es nicht.
    out = []
    if old is None:
        out.append("(vorher: Datei existierte nicht / Inhalt unbekannt)")
    else:
        out += ["-" + l for l in old.splitlines()]
    out += ["+" + l for l in (new or "").splitlines()]
    return out


def collect(data):
    if not claim("collect", data):
        return
    tool = data.get("tool_name", "")
    inp = data.get("tool_input") or {}
    resp = data.get("tool_response")
    resp = resp if isinstance(resp, dict) else {}
    path = inp.get("file_path") or inp.get("notebook_path") or resp.get("filePath") or "?"

    lines = diff_from_patch(resp.get("structuredPatch"))
    kind = "geaendert"
    if not lines:
        if tool == "Edit":
            lines = diff_texts(inp.get("old_string"), inp.get("new_string"))
        elif tool == "MultiEdit":
            for e in inp.get("edits") or []:
                lines += diff_texts(e.get("old_string"), e.get("new_string"))
        elif tool == "Write":
            original = resp.get("originalFile")
            if original is None:
                kind = "neu angelegt"
            lines = diff_texts(original, inp.get("content"))
        else:
            lines = [json.dumps(inp, ensure_ascii=False)[:2000]]
    remember(data.get("session_id"), kind, path, tool, lines)


# ---------- Bash ----------

def watch_root(cwd):
    try:
        top = subprocess.run(["git", "-C", cwd, "rev-parse", "--show-toplevel"],
                             capture_output=True, text=True, timeout=5)
        if top.returncode == 0 and top.stdout.strip():
            return top.stdout.strip(), True
    except Exception:
        pass
    return cwd, False


def list_files(root, is_git):
    if is_git:
        r = subprocess.run(["git", "-C", root, "ls-files", "-co", "--exclude-standard", "-z"],
                           capture_output=True, timeout=20)
        rels = [p for p in r.stdout.decode("utf-8", "replace").split("\0") if p]
    else:
        rels = []
        for d, dirs, files in os.walk(root):
            dirs[:] = [x for x in dirs if x not in SKIP_DIRS
                       and os.path.join(d, x) != LOG_DIR]  # eigene Logs nie beobachten
            for fn in files:
                if fn == ".DS_Store":
                    continue
                rels.append(os.path.relpath(os.path.join(d, fn), root))
                if len(rels) >= MAX_SCAN:
                    return rels
    return rels


def scan(root, is_git):
    state = {}
    for rel in list_files(root, is_git):
        try:
            st = os.stat(os.path.join(root, rel))
        except OSError:
            continue
        state[rel] = [st.st_mtime_ns, st.st_size]
    return state


def shadow_dir(root):
    return os.path.join(SHADOW_ROOT, hashlib.sha1(root.encode()).hexdigest()[:16])


def load_index(sd):
    try:
        with open(os.path.join(sd, "index.json"), encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return {}


def save_index(sd, idx):
    os.makedirs(sd, exist_ok=True)
    tmp = os.path.join(sd, "index.json.tmp")
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(idx, f)
    os.replace(tmp, os.path.join(sd, "index.json"))


def blob_path(sd, rel):
    return os.path.join(sd, "files", hashlib.sha1(rel.encode()).hexdigest())


def cloud_only(path):
    """macOS: 'Nur online'-Datei (OneDrive/iCloud). Lesen wuerde sie herunterladen -> nicht lesen."""
    try:
        return bool(getattr(os.stat(path), "st_flags", 0) & 0x40000000)  # SF_DATALESS
    except OSError:
        return False


def is_text(path):
    if cloud_only(path):
        return False
    try:
        with open(path, "rb") as f:
            return b"\0" not in f.read(8192)
    except OSError:
        return False


def store(sd, root, rel, meta, idx, budget):
    """Sichert eine Datei im Schattenordner (falls klein & Text). Gibt neues Budget zurueck."""
    src = os.path.join(root, rel)
    stored = False
    if meta[1] <= MAX_FILE_SIZE and meta[1] <= budget and is_text(src):
        dst = blob_path(sd, rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        try:
            with open(src, "rb") as fi, open(dst, "wb") as fo:
                fo.write(fi.read())
            stored = True
            budget -= meta[1]
        except OSError:
            pass
    idx[rel] = meta + [stored]
    return budget


def used_budget(idx):
    return sum(v[1] for v in idx.values() if len(v) > 2 and v[2])


def sync_shadow(root, is_git):
    """Bringt den Schattenordner auf den aktuellen Stand; liefert (sd, idx, aktueller Stand)."""
    sd = shadow_dir(root)
    idx = load_index(sd)
    now = scan(root, is_git)
    budget = MAX_SHADOW - used_budget(idx)
    for rel, meta in now.items():
        old = idx.get(rel)
        if not old or old[:2] != meta:
            if old and len(old) > 2 and old[2]:
                budget += old[1]
            budget = store(sd, root, rel, meta, idx, budget)
    for rel in [r for r in idx if r not in now]:
        try:
            os.remove(blob_path(sd, rel))
        except OSError:
            pass
        del idx[rel]
    save_index(sd, idx)
    return sd, idx, now


def bash_key(data):
    return safe(data.get("tool_use_id") or data.get("session_id"))


def remove_tree(path):
    # ohne shutil (fehlt im Devcontainer-Python)
    for d, dirs, files in os.walk(path, topdown=False):
        for fn in files:
            os.remove(os.path.join(d, fn))
        for x in dirs:
            os.rmdir(os.path.join(d, x))
    os.rmdir(path)


def cleanup_stale_markers():
    # Marker von Befehlen, die nie zu Ende liefen (z. B. abgelehnt), nach 1 h entfernen
    now = datetime.datetime.now().timestamp()
    for fn in os.listdir(LOG_DIR) if os.path.isdir(LOG_DIR) else []:
        if fn.startswith(("bash-pre-", "bg-", "working-", "empty-", "claim-", "flushing-", "diff-")):
            p = os.path.join(LOG_DIR, fn)
            try:
                if now - os.stat(p).st_mtime > 3600:
                    os.remove(p)
            except OSError:
                pass
    # Schattenordner von Projekten, die 30 Tage nicht benutzt wurden, entfernen
    for fn in os.listdir(SHADOW_ROOT) if os.path.isdir(SHADOW_ROOT) else []:
        sd = os.path.join(SHADOW_ROOT, fn)
        try:
            if now - os.stat(os.path.join(sd, "index.json")).st_mtime > 30 * 86400:
                remove_tree(sd)
        except OSError:
            pass


# ---------- Pfade ausserhalb des Arbeitsordners (lokal + Docker) ----------

HOME = os.path.expanduser("~")
MAX_EXTRA_FILES = 300            # pro genanntem Ordner
MAX_EXTRA_CONTENT = 5 * 1024 * 1024
WRITE_RE = re.compile(
    r"\b(rm|rmdir|mv|cp|touch|tee|truncate|mkdir|ln|unlink|install|rsync|patch)\b"
    r"|\bsed\s+(-\w+\s+)*-i|\bperl\s+-\w*i"
    r"|(?<![0-9&>])>>?\s*(?!&|/dev/null)\S"
    r"|\bdocker\s+cp\b|open\([^)]*['\"][wa]|write_text|writeFile|json\.dump\(")


def extract_paths(cmd):
    """Absolute Pfade (auch ~/... und $HOME/...) aus dem Befehlstext. Liefert (roh, lokal)."""
    raw = set()
    for m in re.finditer(r'"([^"\n]*)"|\'([^\'\n]*)\'', cmd):
        s = m.group(1) if m.group(1) is not None else m.group(2)
        if re.match(r"^(~|\$HOME|\$\{HOME\})?/", s):
            raw.add(s)
    for m in re.finditer(r"(?<![\w$.\-/~])((?:~|\$HOME|\$\{HOME\})?/[^\s'\"`;|&<>()]+)", cmd):
        raw.add(m.group(1))
    out = []
    for r in raw:
        r = r.rstrip(",.:")
        if r.startswith("//") or "*" in r or "$" in r.replace("$HOME", "").replace("${HOME}", ""):
            continue
        local = os.path.normpath(re.sub(r"^(\$\{HOME\}|\$HOME|~)", lambda _: HOME, r))
        out.append((r, local))
    return out


def relevant(p, root):
    if p.startswith(("/dev", "/proc", "/sys")) or len(p.strip("/").split("/")) < 2:
        return False
    if p.startswith(LOG_DIR) or p == root or p.startswith(root.rstrip("/") + "/"):
        return False
    return True


def read_small(path, size, budget):
    if size > MAX_FILE_SIZE or size > budget[0] or cloud_only(path):
        return None
    try:
        with open(path, "rb") as f:
            b = f.read()
    except OSError:
        return None
    if b"\0" in b[:8192]:
        return None
    budget[0] -= len(b)
    return b.decode("utf-8", "replace")


def snap_local(targets):
    """{datei: [mtime, groesse, inhalt|None]}, abwesende genannte Pfade = None; plus gekappte Ordner."""
    files, truncated, budget = {}, [], [MAX_EXTRA_CONTENT]

    def add(fp):
        try:
            st = os.stat(fp)
        except OSError:
            files[fp] = None
            return
        files[fp] = [st.st_mtime_ns, st.st_size, read_small(fp, st.st_size, budget)]

    for p in targets:
        if os.path.isdir(p):
            n = 0
            for d, dirs, fs in os.walk(p):
                dirs[:] = [x for x in dirs if x not in SKIP_DIRS and os.path.join(d, x) != LOG_DIR]
                for fn in fs:
                    add(os.path.join(d, fn))
                    n += 1
                    if n >= MAX_EXTRA_FILES:
                        break
                if n >= MAX_EXTRA_FILES:
                    truncated.append(p)
                    break
        else:
            add(p)
    return files, truncated


LIST_SH = ('for p; do if [ -f "$p" ]; then stat -c "%s %Y %n" "$p"; '
           'elif [ -d "$p" ]; then echo "D $p"; find "$p" -maxdepth 4 -type f 2>/dev/null '
           f'| head -{MAX_EXTRA_FILES} | while IFS= read -r f; do stat -c "%s %Y %n" "$f"; done; '
           'else echo "X $p"; fi; done')


def docker_containers(cmd):
    if "docker" not in cmd:
        return []
    try:
        r = subprocess.run(["docker", "ps", "--format", "{{.Names}}"],
                           capture_output=True, text=True, timeout=5)
    except Exception:
        return []
    return [n for n in r.stdout.split() if re.search(r"(?<![\w-])" + re.escape(n) + r"(?![\w-])", cmd)]


def snap_docker(container, paths):
    """Wie snap_local, aber im Container (ueber docker exec, nur lesend)."""
    try:
        r = subprocess.run(["docker", "exec", "-u", "root", container, "sh", "-c", LIST_SH, "sh"] + paths,
                           capture_output=True, timeout=20)
    except Exception:
        return {}, []
    files, truncated, cur, count = {}, [], None, 0
    for line in r.stdout.decode("utf-8", "replace").splitlines():
        if line.startswith("D "):
            cur, count = line[2:], 0
            continue
        if line.startswith("X "):
            files[line[2:]] = None
            continue
        parts = line.split(" ", 2)
        if len(parts) == 3 and parts[0].isdigit():
            files[parts[2]] = [int(parts[1]), int(parts[0]), None]
            if cur and parts[2].startswith(cur):
                count += 1
                if count >= MAX_EXTRA_FILES:
                    truncated.append(cur)
    small = [f for f, v in files.items() if v and v[1] <= MAX_FILE_SIZE][:MAX_EXTRA_FILES]
    if small:
        try:
            import io
            import tarfile
            t = subprocess.run(["docker", "exec", "-u", "root", container, "tar", "-C", "/", "-cf", "-"]
                               + [f.lstrip("/") for f in small], capture_output=True, timeout=30)
            with tarfile.open(fileobj=io.BytesIO(t.stdout)) as tf:
                for m in tf.getmembers():
                    if m.isfile() and ("/" + m.name) in files:
                        b = tf.extractfile(m).read()
                        if b"\0" not in b[:8192]:
                            files["/" + m.name][2] = b.decode("utf-8", "replace")
        except Exception:
            pass
    return files, truncated


def compare(before, after, truncated):
    """Liefert [(art, pfad, alter_inhalt, neuer_inhalt, info)]."""
    out = []
    for p in sorted(set(before) | set(after)):
        b, a = before.get(p), after.get(p)
        in_trunc = any(p.startswith(t.rstrip("/") + "/") for t in truncated)
        if b and not a:
            if p in after or not in_trunc:
                out.append(("geloescht", p, b[2], None, b))
        elif a and not b:
            if p in before or not in_trunc:
                out.append(("neu angelegt", p, None, a[2], a))
        elif a and b:
            if a[:2] != b[:2] or (a[2] is not None and b[2] is not None and a[2] != b[2]):
                out.append(("geaendert", p, b[2], a[2], a))
    return out


def diff_strings(old, new, key):
    a = os.path.join(LOG_DIR, f"diff-a-{key}")
    b = os.path.join(LOG_DIR, f"diff-b-{key}")
    try:
        with open(a, "w", encoding="utf-8") as f:
            f.write(old or "")
        with open(b, "w", encoding="utf-8") as f:
            f.write(new or "")
        return unified(a, b)
    finally:
        for x in (a, b):
            try:
                os.remove(x)
            except OSError:
                pass


def extra_lines(kind, old, new, key):
    if kind == "geaendert" and (old is None or new is None):
        return ["(Binaer- oder grosse Datei, Inhalt nicht verglichen)"]
    if kind == "neu angelegt" and new is None:
        return ["(Binaer- oder grosse Datei, Inhalt nicht angezeigt)"]
    if kind == "geloescht" and old is None:
        return ["(vorheriger Inhalt nicht gesichert: Binaer- oder grosse Datei)"]
    return diff_strings(old, new, key)


# ---------- Bash ----------

def too_broad(root):
    # Home-Ordner, / oder sehr flache Pfade nicht komplett beobachten (zu gross, privat)
    return root in (HOME, "/") or len(root.strip("/").split("/")) < 2


def make_info(cwd, cmd):
    """Stand vor einem Befehl sichern; liefert das Info-Objekt fuer den spaeteren Vergleich."""
    root, is_git = watch_root(cwd)
    if too_broad(root):
        root = None
    else:
        sync_shadow(root, is_git)
    paths = extract_paths(cmd)
    local_t = sorted({l for _, l in paths if relevant(l, root or "/nonexistent")})
    local, local_trunc = snap_local(local_t)
    docker = {}
    abs_raw = sorted({r for r, _ in paths if r.startswith("/") and relevant(r, "/nonexistent")})
    for c in docker_containers(cmd):
        if abs_raw:
            f, t = snap_docker(c, abs_raw)
            docker[c] = {"files": f, "trunc": t}
    return {"cwd": cwd, "cmd": cmd, "root": root, "git": is_git, "local_targets": local_t,
            "local": local, "local_trunc": local_trunc, "docker_paths": abs_raw, "docker": docker}


def bash_pre(data):
    if not claim("bash-pre", data):
        return
    cleanup_stale_markers()
    cwd = data.get("cwd") or os.getcwd()
    cmd = (data.get("tool_input") or {}).get("command") or ""
    info = make_info(cwd, cmd)
    os.makedirs(LOG_DIR, exist_ok=True)
    with open(os.path.join(LOG_DIR, f"bash-pre-{bash_key(data)}.json"), "w") as f:
        json.dump(info, f)


def german_hunks(text):
    out = []
    for l in text.splitlines():
        m = re.match(r"^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@", l)
        if m:
            a, b, c, d = m.group(1), m.group(2) or "1", m.group(3), m.group(4) or "1"
            out.append(f"@@ Zeile {a} (vorher {b} Z.) -> Zeile {c} (nachher {d} Z.) @@")
        elif l.startswith("--- ") or l.startswith("+++ "):
            continue
        else:
            out.append(l)
    return out


def unified(old_path, new_path):
    r = subprocess.run(["diff", "-u", old_path, new_path], capture_output=True, timeout=10)
    return german_hunks(r.stdout.decode("utf-8", "replace"))


def bash_post(data):
    if not claim("bash-post", data):
        return
    marker = os.path.join(LOG_DIR, f"bash-pre-{bash_key(data)}.json")
    if (data.get("tool_input") or {}).get("run_in_background"):
        # Laeuft noch weiter: erst am Ende der Antwort (flush) vergleichen
        try:
            os.rename(marker, os.path.join(LOG_DIR, f"bg-{safe(data.get('session_id'))}-{bash_key(data)}.json"))
        except OSError:
            pass
        return
    try:
        with open(marker) as f:
            info = json.load(f)
        os.remove(marker)
    except (OSError, ValueError):
        return
    process(info, data.get("session_id"), bash_key(data), "Bash")


def process(info, sid, key, label):
    """Vergleicht den gesicherten Stand mit jetzt und merkt sich alle Aenderungen."""
    full_cmd = info.get("cmd") or ""
    cmd = full_cmd.strip().replace("\n", " ")
    cmd = cmd if len(cmd) <= 120 else cmd[:117] + "..."
    n = 0

    def report(kind, shown_path, lines):
        nonlocal n
        n += 1
        if n > MAX_FILES_PER_CMD:
            lines = ["(Diff ausgelassen: zu viele Dateien)"]
        remember(sid, kind, shown_path, f"{label}: {cmd}", lines)

    # 1) Arbeitsordner (Schattenkopie)
    root, is_git = info.get("root"), info.get("git")
    if root:
        sd = shadow_dir(root)
        before = load_index(sd)
        now = scan(root, is_git)
        changed = sorted(r for r in now if r in before and before[r][:2] != now[r])
        created = sorted(r for r in now if r not in before)
        deleted = sorted(r for r in before if r not in now)
        empty_path = os.path.join(LOG_DIR, f"empty-{key}")
        open(empty_path, "w").close()
        try:
            for kind, rels in (("geaendert", changed), ("neu angelegt", created), ("geloescht", deleted)):
                for rel in rels:
                    cur = os.path.join(root, rel)
                    had_old = rel in before and len(before[rel]) > 2 and before[rel][2]
                    old = blob_path(sd, rel) if had_old else empty_path
                    if kind == "geaendert" and not had_old:
                        lines = ["(vorheriger Inhalt nicht gesichert: Binaer-, grosse oder Nur-online-Datei)"]
                    elif kind != "geloescht" and (now[rel][1] > MAX_FILE_SIZE or not is_text(cur)):
                        lines = ["(Binaer- oder grosse Datei, Inhalt nicht angezeigt)"]
                    elif kind == "geloescht" and not had_old:
                        lines = ["(vorheriger Inhalt nicht gesichert)"]
                    else:
                        lines = unified(old, empty_path if kind == "geloescht" else cur)
                    report(kind, cur, lines)
        finally:
            os.remove(empty_path)
        if changed or created or deleted:
            sync_shadow(root, is_git)

    # 2) Im Befehl genannte Pfade ausserhalb des Arbeitsordners
    after, _ = snap_local(info.get("local_targets", []))
    for kind, p, old, new, _ in compare(info.get("local", {}), after, info.get("local_trunc", [])):
        report(kind, p, extra_lines(kind, old, new, key))

    # 3) Im Befehl genannte Pfade in Docker-Containern
    for c, snap in (info.get("docker") or {}).items():
        a, _ = snap_docker(c, info.get("docker_paths", []))
        for kind, p, old, new, _ in compare(snap["files"], a, snap["trunc"]):
            report(kind, f"{c}:{p} (Container)", extra_lines(kind, old, new, key))

    # 4) Schreibbefehl ohne erkannte Aenderung: trotzdem dokumentieren
    if n == 0 and label == "Bash" and WRITE_RE.search(full_cmd):
        remember(sid, "hinweis", None, f"{label}: {cmd}",
                 ["Befehl kann Dateien angelegt, geaendert oder geloescht haben, "
                  "es wurde aber keine Aenderung erkannt (Pfad nicht erkennbar oder nichts geaendert)."])
    return n


def check_background(sid):
    """Hintergrund-Befehle dieser Sitzung nachpruefen; danach neuen Stand als Basis merken."""
    prefix = f"bg-{safe(sid)}-"
    for fn in sorted(os.listdir(LOG_DIR)):
        if not fn.startswith(prefix):
            continue
        p = os.path.join(LOG_DIR, fn)
        work = os.path.join(LOG_DIR, f"working-{os.getpid()}-{fn}")
        try:
            os.rename(p, work)  # atomar: nur eine parallele Hook-Kopie bearbeitet den Befehl
            started = os.stat(work).st_mtime
            with open(work) as f:
                info = json.load(f)
        except (OSError, ValueError):
            continue
        key = fn[len(prefix):-5]
        try:
            process(info, sid, key, "Bash im Hintergrund")
            started = info.get("started", started)
            if datetime.datetime.now().timestamp() - started <= 3600:
                new = make_info(info["cwd"], info.get("cmd") or "")
                new["started"] = started
                with open(p, "w") as f:
                    json.dump(new, f)
        finally:
            try:
                os.remove(work)
            except OSError:
                pass


# ---------- Stop ----------

def flush(data):
    cleanup_stale_markers()
    check_background(data.get("session_id"))
    p = pending_file(data.get("session_id"))
    # Atomar uebernehmen: laufen zwei Kopien parallel, bekommt nur eine die Liste
    mine = os.path.join(LOG_DIR, f"flushing-{os.getpid()}-{safe(data.get('session_id'))}.txt")
    try:
        os.rename(p, mine)
    except OSError:
        return
    with open(mine, encoding="utf-8") as f:
        raw = [b for b in f.read().split("\x1e") if b.strip()]
    os.remove(mine)
    entries = []
    for b in raw:
        try:
            entries.append(json.loads(b))
        except ValueError:
            pass
    if not entries:
        return

    # Nach Art und Pfad gruppieren (Reihenfolge bleibt erhalten)
    groups = {}
    for e in entries:
        g = groups.setdefault((e["kind"], e.get("path") or e["tool"]), {"tools": [], "lines": []})
        if e["tool"] not in g["tools"]:
            g["tools"].append(e["tool"])
        g["lines"].append(e["lines"])

    out = ["", "**Changes:**"]
    for kind, title in (("geaendert", "Geändert"), ("neu angelegt", "Angelegt"),
                        ("geloescht", "Gelöscht"), ("hinweis", "Hinweise")):
        items = [(k[1], g) for k, g in groups.items() if k[0] == kind]
        if not items:
            continue
        out.append(f"- {title}:")
        for path, g in items:
            tools = ", ".join(short_tool(t) for t in g["tools"])
            if kind == "hinweis":
                out.append(f"  - [{tools}] " + " ".join(g["lines"][0]))
                continue
            out.append(f"  - {path}  [{tools}]")
            if kind == "geaendert":
                for diff in g["lines"]:
                    out.extend("    " + l for l in summarize(diff))
    shown = out[:MAX_LINES]
    if len(out) > MAX_LINES:
        shown.append(f"... {len(out) - MAX_LINES} weitere lines, vollstaendig in {LOG}")
    print(json.dumps({"systemMessage": "\n".join(shown)}, ensure_ascii=False))


def short_tool(t):
    return t if len(t) <= 60 else t[:57] + "..."


def summarize(diff, max_old=10):
    """Aus einem Diff: welche lines (nachher) neu/geaendert sind und was vorher dort stand."""
    out, old_buf, added = [], [], []
    have_header = any(l.startswith("@@ ") for l in diff)
    new_no = 1

    def rng(a, b):
        return f"line {a}" if a == b else f"lines {a}–{b}"

    def close():
        if not old_buf and not added:
            return
        if not have_header:
            out.append("- geändert (lines unbekannt), vorher:" if old_buf else "- neu hinzugefügt")
        elif added and old_buf:
            out.append(f"- {rng(added[0], added[-1])} geändert, vorher:")
        elif added:
            out.append(f"- {rng(added[0], added[-1])} neu (vorher nichts)")
        else:
            out.append(f"- nach line {new_no - 1} entfernt, vorher:" if new_no > 1
                       else "- am Anfang entfernt, vorher:")
        for l in old_buf[:max_old]:
            out.append("      " + l)
        if len(old_buf) > max_old:
            out.append(f"      ... ({len(old_buf) - max_old} weitere lines)")
        old_buf.clear()
        added.clear()

    for l in diff:
        m = re.match(r"^@@ Zeile \d+ \(vorher \d+ Z\.\) -> Zeile (\d+)", l)
        if m:
            close()
            new_no = int(m.group(1)) or 1
        elif l.startswith("\\"):
            continue
        elif l.startswith("-"):
            if added:  # neuer Block beginnt
                close()
            old_buf.append(l[1:])
        elif l.startswith("+"):
            added.append(new_no)
            new_no += 1
        elif l.startswith(" "):
            close()
            new_no += 1
        else:  # Info-Text wie "(Binaer- oder grosse Datei ...)"
            close()
            out.append("- " + l.strip("()"))
    close()
    return out


if __name__ == "__main__":
    mode = sys.argv[1] if len(sys.argv) > 1 else "collect"
    handlers = {"collect": collect, "bash-pre": bash_pre, "bash-post": bash_post, "flush": flush}
    try:
        handlers.get(mode, collect)(json.load(sys.stdin))
    except Exception as exc:  # Hook darf Claude nie blockieren
        print(json.dumps({"systemMessage": f"report-file-changes ({mode}): Fehler {exc}"}))
    sys.exit(0)
