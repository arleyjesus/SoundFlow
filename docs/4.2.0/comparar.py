"""Recalcula las cifras del informe con Python 3 y la biblioteca estándar."""
import json
from pathlib import Path
from statistics import median


def analizar(datos, prefijo, sufijos):
    grupo = [datos[prefijo + caso] for caso in sufijos]
    total = sum(v["total"] for v in grupo)
    tardios = sum(v["tardios"] for v in grupo)
    for valor in grupo:
        assert valor["red"] is (sufijos != ("S", "S2"))
        assert 0 <= valor["tardios"] <= valor["total"]
        assert abs(100 * valor["tardios"] / valor["total"] - valor["tardiosPct"]) < 0.011
        if sufijos == "PQ":
            assert valor["toques"] == 100
    return {
        "alimentación": "red" if grupo[0]["red"] else "batería",
        "P95 por muestra (ms)": [v["p95ms"] for v in grupo],
        "mediana de P95": median(v["p95ms"] for v in grupo),
        "tardíos": f"{tardios}/{total}",
        "tardíos (%)": round(100 * tardios / total, 2),
        "PSS mediana (MiB)": round(median(v["pssMiB"] for v in grupo), 2),
        "CPU media ponderada (% de un núcleo)": round(
            sum(v["cpuUnNucleoPct"] * v["segundosAndroid"] for v in grupo)
            / sum(v["segundosAndroid"] for v in grupo), 1
        ),
        "RAM libre mínima de las muestras (MiB)": min(v["libreMiB"] for v in grupo),
    }


if __name__ == "__main__":
    datos = json.loads(Path(__file__).with_name("RENDIMIENTO.json").read_text(encoding="utf8"))
    for sufijos in ("Idle", "ABC", "PQ", "N", ("S", "S2")):
        print(sufijos)
        candidata = "acEq49" if sufijos == ("S", "S2") else "acV"
        for nombre, prefijo in (("4.1.3", "acRed48"), ("4.2.0", candidata)):
            serie = (sufijos,) if sufijos == "Idle" else sufijos
            print(nombre, analizar(datos, prefijo, serie))
