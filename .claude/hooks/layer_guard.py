"""PostToolUse hook (Edit, Write, MultiEdit): reports imports that break the layer rules right after an edit.

The Konsist architecture tests are the real gate; this hook gives the same feedback seconds after the edit instead of
minutes later in a test run. Rules (CLAUDE.md rules 2 and 3):

- `domain` is pure Kotlin. It may import other domain code, `core.domain` and `javax.inject`, and nothing from Android,
  Room, Retrofit, OkHttp, serialization or Hilt.
- `presentation` talks to the domain only: no `data` or `di` packages and no network or database code, neither the
  libraries nor `core.database` and `core.network`.
- `data` never imports `presentation`.
- A feature never imports another feature's `data`, `presentation` or `di`.
- `core` never imports a feature.
- Features never import each other in a cycle.
"""

import re
import sys
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

sys.path.insert(0, str(Path(__file__).resolve().parent))
import hook_io  # noqa: E402

ROOT_PACKAGE = "com.rosenlabs.shelf"
MAIN_SOURCE = re.compile(r"/src/main/(kotlin|java)/com/rosenlabs/shelf/(?P<rest>.+)\.kt$")
FEATURE_LAYER = re.compile(r"^feature/(?P<feature>[a-z0-9]+)/(?P<layer>data|domain|presentation|di)/")
IMPORT = re.compile(r"^\s*import\s+([\w.]+)", re.MULTILINE)
OWN_FEATURE_IMPORT = re.compile(rf"^{re.escape(ROOT_PACKAGE)}\.feature\.(?P<feature>[a-z0-9]+)\.(?P<layer>\w+)\.")
FEATURE_PACKAGE = re.compile(rf"^package\s+{re.escape(ROOT_PACKAGE)}\.feature\.(?P<feature>[a-z0-9]+)\.", re.MULTILINE)

FRAMEWORK_PREFIXES = (
    "android.", "androidx.", "dagger.", "retrofit2.", "okhttp3.", "kotlinx.serialization.", "coil3.", "com.google.",
)
PRESENTATION_FORBIDDEN_PREFIXES = (
    "retrofit2.", "okhttp3.", "androidx.room.", f"{ROOT_PACKAGE}.core.database.", f"{ROOT_PACKAGE}.core.network.",
)


def location(path: str) -> Optional[Tuple[str, Optional[str], Optional[str]]]:
    """Classifies a main-source Kotlin file as ("feature", feature, layer), ("core", None, None) or ("other", ...)."""
    match = MAIN_SOURCE.search(path.replace("\\", "/"))
    if not match:
        return None
    rest = match.group("rest")
    feature = FEATURE_LAYER.match(rest)
    if feature:
        return "feature", feature.group("feature"), feature.group("layer")
    if rest.startswith("core/"):
        return "core", None, None
    return "other", None, None


def import_violation(kind: str, feature: Optional[str], layer: Optional[str], imported: str) -> Optional[str]:
    own = OWN_FEATURE_IMPORT.match(imported)
    if kind == "core":
        if imported.startswith(f"{ROOT_PACKAGE}.feature."):
            return "core must not depend on a feature"
        return None
    if kind != "feature":
        return None
    if own and own.group("feature") != feature and own.group("layer") in ("data", "presentation", "di"):
        return f"a feature must not import another feature's {own.group('layer')}"
    if layer == "domain":
        if imported.startswith(FRAMEWORK_PREFIXES):
            return "domain must be pure Kotlin (no Android, Room, Retrofit, OkHttp, serialization or Hilt)"
        if own and own.group("layer") != "domain":
            return f"domain must not import {own.group('layer')}"
        if imported.startswith(f"{ROOT_PACKAGE}.core.") and not imported.startswith(f"{ROOT_PACKAGE}.core.domain."):
            return "domain may only use core.domain from core"
    if layer == "presentation":
        if own and own.group("layer") in ("data", "di"):
            return f"presentation must not import {own.group('layer')}; go through the domain"
        if imported.startswith(PRESENTATION_FORBIDDEN_PREFIXES):
            return "presentation must not use network or database code"
    if layer == "data" and own and own.group("layer") == "presentation":
        return "data must not import presentation"
    return None


def violations(path: str, source: str) -> List[str]:
    """One line per import of the file that breaks a layer rule."""
    where = location(path)
    if where is None:
        return []
    kind, feature, layer = where
    found = []
    for imported in IMPORT.findall(source):
        reason = import_violation(kind, feature, layer, imported)
        if reason:
            found.append(f"- `import {imported}`: {reason}")
    return found


def feature_dependencies(sources: Dict[str, str]) -> Dict[str, Set[str]]:
    """The other features each feature imports, from the sources of the main Kotlin files."""
    dependencies: Dict[str, Set[str]] = {}
    for source in sources.values():
        package = FEATURE_PACKAGE.search(source)
        if not package:
            continue
        feature = package.group("feature")
        used = dependencies.setdefault(feature, set())
        for imported in IMPORT.findall(source):
            other = OWN_FEATURE_IMPORT.match(imported)
            if other and other.group("feature") != feature:
                used.add(other.group("feature"))
    return dependencies


def feature_cycles(dependencies: Dict[str, Set[str]]) -> List[str]:
    """Each cycle between features, once, from its alphabetically first feature (as LayerRules.featureCycles)."""
    cycles: Set[str] = set()

    def walk(start: str, current: str, path: List[str]) -> None:
        for following in sorted(dependencies.get(current, set())):
            if following == start:
                cycles.add(" -> ".join(path + [start]))
            elif following > start and following not in path:
                walk(start, following, path + [following])

    for feature in sorted(dependencies):
        walk(feature, feature, [feature])
    return sorted(cycles)


def cycle_violations(path: str, source: str) -> List[str]:
    """The cycles between features that the edited file's feature is part of, reading every main Kotlin file."""
    where = location(path)
    if where is None or where[0] != "feature":
        return []
    normalized = path.replace("\\", "/")
    root = Path(normalized[: normalized.index("/src/main/") + len("/src/main/")])
    sources = {str(file).replace("\\", "/"): file.read_text(encoding="utf-8") for file in root.rglob("*.kt")}
    sources[normalized] = source
    feature = where[1]
    return [f"- features import each other: {cycle}" for cycle in feature_cycles(feature_dependencies(sources))
            if feature in cycle.split(" -> ")]


def main() -> None:
    data = hook_io.read_input()
    if data.get("tool_name") not in ("Edit", "Write", "MultiEdit"):
        return
    path = hook_io.native_path(str(data.get("tool_input", {}).get("file_path", "")))
    if not path.endswith(".kt"):
        return
    try:
        source = Path(path).read_text(encoding="utf-8")
    except OSError:
        return
    found = violations(path, source) + cycle_violations(path, source)
    if found:
        hook_io.block(
            f"{Path(path).name} breaks the layer rules (CLAUDE.md rules 2 and 3). Fix it before going on:\n"
            + "\n".join(found)
        )


if __name__ == "__main__":
    main()
