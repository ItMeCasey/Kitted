#!/usr/bin/env python3
"""Pick the builds a workflow run needs, so unchanged versions are never built.

  plan_matrix.py build [--before SHA] [--sha SHA] [--merge-base] [--files F ...] [--all]

Writes `matrix=<json>`, `any=true|false` and `count=<n>` to $GITHUB_OUTPUT (and prints them).

How the layers share code (confirmed in neoforge-26.2/build.gradle):
  common/                  compiled into every layer
  kitted-api/              compiled into every layer, and built as its own jar
  version-<mc>/            compiled into the layers of that Minecraft version (version-26: every 26.x layer)
  neoforge-<mc>/, forge-<mc>/   the layer itself
Docs, branding, wiki, curseforge, scripts (development tools no job runs), .github and the root's documents never end up in a
jar, so they select nothing. A path that matches no rule selects every layer, and so does a diff that cannot be computed.
"""
import argparse
import json
import os
import re
import subprocess

# (layer folder, Java version). The other Minecraft versions are added here when they exist.
ALL = [("neoforge-26.2", 25), ("forge-26.2", 25), ("neoforge-26.3", 25), ("forge-26.3", 25)]
LAYERS = [layer for layer, _ in ALL]
ZERO = "0" * 40
IGNORED_DIRS = {"docs", "wiki", "branding", "curseforge", "scripts", "dist", "logs", "runs", "run", ".github"}
IGNORED_ROOT = re.compile(r"^([^/]+\.md|LICENSE|\.gitignore|\.gitattributes)$")


def select(path):
    """The set of layers a changed path affects, or None when the path is unknown (build everything)."""
    p = path.replace("\\", "/")
    if p.startswith("./"):
        p = p[2:]
    top = p.split("/")[0]
    if "/" not in p:
        return set() if IGNORED_ROOT.match(p) else None
    if top in IGNORED_DIRS:
        return set()
    if top in ("common", "kitted-api"):
        return set(LAYERS)
    m = re.match(r"^version-([^/]+)/", p)
    if m:
        # version-26 is shared by every 26.x build; version-1.21.1 is for that version only.
        want = m.group(1)
        return {layer for layer in LAYERS if layer.endswith("-" + want) or (want == "26" and re.search(r"-26\.", layer))}
    if top in LAYERS:
        return {top}
    return None


def pick_for_files(files):
    if files is None:
        return list(ALL)
    wanted = set()
    for f in files:
        got = select(f)
        if got is None:
            return list(ALL)
        wanted |= got
    return [m for m in ALL if m[0] in wanted]


def changed_files(before, sha, merge_base=False):
    if not before or before == ZERO:
        before, merge_base = sha + "^", False
    spec = [f"{before}...{sha}"] if merge_base else [before, sha]
    try:
        out = subprocess.run(["git", "diff", "--name-only", *spec], capture_output=True, text=True)
    except OSError:
        return None
    if out.returncode != 0:
        return None
    return [line.strip() for line in out.stdout.splitlines() if line.strip()]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["build"])
    ap.add_argument("--before")
    ap.add_argument("--sha", default="HEAD")
    ap.add_argument("--merge-base", action="store_true")
    ap.add_argument("--files", nargs="*", help="changed paths to use instead of asking git (for tests)")
    ap.add_argument("--all", action="store_true", help="every layer, for a manual run")
    args = ap.parse_args()
    if args.all:
        picked = list(ALL)
    else:
        files = args.files if args.files is not None else changed_files(args.before, args.sha, args.merge_base)
        picked = pick_for_files(files)
    matrix = {"include": [{"layer": layer, "java": java} for layer, java in picked]}
    lines = [f"matrix={json.dumps(matrix)}", f"any={'true' if picked else 'false'}", f"count={len(picked)}"]
    print("\n".join(lines))
    print("builds:", ", ".join(layer for layer, _ in picked) or "none")
    out = os.environ.get("GITHUB_OUTPUT")
    if out:
        with open(out, "a", encoding="utf-8") as fh:
            fh.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
