#!/usr/bin/env python3
"""Static guard for MMBazaarUser feature-module dependency boundaries.

Run from the repository root:
    python3 scripts/verify_feature_boundaries.py
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FEATURE_ROOT = ROOT / "feature"
FEATURES = {
    path.name for path in FEATURE_ROOT.iterdir()
    if path.is_dir()
}
LAYER_RE = re.compile(r"^([a-z0-9-]+)-(domain|data|ui)$")
PROJECT_RE = re.compile(r'project\(["\'](:[^"\']+)["\']\)')
IMPORT_RE = re.compile(r"^\s*import\s+(?:static\s+)?([\w.]+)", re.MULTILINE)
FORBIDDEN_DOMAIN = re.compile(
    r"(^|\.)(android|androidx|retrofit2|io\.ktor|okhttp3|"
    r"androidx\.room|androidx\.datastore)(\.|$)"
)

errors: list[str] = []
checked_modules = 0

for feature_dir in sorted(FEATURE_ROOT.iterdir()):
    if not feature_dir.is_dir():
        continue
    feature = feature_dir.name
    for module_dir in sorted(feature_dir.iterdir()):
        if not module_dir.is_dir():
            continue
        match = LAYER_RE.match(module_dir.name)
        if not match:
            continue
        module_feature, layer = match.groups()
        if module_feature != feature:
            errors.append(f"{module_dir}: module name does not match feature directory")
            continue

        gradle = module_dir / "build.gradle.kts"
        if not gradle.exists():
            errors.append(f"{module_dir}: missing build.gradle.kts")
            continue
        checked_modules += 1
        gradle_text = gradle.read_text(encoding="utf-8")

        for dependency in PROJECT_RE.findall(gradle_text):
            if dependency.startswith(":feature:"):
                parts = dependency.split(":")
                dependency_feature = parts[2] if len(parts) > 2 else ""
                if dependency_feature != feature:
                    errors.append(
                        f"{gradle.relative_to(ROOT)}: {layer} depends on "
                        f"another feature module {dependency}"
                    )

        source_roots = [module_dir / "src" / "main"]
        for source_root in source_roots:
            if not source_root.exists():
                continue
            for source in source_root.rglob("*"):
                if source.suffix not in {".kt", ".java"}:
                    continue
                text = source.read_text(encoding="utf-8", errors="replace")
                for imported in IMPORT_RE.findall(text):
                    for other in FEATURES - {feature}:
                        if imported.startswith(f"com.mmbazaar.user.{other}."):
                            errors.append(
                                f"{source.relative_to(ROOT)}: imports another "
                                f"feature's implementation package {imported}"
                            )
                            break
                    if layer == "ui" and ".data." in imported:
                        errors.append(
                            f"{source.relative_to(ROOT)}: UI layer imports data package {imported}"
                        )
                    if layer == "domain" and FORBIDDEN_DOMAIN.search(imported):
                        errors.append(
                            f"{source.relative_to(ROOT)}: domain imports platform/framework "
                            f"package {imported}"
                        )

if errors:
    print("FEATURE BOUNDARY CHECK FAILED")
    for error in sorted(set(errors)):
        print(f" - {error}")
    sys.exit(1)

print(
    f"FEATURE BOUNDARY CHECK PASSED: {checked_modules} feature modules scanned; "
    "no cross-feature Gradle dependencies or source imports found."
)
