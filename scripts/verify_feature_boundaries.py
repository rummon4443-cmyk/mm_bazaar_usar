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
PROJECT_RE = re.compile(r'project\(\s*["\'](:[^"\']+)["\']\s*\)')
IMPORT_RE = re.compile(r"^\s*import\s+(?:static\s+)?([\w.]+)", re.MULTILINE)
PACKAGE_RE = re.compile(r"^\s*package\s+([\w.]+)", re.MULTILINE)
FORBIDDEN_DOMAIN = re.compile(
    r"(^|\.)(android|androidx|retrofit2|ktor|okhttp3|room|datastore)(\.|$)"
)
SOURCE_SUFFIXES = {".kt", ".java"}
SOURCE_SETS = ("src/main", "src/test", "src/androidTest")

errors: list[str] = []
modules: list[tuple[str, str, Path]] = []
package_owners: dict[str, tuple[str, str]] = {}

for feature_dir in sorted(FEATURE_ROOT.iterdir()):
    if not feature_dir.is_dir():
        continue
    feature = feature_dir.name
    for module_dir in sorted(feature_dir.iterdir()):
        if not module_dir.is_dir():
            continue
        match = re.fullmatch(r"(.+)-(domain|data|ui)", module_dir.name)
        if not match:
            continue
        module_feature, layer = match.groups()
        if module_feature != feature:
            errors.append(f"{module_dir.relative_to(ROOT)}: module name does not match feature directory")
            continue
        gradle = module_dir / "build.gradle.kts"
        if not gradle.exists():
            errors.append(f"{module_dir.relative_to(ROOT)}: missing build.gradle.kts")
            continue
        modules.append((feature, layer, module_dir))

        for source_root_name in SOURCE_SETS:
            source_root = module_dir / source_root_name
            if not source_root.exists():
                continue
            for source in source_root.rglob("*"):
                if source.suffix not in SOURCE_SUFFIXES:
                    continue
                source_text = source.read_text(encoding="utf-8", errors="replace")
                for package_name in PACKAGE_RE.findall(source_text):
                    package_owners[package_name] = (feature, layer)

# Resolve package ownership using longest-prefix matching so nested packages
# are attributed to the feature/layer that actually declares them.
for feature, layer, module_dir in modules:
    gradle = module_dir / "build.gradle.kts"
    gradle_text = gradle.read_text(encoding="utf-8")
    for dependency in PROJECT_RE.findall(gradle_text):
        if not dependency.startswith(":feature:"):
            continue
        parts = dependency.split(":")
        dependency_feature = parts[2] if len(parts) > 2 else ""
        if dependency_feature != feature:
            errors.append(
                f"{gradle.relative_to(ROOT)}: {layer} depends on another feature module {dependency}"
            )
        if layer == "domain":
            errors.append(
                f"{gradle.relative_to(ROOT)}: domain must not depend on feature module {dependency}"
            )

    for source_root_name in SOURCE_SETS:
        source_root = module_dir / source_root_name
        if not source_root.exists():
            continue
        for source in source_root.rglob("*"):
            if source.suffix not in SOURCE_SUFFIXES:
                continue
            source_text = source.read_text(encoding="utf-8", errors="replace")
            for imported in IMPORT_RE.findall(source_text):
                owners = [
                    (package, owner)
                    for package, owner in package_owners.items()
                    if imported == package or imported.startswith(package + ".")
                ]
                if owners:
                    package, (owner_feature, owner_layer) = max(owners, key=lambda item: len(item[0]))
                    if owner_feature != feature:
                        errors.append(
                            f"{source.relative_to(ROOT)}: imports {owner_feature} feature package {imported}"
                        )
                    if layer == "ui" and owner_layer == "data":
                        errors.append(
                            f"{source.relative_to(ROOT)}: UI layer imports data package {imported}"
                        )
                    if layer == "data" and owner_layer in {"ui", "data"} and owner_feature == feature and owner_layer == "ui":
                        errors.append(
                            f"{source.relative_to(ROOT)}: data layer imports UI package {imported}"
                        )
                if layer == "domain" and FORBIDDEN_DOMAIN.search(imported):
                    errors.append(
                        f"{source.relative_to(ROOT)}: domain imports platform/framework package {imported}"
                    )

if errors:
    print("FEATURE BOUNDARY CHECK FAILED")
    for error in sorted(set(errors)):
        print(f" - {error}")
    sys.exit(1)

print(
    f"FEATURE BOUNDARY CHECK PASSED: {len(modules)} feature modules scanned "
    "across main/test/androidTest source sets; no forbidden cross-feature or layer imports found."
)
