#!/usr/bin/env python3
"""Generate deterministic PlatinumBridge path-based navigation indexes.

Run: python tools/project_index.py --write
Check: python tools/project_index.py --check

This is a navigation aid, not a Java parser, dependency graph or runtime proof.
"""
from __future__ import annotations
import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT_MD = ROOT / "docs/generated/PROJECT_INDEX.md"
OUT_JSON = ROOT / "docs/generated/PROJECT_INDEX.json"
EXCLUDED = {".git", ".gradle", "build", ".idea", "server", "libs", "out", "run"}
SECRET = re.compile(r"(password|secret|token|api.?key|credential|private.?key)", re.I)

def files_under(path: Path, suffix: str | None = None) -> list[Path]:
    if not path.exists():
        return []
    return sorted(
        (p for p in path.rglob("*") if p.is_file()
         and not any(part in EXCLUDED for part in p.parts)
         and (suffix is None or p.name.endswith(suffix))),
        key=lambda p: p.as_posix().lower(),
    )

def rel(path: Path) -> str:
    return path.relative_to(ROOT).as_posix()

def java_info(path: Path) -> dict:
    parts = path.relative_to(ROOT).parts
    index = parts.index("java")
    return {"path": rel(path), "package": ".".join(parts[index + 1:-1]) or "(default)", "file": path.stem}

def read_config(paths: list[Path]) -> list[dict]:
    result = []
    for config in paths:
        stack: list[tuple[int, str]] = []
        for raw in config.read_text(encoding="utf-8", errors="replace").splitlines():
            if not raw.strip() or raw.lstrip().startswith("#"):
                continue
            indent = len(raw) - len(raw.lstrip(" "))
            line = raw.strip()
            if line.startswith("- "):
                line = line[2:].strip()
            if ":" not in line:
                continue
            key, _, value = line.partition(":")
            key = key.strip().strip("'\\\"")
            if not re.fullmatch(r"[A-Za-z0-9_.-]+", key):
                continue
            while stack and stack[-1][0] >= indent:
                stack.pop()
            stack.append((indent, key))
            if not value.strip():
                continue
            dotted = ".".join(part for _, part in stack)
            result.append({
                "file": rel(config), "key": dotted,
                "value": "[REDACTED]" if SECRET.search(dotted) else value.strip(),
                "source_matches": [], "source_matches_are_heuristic": False,
            })
    return result

def collect() -> dict:
    main = files_under(ROOT / "src/main/java", ".java")
    tests = files_under(ROOT / "src/test/java", ".java")
    docs = files_under(ROOT / "docs", ".md")
    resources = files_under(ROOT / "src/main/resources")
    workflows = files_under(ROOT / ".github/workflows")
    jars = sorted((p.name for p in (ROOT / "libs").glob("*.jar") if p.is_file()), key=str.lower)
    source = [java_info(p) for p in main]
    test = [java_info(p) for p in tests]
    modules = [{"name": x["file"], "path": x["path"]} for x in source if x["file"].endswith("Module")]
    suffixes = ("Service", "Provider", "Registry", "Store", "Repository")
    services = [{"name": x["file"], "path": x["path"]} for x in source if x["file"].endswith(suffixes)]
    config = read_config([p for p in resources if p.suffix in {".yml", ".yaml"}])
    limits = [
        "Java type names are inferred from filenames; the source files are not parsed.",
        "Packages are inferred from source directory paths.",
        "Module and service candidates are filename-based; registration and runtime readiness must be checked in source.",
        "Configuration entries are parsed from config.yml using a lightweight indentation heuristic; this is not a complete YAML parser.",
        "The index does not construct a call graph, dependency graph, or test coverage report.",
        "Generated output, IDE state, runtime server files and binary libraries are excluded from source maps; reference JAR filenames are listed separately.",
        "Secret-like configuration values are redacted in the index.",
    ]
    return {
        "schema_version": 2,
        "index_method": "Git tree path inventory; filenames and package paths are navigation hints, not parsed Java declarations.",
        "counts": {"main_java_files": len(main), "test_java_files": len(tests), "markdown_documents": len(docs),
                   "main_resources": len(resources), "github_workflows": len(workflows),
                   "configuration_entries": len(config), "reference_jars": len(jars)},
        "source_files": source, "test_files": test, "module_candidates": modules,
        "service_candidates": services, "configuration": config,
        "documentation": [rel(p) for p in docs], "resources": [rel(p) for p in resources],
        "workflows": [rel(p) for p in workflows], "reference_jars": jars,
        "interpretation_limits": limits,
    }

def render(data: dict) -> str:
    c = data["counts"]
    lines = [
        "# Generated PlatinumBridge Project Index", "",
        "> Generated from repository paths by tools/project_index.py. Navigation aid only; inspect source and tests before making claims. Do not edit by hand.", "",
        f"- Main Java files: **{c['main_java_files']}**", f"- Test Java files: **{c['test_java_files']}**",
        f"- Markdown documents: **{c['markdown_documents']}**", f"- Main resources: **{c['main_resources']}**",
        f"- GitHub workflows: **{c['github_workflows']}**", f"- Configuration entries: **{c['configuration_entries']}**",
        f"- Reference JARs (not build dependencies): **{c['reference_jars']}**", "",
        "## Main source map", "", "| Package | File | Path |", "|---|---|---|",
    ]
    for x in data["source_files"]:
        lines.append(f"| {x['package']} | {x['file']} | [{x['path']}](../../{x['path']}) |")
    lines += ["", "## Automated tests", "", "| Package | File | Path |", "|---|---|---|"]
    for x in data["test_files"]:
        lines.append(f"| {x['package']} | {x['file']} | [{x['path']}](../../{x['path']}) |")
    lines += ["", "## Module candidates", "", "> Filename-based candidates only; verify registration and runtime readiness in source.", "", "| Candidate | File |", "|---|---|"]
    for x in data["module_candidates"]:
        lines.append(f"| {x['name']} | [{x['path']}](../../{x['path']}) |")
    lines += ["", "## Shared service / provider candidates", "", "> Filename-based navigation only; this is not a dependency graph.", "", "| Candidate | File |", "|---|---|"]
    for x in data["service_candidates"]:
        lines.append(f"| {x['name']} | [{x['path']}](../../{x['path']}) |")
    lines += ["", "## Configuration keys", "", "| File | Key | Default / configured value |", "|---|---|---|"]
    for x in data["configuration"]:
        lines.append(f"| {x['file']} | {x['key']} | {x['value']} |")
    lines += ["", "## Documentation", ""]
    for p in data["documentation"]:
        lines.append(f"- [{Path(p).name}](../{Path(p).relative_to('docs').as_posix()})")
    lines += ["", "## Resources and workflows", "", "### Main resources"]
    lines.extend(f"- {p}" for p in data["resources"])
    lines += ["", "### GitHub workflows"]
    lines.extend(f"- [{Path(p).name}](../../{p})" for p in data["workflows"])
    lines += ["", "## Retained reference JARs", "", "> These are not declared as Gradle dependencies and must not be bundled without licence and provenance review."]
    lines.extend(f"- {p}" for p in data["reference_jars"])
    lines += ["", "## Interpretation limits", ""]
    lines.extend(f"- {x}" for x in data["interpretation_limits"])
    lines += ["", "Machine-readable companion: [PROJECT_INDEX.json](PROJECT_INDEX.json).", ""]
    return "\n".join(lines)

def outputs() -> tuple[str, str]:
    data = collect()
    return render(data), json.dumps(data, indent=2, sort_keys=True) + "\n"

def main() -> None:
    parser = argparse.ArgumentParser()
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--write", action="store_true")
    group.add_argument("--check", action="store_true")
    args = parser.parse_args()
    markdown, machine = outputs()
    if args.write:
        OUT_MD.parent.mkdir(parents=True, exist_ok=True)
        OUT_MD.write_text(markdown, encoding="utf-8")
        OUT_JSON.write_text(machine, encoding="utf-8")
        print(f"Wrote {OUT_MD.relative_to(ROOT)} and {OUT_JSON.relative_to(ROOT)}")
        return
    stale = []
    if not OUT_MD.exists() or OUT_MD.read_text(encoding="utf-8") != markdown:
        stale.append(OUT_MD.relative_to(ROOT).as_posix())
    if not OUT_JSON.exists() or OUT_JSON.read_text(encoding="utf-8") != machine:
        stale.append(OUT_JSON.relative_to(ROOT).as_posix())
    if stale:
        print("Project index is missing or stale: " + ", ".join(stale))
        print("Run: python tools/project_index.py --write")
        raise SystemExit(1)
    print("Project Markdown and JSON indexes are current.")

if __name__ == "__main__":
    main()
