#!/usr/bin/env python3
"""Static checks for the local PlatinumBridge copy (no JDK required).

This is NOT a build: it cannot compile Java or run JUnit. It verifies the
invariants that previously drifted between docs, build files and source:
JAR name agreement, accepted branches, no 5 Sleeves coupling in the new
recovery-mailbox package, balanced braces / package-path agreement for the
new sources, and that the local source tree's completeness is reported
honestly (the local copy is a partial download).
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
failures = []
notes = []


def check(label, ok, detail=""):
    print(("ok  - " if ok else "FAIL- ") + label + (f" ({detail})" if detail else ""))
    if not ok:
        failures.append(label)


build_gradle = (ROOT / "build.gradle").read_text()
build_sh = (ROOT / "build.sh").read_text()
check("Gradle archiveBaseName is PlatinumBridge",
      "archiveBaseName.set('PlatinumBridge')" in build_gradle)
check("build.sh expects PlatinumBridge-0.1.0-test.jar",
      'JAR_NAME="PlatinumBridge-0.1.0-test.jar"' in build_sh)
check("build.sh accepts master and feature/standalone-core",
      'BRANCHES="master feature/standalone-core"' in build_sh)
check("Java toolchain target is 25", "JavaLanguageVersion.of(25)" in build_gradle)

new_sources = sorted((ROOT / "src/main/java/com/platinum/core/tombstone/recovery").glob("*.java")) \
    + sorted((ROOT / "src/test/java/com/platinum/core/tombstone/recovery").glob("*.java"))
check("recovery-mailbox sources present", len(new_sources) == 4, f"{len(new_sources)} files")
for path in new_sources:
    text = path.read_text()
    rel = path.relative_to(ROOT)
    pkg = re.search(r"^package\s+([\w.]+);", text, re.M)
    # src/main/java/com/platinum/... -> com.platinum... ; src/test/java/... likewise
    expected = ".".join(rel.parts[3:-1])
    check(f"{rel.name}: package matches path", bool(pkg) and pkg.group(1) == expected,
          pkg.group(1) if pkg else "no package")
    check(f"{rel.name}: braces balanced", text.count("{") == text.count("}"))
    check(f"{rel.name}: no Bukkit/Paper coupling in model",
          "org.bukkit" not in text and "io.papermc" not in text)
    check(f"{rel.name}: no 5 Sleeves coupling",
          not re.search(r"sleeve", text, re.I) or "no 5 Sleeves" in text)

main_java = list((ROOT / "src/main/java").rglob("*.java"))
test_java = list((ROOT / "src/test/java").rglob("*.java")) if (ROOT / "src/test").exists() else []
resources = list((ROOT / "src/main/resources").rglob("*")) if (ROOT / "src/main/resources").exists() else []
notes.append(f"local tree: {len(main_java)} main Java files, {len(test_java)} test files, "
             f"{len([r for r in resources if r.is_file()])} resource files "
             "(partial download: packages after core/explorer, resources and the "
             "pre-existing test tree are absent locally, so a full Gradle build "
             "cannot be proven from this copy)")
check("gradle wrapper jar present", (ROOT / "gradle/wrapper/gradle-wrapper.jar").exists())
if not (ROOT / "gradlew").exists():
    notes.append("gradlew script absent in this local copy: build.sh/CI invoke "
                 "./gradlew, so it must come from the full repo before any build")

for note in notes:
    print("note- " + note)
print(f"{'FAIL' if failures else 'ok'} - static check: {len(failures)} failure(s)")
sys.exit(1 if failures else 0)
