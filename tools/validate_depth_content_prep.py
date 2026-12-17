#!/usr/bin/env python3
"""Static checks: depth content descriptors (2026-12-17).
applied=false/unwired; chapter/quest/rig/clip shapes; CC0 slots
empty-held with provenance. No runtime, packaging or deploy claim."""
import json, pathlib, sys
ROOT = pathlib.Path(__file__).resolve().parent.parent
data = json.loads((ROOT / "docs/depth-content-descriptors.json").read_text())
md = (ROOT / "docs/DEPTH_CONTENT_PREP_2026-12-17.md").read_text()
errors, checks = [], 0
def check(cond, msg):
    global checks; checks += 1
    if not cond: errors.append(msg)

check(data["specId"] == "depth-content-prep-v1", "spec id")
check(data["applied"] is False, "applied stays false")
check(data["runtimeEligible"] is False, "runtimeEligible stays false")
check(data["wired"] is False, "wired stays false")
check(data["chapterFlow"]["stages"] == [
    "locked", "briefing", "gathering", "repair", "route-choice",
    "turn-in", "claim", "complete"], "chapter stages")
check("exactly-once" in data["chapterFlow"]["claimRule"], "exactly-once claim")
check("never a paid balance" in data["chapterFlow"]["claimRule"], "no paid balance")
check(len(data["rigSockets"]) == 14, "14 rig sockets")
check(len(set(data["rigSockets"])) == 14, "socket ids unique")
check(data["rigRules"]["faceSource"] == "approved-master-only", "face master-only")
check(len(data["animationClips"]) == 10, "10 animation clips")
check(all(c["durationMs"] > 0 for c in data["animationClips"]), "clip durations")
check(len(data["assetSlots"]) == 10, "10 asset slots")
check(all(s["status"] == "empty-held" for s in data["assetSlots"]),
      "slots empty-held")
policy = data["assetPolicy"]
check(policy["allowedLicences"] == ["CC0-1.0"], "CC0 only")
check(policy["download"] is False, "no downloads")
check(policy["rawRestrictedPacksShip"] is False, "restricted raw never ships")
check(policy["mastersShip"] is False, "masters never ship")
check(len(policy["provenanceFields"]) == 7, "7 provenance fields")
check("applied=false" in md and "not playtested" in md, "honesty note in doc")

if errors:
    print("DEPTH CONTENT PREP: FAIL"); [print(" -", e) for e in errors]; sys.exit(1)
print(f"platinumbridge-depth-prep checks={checks} pass applied=false")
print("Static only: no runtime registration, packaging or deploy claim.")
