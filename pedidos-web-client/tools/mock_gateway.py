"""Gateway simulado SOLO para desarrollar la Web y probar la coleccion Postman en local.
No reemplaza al Gateway real (18080): el Runner final debe ejecutarse contra el real."""
import json, re
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

PRECIOS = {"LAP-001": 4500.00, "MON-001": 380.00, "TEC-001": 120.50}
STOCK = {"LAP-001": 50, "MON-001": 50, "TEC-001": 50}

PEDIDOS = [
    {"pedidoId": 1, "cliente": "Ana Torres", "productoCodigo": "LAP-001", "total": 4500.00, "revisado": False, "observacion": None, "fechaRevision": None},
    {"pedidoId": 2, "cliente": "Luis Perez", "productoCodigo": "MON-001", "total": 380.00, "revisado": False, "observacion": None, "fechaRevision": None},
    {"pedidoId": 3, "cliente": "Marta Gil", "productoCodigo": "TEC-001", "total": 120.50, "revisado": True, "observacion": "Conforme", "fechaRevision": "2026-12-10T10:30:00"},
]

class H(BaseHTTPRequestHandler):
    def _send(self, code, data=None):
        body = b"" if data is None else json.dumps(data).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _json(self):
        n = int(self.headers.get("Content-Length", 0))
        try:
            return json.loads(self.rfile.read(n) or b"{}")
        except ValueError:
            return {}

    def do_GET(self):
        u = urlparse(self.path)
        if u.path == "/api/v1/reportes/revisiones":
            estado = parse_qs(u.query).get("estado", [""])[0].upper()
            if estado not in ("", "PENDIENTE", "REVISADO"):
                return self._send(400, {"error": "estado invalido"})
            lista = [p for p in PEDIDOS if estado == "" or (estado == "REVISADO") == p["revisado"]]
            return self._send(200, lista)
        if u.path == "/api/v1/reportes/estadisticas/revisiones":
            rev = sum(p["revisado"] for p in PEDIDOS); tot = len(PEDIDOS)
            return self._send(200, {"totalPedidos": tot, "totalRevisados": rev, "totalPendientes": tot - rev,
                                    "porcentajeRevisado": round(rev * 100 / tot, 2) if tot else 0})
        self._send(404, {"error": "no encontrado"})

    def do_POST(self):
        path = urlparse(self.path).path
        if path == "/api/v1/pedidos":
            b = self._json()
            cliente = (b.get("cliente") or "").strip()
            cod = b.get("productoCodigo")
            cant = b.get("cantidad")
            if not cliente or cod not in PRECIOS or not isinstance(cant, int) or cant <= 0:
                return self._send(400, {"error": "datos invalidos"})
            if STOCK[cod] < cant:
                return self._send(409, {"error": "stock insuficiente"})
            STOCK[cod] -= cant
            pid = max(p["pedidoId"] for p in PEDIDOS) + 1
            total = round(PRECIOS[cod] * cant, 2)
            PEDIDOS.append({"pedidoId": pid, "cliente": cliente, "productoCodigo": cod, "total": total,
                            "revisado": False, "observacion": None, "fechaRevision": None})
            return self._send(201, {"id": pid, "cliente": cliente, "productoCodigo": cod, "cantidad": cant, "total": total})
        m = re.fullmatch(r"/api/v1/pedidos/(\d+)/revisiones", path)
        if not m:
            return self._send(404, {"error": "no encontrado"})
        pid = int(m.group(1))
        obs = (self._json().get("observacion") or "").strip()
        if not obs:
            return self._send(400, {"error": "observacion obligatoria"})
        p = next((x for x in PEDIDOS if x["pedidoId"] == pid), None)
        if p is None:
            return self._send(404, {"error": "pedido inexistente"})
        if p["revisado"]:
            return self._send(409, {"error": "pedido ya revisado"})
        p.update(revisado=True, observacion=obs, fechaRevision=datetime.now().isoformat(timespec="seconds"))
        self._send(201, {"pedidoId": pid, "revisado": True, "observacion": obs, "fechaRevision": p["fechaRevision"]})

    def log_message(self, fmt, *args):
        print("[mock]", self.command, self.path, "->", args[1] if len(args) > 1 else "")

if __name__ == "__main__":
    print("Gateway simulado en http://localhost:18080  (Ctrl+C para detener)")
    ThreadingHTTPServer(("0.0.0.0", 18080), H).serve_forever()
