# Fixture stand-in for httpbin.org, used to capture the gBASIC baseline of
# examples/scratch/webclient_playground.bas (see docs/specs/WebclientPlayground.md).
# Status lines carry no reason phrase. /anything echoes X-Demo and the body.
import http.server, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))

class Handler(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *args):
        pass

    def _send(self, code, ctype, body):
        data = body.encode("utf-8")
        self.send_response_only(code, "")
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def _read(self):
        n = int(self.headers.get("Content-Length") or 0)
        return self.rfile.read(n).decode("utf-8")

    def do_GET(self):
        if self.path.startswith("/get"):
            self._send(200, "application/json", open(os.path.join(HERE, "get.json")).read())
        else:
            self._send(404, "text/html; charset=utf-8", "")

    def do_POST(self):
        body = self._read()
        if self.path == "/post":
            self._send(200, "application/json", open(os.path.join(HERE, "post.json")).read())
        elif self.path == "/anything":
            demo = self.headers.get("X-Demo", "")
            self._send(200, "application/json", '{"headers":{"X-Demo":"' + demo + '"},"json":' + body + '}')
        else:
            self._send(404, "text/html; charset=utf-8", "")

http.server.HTTPServer(("127.0.0.1", int(sys.argv[1])), Handler).serve_forever()
