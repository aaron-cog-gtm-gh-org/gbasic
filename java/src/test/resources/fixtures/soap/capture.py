#!/usr/bin/env python3
"""Records the native gBASIC soap library's exchanges with tests/soap/service.py
(spyne), as replay fixtures for org.gbasic.migration.stdlib.SoapTest.

Run from the repository root after `make gbasic`:
    python3 -I java/src/test/resources/fixtures/soap/capture.py OUT_DIR
It starts the spyne service, puts a recording proxy in front of it, runs the
gBASIC SOAP test programs through the proxy, and writes:
    exchanges.jsonl   one line per HTTP exchange (port numbers as {{PORT}})
    <program>.out     each native program's stdout (the oracle)
    cases.json        the calls tier's cases (tests/soap/calls.py gen 200 20261130)
    service.pem       the signing service's public certificate (wsse)
    clock.txt         when the wsse tier ran (signed answers carry their time)
Keys are made by openssl for the run and only the service's public
certificate is kept. Every value sent is synthetic test text."""
import http.client, json, os, re, subprocess, sys, tempfile, threading, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROOT = os.getcwd()
OUT = os.path.abspath(sys.argv[1])
os.makedirs(OUT, exist_ok=True)
work = tempfile.mkdtemp(prefix="soap_capture.")
lock = threading.Lock()
log = []

def start_service(rec, env=None):
    os.makedirs(rec, exist_ok=True)
    p = subprocess.Popen([sys.executable, "-I", "tests/soap/service.py", rec], stdout=subprocess.PIPE,
                         env=dict(os.environ, **(env or {})), text=True)
    return p, int(p.stdout.readline())

def proxy(target, tag):
    class H(BaseHTTPRequestHandler):
        def log_message(self, *a):
            pass
        def handle_one(self, method):
            n = int(self.headers.get("Content-Length") or 0)
            body = self.rfile.read(n) if n else b""
            c = http.client.HTTPConnection("127.0.0.1", target, timeout=60)
            hdrs = {k: v for k, v in self.headers.items() if k.lower() not in ("connection",)}
            c.request(method, self.path, body=body, headers=hdrs)
            r = c.getresponse()
            data = r.read()
            with lock:
                log.append({"tier": tag, "method": method, "path": self.path,
                            "headers": {k.lower(): v for k, v in self.headers.items()
                                        if k.lower() in ("content-type", "soapaction", "authorization")},
                            "body": body.decode("utf-8"), "status": r.status,
                            "content_type": r.getheader("Content-Type", ""), "response": data.decode("utf-8"),
                            "ports": [self.server.server_port, target]})
            self.send_response(r.status)
            self.send_header("Content-Type", r.getheader("Content-Type", ""))
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
        def do_GET(self):
            self.handle_one("GET")
        def do_POST(self):
            self.handle_one("POST")
    srv = ThreadingHTTPServer(("127.0.0.1", 0), H)
    threading.Thread(target=srv.serve_forever, daemon=True).start()
    return srv

def run(name, args):
    env = dict(os.environ, GBASIC_PATH="stdlib")
    r = subprocess.run(["./gbasic"] + args, capture_output=True, text=True, env=env, timeout=600)
    with open(os.path.join(OUT, name + ".out"), "w", newline="\n") as f:
        f.write(r.stdout)
    if r.stderr:
        with open(os.path.join(OUT, name + ".err"), "w", newline="\n") as f:
            f.write(r.stderr)
    print(name, "exit", r.returncode, "lines", r.stdout.count("\n"))

procs = []
s1, p1 = start_service(work + "/rec"); procs.append(s1)
x1 = proxy(p1, "main")
q = str(x1.server_port)
run("soap_test", ["tests/soap/soap_test.bas", q, work + "/rec"])
run("wsdl_test", ["tests/soap/wsdl_test.bas", q])
for i, (w, port) in enumerate([("http://127.0.0.1:" + q + "/soap11?wsdl", "-"), ("http://127.0.0.1:" + q + "/soap12?wsdl", "-"),
                               ("tests/soap/wsdl/dotnet.wsdl", "BasicHttpBinding_ICustomerService"),
                               ("tests/soap/wsdl/dotnet.wsdl", "WSHttpBinding_ICustomerService"),
                               ("http://127.0.0.1:" + q + "/files/dotnet.wsdl", "BasicHttpBinding_ICustomerService"),
                               ("tests/soap/wsdl/java.wsdl", "-")]):
    run("describe_%d" % i, ["tests/soap/describe.bas", w, port])
cases = subprocess.run([sys.executable, "-I", "tests/soap/calls.py", "gen", "200", "20261130"], capture_output=True, text=True).stdout
with open(os.path.join(OUT, "cases.json"), "w", newline="\n") as f:
    f.write(cases)
run("calls", ["tests/soap/calls.bas", q, os.path.join(OUT, "cases.json")])
s2, p2 = start_service(work + "/rec2"); procs.append(s2)
x2 = proxy(p2, "invoke")
run("invoke_test", ["tests/soap/invoke_test.bas", str(x2.server_port), work + "/rec2"])
for who in ("client", "service", "other"):
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-keyout", f"{work}/{who}.key",
                    "-out", f"{work}/{who}.pem", "-days", "2", "-subj", f"/CN={who}"], capture_output=True, check=True)
s3, p3 = start_service(work + "/rec3", {"SOAP_SIGN_KEY": work + "/service.key", "SOAP_SIGN_CERT": work + "/service.pem",
                                        "OTHER_SOAP_SIGN_KEY": work + "/other.key", "OTHER_SOAP_SIGN_CERT": work + "/other.pem"})
procs.append(s3)
x3 = proxy(p3, "wsse")
with open(os.path.join(OUT, "clock.txt"), "w") as f:
    f.write(time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()) + "\n")
run("wsse_test", ["tests/soap/wsse_test.bas", str(x3.server_port), work + "/rec3", work + "/client.key", work + "/client.pem",
                  work + "/service.pem", work + "/other.key"])
with open(work + "/service.pem") as f, open(os.path.join(OUT, "service.pem"), "w") as g:
    g.write(f.read())
for p in procs:
    p.kill()

def tidy(text, ports):
    for p in ports:
        text = text.replace("127.0.0.1:%d" % p, "127.0.0.1:{{PORT}}")
    return text
with open(os.path.join(OUT, "exchanges.jsonl"), "w", newline="\n") as f:
    for e in log:
        ports = e.pop("ports")
        for k in ("path", "body", "response"):
            e[k] = tidy(e[k], ports)
        e["headers"] = {k: tidy(v, ports) for k, v in e["headers"].items()}
        f.write(json.dumps(e, ensure_ascii=False) + "\n")
for name in os.listdir(OUT):
    if name.endswith(".out"):
        path = os.path.join(OUT, name)
        text = open(path).read()
        for x in (x1, x2, x3):
            text = text.replace("127.0.0.1:%d" % x.server_port, "127.0.0.1:{{PORT}}")
        text = re.sub(re.escape(work), "{{WORK}}", text)
        open(path, "w", newline="\n").write(text)
print("exchanges", len(log))
