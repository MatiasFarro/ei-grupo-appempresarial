"""Integrante 3: une las partes de cada integrante en una sola colección para el Runner.

Uso:  python unir_colecciones.py
Lee   partes/*.postman_collection.json
Crea  EI-revisiones.postman_collection.json

El orden importa: Registro crea {{pedidoId}} y {{pedidoPendienteId}},
que luego usan Revisiones y Consultas.
"""
import json
from pathlib import Path

AQUI = Path(__file__).parent
ORDEN = [
    "integrante-2-registro",    # C1  crea los pedidos
    "integrante-1-revisiones",  # C2-C4 revisa / valida
    "integrante-4-consultas",   # C4-C5 listados y resumen
    "integrante-5-c7-extra",    # C7  Eureka, health, stock
]

carpetas = []
for nombre in ORDEN:
    archivo = AQUI / "partes" / f"{nombre}.postman_collection.json"
    if not archivo.exists():
        print(f"AVISO: falta {archivo.name}, se omite")
        continue
    carpetas.extend(json.loads(archivo.read_text(encoding="utf-8"))["item"])
    print(f"OK  {archivo.name}")

coleccion = {
    "info": {
        "_postman_id": "6f1c3b0e-4622-4e1a-9c2a-5e1000000001",
        "name": "4622 · EI · Revisión distribuida de pedidos",
        "description": (
            "Colección de la Evaluación Integral (NRC 4622). Ejecutar con el entorno 'EI-local' "
            "(baseGateway=http://localhost:18080) en el orden de las carpetas. Cada corrida crea sus "
            "propios pedidos, así que es repetible sin reiniciar MySQL; para recuperar stock usar "
            "inventario-service/database/02_reset_stock_demo.sql."
        ),
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "item": carpetas,
    # Respaldo por si se ejecuta sin entorno: el entorno EI-local tiene prioridad.
    "variable": [{"key": "baseGateway", "value": "http://localhost:18080"}],
}

salida = AQUI / "EI-revisiones.postman_collection.json"
salida.write_text(json.dumps(coleccion, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
total = sum(len(c["item"]) for c in carpetas)
print(f"\nColección unida: {salida.name}  ({len(carpetas)} carpetas, {total} solicitudes)")
