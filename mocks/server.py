"""Attrappen (Mocks) der externen Dienste für die Studie.

Ersetzt in Tests die echten Dienste, damit Referenz und KI-Variante unter gleichen,
reproduzierbaren Bedingungen laufen, ohne Zugangsdaten und ohne Kosten:

  DocuWare  (Dokumentablage)        /DocuWare/Platform/...   /identity/...
  natif.ai  (Rechnungsextraktion)   /idp/processing/...

Nur Python-Standardbibliothek. Start: python3 mocks/server.py [port]  (Standard 8090).
Jeder Aufruf wird protokolliert (stdout), damit Tests nachvollziehbar sind.

Welche Extraktion zurückkommt, hängt vom Dokument ab: enthält Dateiname oder Inhalt den Namen
einer Datei aus fixtures/idp/ (ohne .json), wird diese geliefert, sonst rechnung-standard.json.
Passende Test-PDFs liegen in testdokumente/.
"""
import email.parser
import email.policy
import itertools
import json
import re
import sys
import uuid
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 8090
BASE = f"http://localhost:{PORT}"
FIXTURES = Path(__file__).parent / "fixtures" / "idp"
DEFAULT_FIXTURE = "rechnung-standard"

documents = {}          # DocuWare: id -> (name, content type, bytes)
doc_ids = itertools.count(1001)
processings = {}        # natif.ai: processing id -> fixture name


def parse_multipart(content_type, body):
    """Liefert die Teile eines multipart/form-data-Bodys als Liste (name, filename, type, bytes)."""
    msg = email.parser.BytesParser(policy=email.policy.HTTP).parsebytes(
        b"Content-Type: " + content_type.encode() + b"\r\n\r\n" + body)
    return [(p.get_param("name", header="content-disposition"), p.get_filename(),
             p.get_content_type(), p.get_payload(decode=True) or b"")
            for p in msg.iter_parts()]


def fixture_for(filename, content=b""):
    """Fixture, deren Name im Dateinamen oder im Dateiinhalt vorkommt (Test-PDFs in testdokumente/)."""
    text = (filename or "").lower() + " " + content.decode("latin-1").lower()
    for f in sorted(FIXTURES.glob("*.json"), key=lambda f: -len(f.stem)):
        if f.stem in text:
            return f.stem
    return DEFAULT_FIXTURE


class Handler(BaseHTTPRequestHandler):
    server_version = "BA-Mock/1.0"

    def log_message(self, fmt, *args):
        sys.stdout.write(f"{datetime.now():%H:%M:%S} {fmt % args}\n")
        sys.stdout.flush()

    def send(self, status, payload=None, content_type="application/json", raw=None):
        data = raw if raw is not None else json.dumps(payload, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def body(self):
        return self.rfile.read(int(self.headers.get("Content-Length") or 0))

    # ---------------------------------------------------------------- GET
    def do_GET(self):
        url = urlparse(self.path)
        path, query = url.path, parse_qs(url.query)

        if path == "/DocuWare/Platform/Home/IdentityServiceInfo":
            return self.send(200, {"IdentityServiceUrl": f"{BASE}/identity", "RefreshTokenSupported": True})
        if path == "/identity/.well-known/openid-configuration":
            return self.send(200, {"issuer": f"{BASE}/identity",
                                   "token_endpoint": f"{BASE}/identity/connect/token"})
        if path == "/DocuWare/Platform/WebClient/Integration":
            doc = documents.get(int((query.get("did") or ["0"])[0] or 0))
            if not doc:
                return self.send(404, raw=b"Dokument nicht gefunden (Mock)", content_type="text/plain")
            return self.send(200, raw=doc[2], content_type=doc[1])

        m = re.fullmatch(r"/idp/processing/results/([^/]+)", path)
        if m:
            if not self.authorized():
                return
            fixture = processings.get(m.group(1))
            if fixture is None:
                return self.send(404, {"detail": "Unknown processing id (mock)"})
            result = json.loads((FIXTURES / f"{fixture}.json").read_text(encoding="utf-8"))
            return self.send(200, {"processing_id": m.group(1), "workflow_id": "mock",
                                   "workflow_name": "Mock Rechnungsextraktion",
                                   "available_results": ["extractions"], "extractions": result})

        self.send(404, {"detail": f"Mock kennt {path} nicht"})

    # --------------------------------------------------------------- POST
    def do_POST(self):
        url = urlparse(self.path)
        path = url.path
        body = self.body()

        if path == "/identity/connect/token":
            return self.send(200, {"access_token": "mock-token", "token_type": "Bearer",
                                   "expires_in": 3600, "scope": "docuware.platform"})

        m = re.fullmatch(r"/DocuWare/Platform/FileCabinets/([^/]+)/Documents", path)
        if m:
            if not self.headers.get("Authorization", "").startswith("Bearer "):
                return self.send(401, {"Message": "Unauthorized (mock)"})
            # Der Client schickt zuerst die Indexdaten als JSON-Teil, danach die Datei.
            files = [p for p in parse_multipart(self.headers["Content-Type"], body)
                     if p[1] and p[2] != "application/json"]
            name, ctype, content = (files[0][1], files[0][2], files[0][3]) if files else ("document", "application/octet-stream", body)
            doc_id = next(doc_ids)
            documents[doc_id] = (name, ctype, content)
            return self.send(200, {"Id": doc_id, "FileCabinetId": m.group(1), "Title": name,
                                   "ContentType": ctype, "FileSize": len(content), "TotalPages": 1,
                                   "SectionCount": 1, "Sections": [],
                                   "CreatedAt": datetime.now(timezone.utc).isoformat()})

        m = re.fullmatch(r"/idp/processing/([^/]+)", path)
        if m:
            if not self.authorized():
                return
            files = [p for p in parse_multipart(self.headers["Content-Type"], body) if p[1]]
            processing_id = str(uuid.uuid4())
            processings[processing_id] = fixture_for(*(files[0][1], files[0][3]) if files else ("",))
            # 202 = noch in Bearbeitung, wie natif.ai bei wait_for=0; das Ergebnis kommt über /results.
            return self.send(202, {"processing_id": processing_id, "workflow_id": m.group(1)})

        self.send(404, {"detail": f"Mock kennt {path} nicht"})

    def authorized(self):
        if not self.headers.get("Authorization", "").startswith("ApiKey "):
            self.send(401, {"detail": "Missing API key (mock)"})
            return False
        return True


if __name__ == "__main__":
    print(f"Mock-Dienste auf {BASE} (DocuWare, natif.ai); Fixtures: {', '.join(f.stem for f in FIXTURES.glob('*.json'))}", flush=True)
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
