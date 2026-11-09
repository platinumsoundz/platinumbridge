#!/usr/bin/env python3
"""Generate deterministic Markdown and JSON navigation indexes for PlatinumBridge.

Run:   python tools/project_index.py --write
Check: python tools/project_index.py --check

The outputs are navigation aids, not proof of runtime wiring.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT_MD = ROOT / "docs" / "generated" / "PROJECT_INDEX.md"
OUT_JSON = ROOT / "docs" / "generated" / "PROJECT_INDEX.json"
EXCLUDED_PARTS = {".git", ".gradle", "build", ".idea", "server", "libs", "out", "run"}
JAVA_ROOTS = [ROOT / "src" / "main" / "java", ROOT / "src" / "test" / "java"]
DOC_ROOT = ROOT / "docs"
SECRET_KEY = re.compile(r"(password|secret|token|api.?key|credential|private.?key)", re.I)


def files_under(path: Path, suffix: str | None = None) -> list[Path]:
    if not path.exists():
        return []
    result = []
    for item in path.rglob("*"):
        if not item.is_file() or any(part in EXCLUDED_PARTS for part in item.parts):
            continue
        if suffix is None or item.name.endswith(suffix):
            result.append(item)
    return sorted(result, key=lambda item: item.as_posix().lower())


def rel(path: Path) -> str:
    return path.relative_to(ROOT).as_posix()


def java_info(path: Path) -> tuple[str, list[str]]:
    body = path.read_text(encoding="utf-8", errors="replace")
    package = re.search(r"^\s*package\s+([\w.]+)\s*;", body, re.M)
    pattern = (
        r"^\s*(?:(?:public|protected|private)\s+)?"
        r"(?:(?:abstract|final|sealed|non-sealed|static)\s+)*"
        r"(?:class|interface|enum|record)\s+(\w+)"
    )
    types = re.findall(pattern, body, re.M)
    return package.group(1) if package else "(default)", types or [path.stem]


def read_config_entries(config_files: list[Path], source_text: dict[Path, str]) -> list[dict]:
    entries = []
    for config in config_files:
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
            key = key.strip().strip("'""")
            if not re.fullmatch(r"[A-Za-z0-9_.-]+", key):
                continue
            while stack and stack[-1][0] >= indent:
                stack.pop()
            stack.append((indent, key))
            if not value.strip():
                continue
            dotted = ".".join(part for _, part in stack)
            matches = [
                rel(source)
                for source, body in source_text.items()
                if key.lower() in body.lower()
                or key.lower().replace("_", "-") in body.lower()
            ]
            entries.append({
                "file": rel(config),
                "key": dotted,
                "value": "[REDACTED]" if SECRET_KEY.search(dotted) else value.strip(),
                "source_matches": matches[:8],
                "source_matches_are_heuristic": True,
            })
    return entries


def collect() -> dict:
    main = files_under(JAVA_ROOTS[0], ".java")
    tests = files_under(JAVA_ROOTS[1], ".java")
    docs = files_under(DOC_ROOT, ".md")
    resources = files_under(ROOT / "src" / "main" / "resources")
    workflows = files_under(ROOT / ".github" / "workflows")
    source_text = {
        path: path.read_text(encoding="utf-8", errors="replace")
        for path in main
    }

    source_files = []
    module_candidates = []
    service_candidates = []
    for path in main:
        package, types = java_info(path)
        source_files.append({"path": rel(path), "package": package, "types": types})
        for type_name in types:
            if type_name.endswith("Module"):
                module_candidates.append({"name": type_name, "path": rel(path)})
            if type_name.endswith(("Service", "Provider", "Registry", "Store", "Repository")):
                service_candidates.append({"name": type_name, "path": rel(path)})

    config_files = [path for path in resources if path.suffix in {".yml", ".yaml"}]
    config_entries = read_config_entries(config_files, source_text)
    test_files = []
    for path in tests:
        package, types = java_info(path)
        test_files.append({"path": rel(path), "package": package, "types": types})

    return {
        "schema_version": 1,
        "counts": {
            "main_java_files": len(main),
            "test_java_files": len(tests),
            "markdown_documents": len(docs),
            "main_resources": len(resources),
            "github_workflows": len(workflows),
            "configuration_entries": len(config_entries),
        },
        "source_files": source_files,
        "test_files": test_files,
        "module_candidates": module_candidates,
        "service_candidates": service_candidates,
        "configuration": config_entries,
        "documentation": [rel(path) for path in docs],
        "resources": [rel(path) for path in resources],
        "workflows": [rel(path) for path in workflows],
        "interpretation_limits": [
            "Type and package extraction is regex-based, not a complete Java parser.",
            "Module/service candidates are inferred from names; registration and readiness must be checked in source.",
            "Configuration source matches are heuristic text matches, not proof of ownership or validation.",
            "The index does not construct a complete call graph, dependency graph, or test coverage report.",
            "Generated output, IDE state, runtime server files and binary libraries are excluded.",
            "Secret-like configuration values are redacted in the index.",
        ],
    }


def render_markdown(data: dict) -> str:
    counts = data["counts"]
    lines = [
        "# Generated PlatinumBridge Project Index",
        "",
        "> Generated by tools/project_index.py. Navigation aid only; inspect source and tests before making claims. Do not edit by hand.",
        "",
        f"- Main Java files: **{counts['main_java_files']}**",
        f"- Test Java files: **{counts['test_java_files']}**",
        f"- Markdown documents: **{counts['markdown_documents']}**",
        f"- Main resources: **{counts['main_resources']}**",
        f"- GitHub workflows: **{counts['github_workflows']}**",
        f"- Configuration entries: **{counts['configuration_entries']}**",
        "",
        "## Main source map",
        "",
        "| Package | Type(s) | File |",
        "|---|---|---|",
    ]
    for item in data["source_files"]:
        names = ", ".join(item["types"])
        lines.append(f"| {item['package']} | {names} | [{item['path']}](../../{item['path']}) |")

    lines += ["", "## Automated tests", "", "| Test type(s) | Package | File |", "|---|---|---|"]
    for item in data["test_files"]:
        names = ", ".join(item["types"])
        lines.append(f"| {names} | {item['package']} | [{item['path']}](../../{item['path']}) |")

    lines += [
        "", "## Module candidates", "",
        "> Names are inferred from Java type names ending in Module; verify registration and runtime readiness in source.",
        "", "| Candidate | File |", "|---|---|",
    ]
    for item in data["module_candidates"]:
        lines.append(f"| {item['name']} | [{item['path']}](../../{item['path']}) |")

    lines += [
        "", "## Shared service / provider candidates", "",
        "> Naming-based navigation only; this is not a dependency graph.",
        "", "| Candidate | File |", "|---|---|",
    ]
    for item in data["service_candidates"]:
        lines.append(f"| {item['name']} | [{item['path']}](../../{item['path']}) |")

    lines += [
        "", "## Configuration keys", "",
        "| File | Key | Default / configured value | Source files mentioning key |",
        "|---|---|---|---|",
    ]
    for item in data["configuration"]:
        matches = ", ".join(
            f"[{Path(path).name}](../../{path})"
            for path in item["source_matches"]
        ) or "No direct source text match"
        lines.append(f"| {item['file']} | {item['key']} | {item['value']} | {matches} |")

    lines += ["", "## Documentation", ""]
    for path in data["documentation"]:
        doc_path = Path(path).relative_to("docs").as_posix()
        lines.append(f"- [{Path(path).name}](../{doc_path})")

    lines += ["", "## Resources and workflows", "", "### Main resources"]
    lines.extend(f"- {path}" for path in data["resources"])
    lines += ["", "### GitHub workflows"]
    lines.extend(f"- [{Path(path).name}](../../{path})" for path in data["workflows"])

    lines += ["", "## Interpretation limits", ""]
    lines.extend(f"- {limit}" for limit in data["interpretation_limits"])
    lines += ["", "Machine-readable companion: [PROJECT_INDEX.json](PROJECT_INDEX.json).", ""]
    return "\n".join(lines)


def outputs() -> tuple[str, str]:
    data = collect()
    markdown = render_markdown(data)
    machine = json.dumps(data, indent=2, sort_keys=True) + "\n"
    return markdown, machine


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
        print(f"Wrote {OUT_MD.relative_to(ROOT)}")
        print(f"Wrote {OUT_JSON.relative_to(ROOT)}")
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
