"""Runs the in-game client test of one build and reports it.

Usage: python scripts/client_tour.py [neoforge-26.2] [--mods jei|rei|bei]

Starts `gradlew runClient` with KITTED_SHOTS set through the isolated launcher, which runs the game muted on a hidden Windows
desktop, so its window and cursor cannot reach the person using the PC. The tour quits the game itself. Screenshots land in
<build>/run/screenshots.
"""
import argparse
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ISOLATED = (__import__("os").path.expanduser("~") + '\\.claude\\tools\\launch-isolated.ps1')
DESKTOP = "KittedTest"
LOG = Path(os.environ["LOCALAPPDATA"]) / "launch-isolated" / f"{DESKTOP}.log"
OPTIONS = ("soundCategory_master:0.0\npauseOnLostFocus:false\nonboardAccessibility:false\nskipMultiplayerWarning:true\n"
           "joinedFirstServer:true\ntutorialStep:none\nfullscreen:false\nguiScale:2\noverrideWidth:1280\noverrideHeight:720\nlang:en_us\n")
DONE = "KITTED-SHOTS DONE"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("build", nargs="?", default="neoforge-26.2")
    parser.add_argument("--mods", default="", help="recipe viewer to load too")
    parser.add_argument("--timeout", type=int, default=420)
    parser.add_argument("--playtest", action="store_true", help="the scripted play session instead of the screenshot tour")
    parser.add_argument("--scale", type=int, default=0, help="GUI scale; 2 by default, 1 with a viewer so that it has room")
    args = parser.parse_args()
    folder = ROOT / args.build
    run = folder / "run"
    run.mkdir(exist_ok=True)
    scale = args.scale or (1 if args.mods else 2)
    (run / "options.txt").write_text(OPTIONS.replace("guiScale:2", f"guiScale:{scale}"))
    shutil.rmtree(run / "screenshots", ignore_errors=True)

    gradle = ('"C:\\Program Files\\Git\\usr\\bin\\bash.exe" ' + __import__("os").path.expanduser("~").replace("\\", "/") + '/.claude/tools/gradle-slot.sh ./gradlew')
    if args.mods == "bei":
        jars = sorted((ROOT.parent / "BEI/versions/mc26.2/neoforge/build/libs").glob("bei-neoforge-26.2-*.jar"),
                      key=lambda p: p.stat().st_mtime)
        mods = f' -PbeiJar="{jars[-1]}"'
    else:
        mods = f" -PdevMods={args.mods}" if args.mods else ""
    env = "KITTED_PLAYTEST" if args.playtest else "KITTED_SHOTS"
    done = "PLAYTEST DONE" if args.playtest else DONE
    prefix = "PLAYTEST" if args.playtest else "KITTED-SHOTS"
    viewer = f'set "KITTED_VIEWER={args.mods}"&& ' if args.mods else ""
    command = f'cd /d "{folder}" && {viewer}set "{env}=1"&& {gradle} runClient --no-daemon -PdevTools{mods}'
    state = LOG.with_suffix(".json")
    state.unlink(missing_ok=True)
    launcher = subprocess.Popen(["powershell", "-NoProfile", "-File", ISOLATED, "-Run", "-Desktop", DESKTOP, "-WorkDir", str(ROOT),
                                 "-RunDir", str(run), "-Command", command, "-WaitMinutes", "60"],
                                stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    def lines():
        return LOG.read_bytes().decode("utf-8", errors="replace").splitlines() if LOG.exists() else []

    try:
        # The launcher may queue behind another project's client; its state file appears when ours starts.
        waited = time.time()
        while not state.exists() and launcher.poll() is None and time.time() - waited < 3660:
            time.sleep(5)
        began = time.time()
        while time.time() - began < args.timeout:
            time.sleep(3)
            text = lines()
            if any(done in line or "BUILD FAILED" in line or "Crash report saved" in line for line in text):
                time.sleep(15)
                break
    finally:
        text = lines()
        subprocess.run(["powershell", "-NoProfile", "-File", ISOLATED, "-Kill", "-Desktop", DESKTOP, "-WorkDir", str(ROOT)],
                       capture_output=True)
        if launcher.poll() is None:
            launcher.kill()

    (run / f"client_tour{args.mods}.log").write_text("\n".join(text), encoding="utf-8")
    for line in text:
        if prefix in line:
            print(line[line.index(prefix):])
    shots = sorted(p.name for p in (run / "screenshots").glob("*.png"))
    print(f"{len(shots)} screenshots")
    if args.mods:
        shutil.copytree(run / "screenshots", run / f"screenshots-{args.mods}", dirs_exist_ok=True)
    ok = any(f"{done} failures=0" in line for line in text)
    print("TOUR PASS" if ok else "TOUR FAIL")
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
