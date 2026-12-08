"""Bilan de la CI mobile : nombre de tests (rapport JSON de flutter test) et couverture par couche.

Usage : python3 tool/ci_summary.py test-results.json coverage/lcov.info >> "$GITHUB_STEP_SUMMARY"
Sort en erreur si aucun test n'a été exécuté (« aucun test » = échec).
"""

import json
import sys
from collections import defaultdict


def count_tests(path):
    totals = defaultdict(int)
    try:
        with open(path, encoding="utf-8") as fh:
            for line in fh:
                line = line.strip()
                if not line.startswith("{"):
                    continue
                event = json.loads(line)
                if event.get("type") != "testDone" or event.get("hidden"):
                    continue
                totals["tests"] += 1
                if event.get("skipped"):
                    totals["skipped"] += 1
                elif event.get("result") != "success":
                    totals["failed"] += 1
    except FileNotFoundError:
        pass
    return totals


# Logique métier (ENF-40, cible 70 %) : file, synchro, dépôts, client HTTP et outils du cœur. Les
# déclarations de tables drift (lib/data/local) ne s'exécutent pas : le code généré les remplace.
LOGIC = ("lib/core/", "lib/data/queue/", "lib/data/sync/", "lib/data/repositories/", "lib/data/remote/")


def coverage(path):
    layers = {"core": [0, 0], "data": [0, 0], "app": [0, 0], "ui": [0, 0]}
    logic = [0, 0]
    current = None
    in_logic = False
    try:
        with open(path, encoding="utf-8") as fh:
            for line in fh:
                line = line.strip()
                if line.startswith("SF:"):
                    source = line[3:].replace("\\", "/")
                    current = None
                    in_logic = False
                    if not source.endswith(".g.dart") and "/l10n/" not in source:
                        for name in layers:
                            if f"lib/{name}/" in source:
                                current = name
                        in_logic = any(part in source for part in LOGIC)
                elif line.startswith("DA:") and current:
                    hits = int(line[3:].split(",")[1])
                    layers[current][1] += 1
                    layers[current][0] += hits > 0
                    if in_logic:
                        logic[1] += 1
                        logic[0] += hits > 0
    except FileNotFoundError:
        pass
    return layers, logic


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    tests = count_tests(sys.argv[1])
    layers, logic = coverage(sys.argv[2])
    print("### Mobile — résultats des tests")
    print("| Tests | Échecs | Ignorés |")
    print("|---|---|---|")
    print(f"| {tests['tests']} | {tests['failed']} | {tests['skipped']} |")
    print()
    print("| Couche (hors code généré) | Lignes couvertes | Couverture |")
    print("|---|---|---|")
    for name, (hit, total) in layers.items():
        percent = f"{100 * hit / total:.0f} %" if total else "—"
        print(f"| lib/{name} | {hit}/{total} | {percent} |")
    hit, total = logic
    if total:
        print(f"| **Logique métier** (queue, sync, repositories, remote, core) | {hit}/{total} | **{100 * hit / total:.0f} %** |")
    if tests["tests"] == 0:
        print("\n**Aucun test exécuté.**")
        sys.exit(1)


if __name__ == "__main__":
    main()
