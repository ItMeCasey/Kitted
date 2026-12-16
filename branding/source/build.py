"""Writes banners.html from Barely Questing's stage and pixel font plus Kitted's assets, and renders them with headless Chrome.

Run from the repository root after make_icon.py: python branding/source/build.py
"""
import subprocess
import tempfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
OUT = HERE.parent / "banners"
SRC = HERE.parents[2] / "BarelyQuesting" / "branding" / "source" / "banners.html"
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"

TAIL = r"""
function half(c) { c.style.width = c.width / 2 + "px"; c.style.height = c.height / 2 + "px"; return c; }
function el(tag, attrs = {}, ...kids) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) k === "style" ? (e.style.cssText = v) : e.setAttribute(k, v);
  for (const k of kids) e.append(k);
  return e;
}
function iconImg(px) { return el("img", {class: "icon", src: "../icon/icon_512.png", width: px, height: px}); }
function shot(name, w) { return el("img", {src: "../../docs/frames/" + name + ".png",
  style: `width:${w}px;border:3px solid var(--edge);border-radius:6px;box-shadow:0 18px 40px rgba(0,0,0,.5);image-rendering:pixelated`}); }
function pills(list, size) { return el("div", {class: "meta", style: "gap:" + size / 2 + "px"},
  ...list.map((t, i) => el("span", {class: "pill" + (i ? "" : " on"), style: `font-size:${size}px;padding:${size / 4}px ${size * .75}px`}, t))); }
const ASSETS = {
  banner: [800, 150, (r) => {
    r.style.cssText += "display:flex;align-items:center;gap:24px;padding:0 28px";
    r.append(iconImg(104));
    r.append(el("div", {style: "display:flex;flex-direction:column;align-items:flex-start;gap:11px;flex:1"},
      half(pixelText("Kitted", 11)),
      el("div", {class: "tag", style: "font-size:16px"}, "Clothing and accessory slots. ", el("b", {}, "You choose what shows.")),
      pills(["Fabric + Forge + NeoForge", "1.20.1 to 26.3", "Slot API"], 11)));
  }],
  social: [1280, 640, (r) => {
    r.style.cssText += "display:flex;flex-direction:column;align-items:center;justify-content:center;gap:28px;text-align:center";
    r.append(iconImg(220), pixelText("Kitted", 12),
      el("div", {class: "tag"}, "Clothing and accessory slots for Minecraft."));
  }],
  features: [1920, 1080, (r) => {
    r.style.cssText += "display:flex;flex-direction:column;align-items:center;justify-content:center;gap:48px";
    r.append(el("div", {style: "display:flex;align-items:center;gap:36px"}, iconImg(130),
      el("div", {style: "display:flex;flex-direction:column;gap:16px"}, pixelText("Kitted", 10),
        el("div", {class: "tag"}, "A popover beside the inventory you already know"))));
    r.append(shot("inventory", 1180));
  }],
  looks: [1920, 1080, (r) => {
    r.style.cssText += "display:flex;flex-direction:column;align-items:center;justify-content:center;gap:48px";
    r.append(el("div", {style: "display:flex;align-items:center;gap:36px"}, iconImg(130),
      el("div", {style: "display:flex;flex-direction:column;gap:16px"}, pixelText("Armor, clothing or nothing", 6),
        el("div", {class: "tag"}, "Per body part. Armor keeps protecting you"))));
    r.append(shot("world", 1180));
  }],
};
for (const [k, label] of Object.entries({features: "Features", makers: "Pack and mod makers", settings: "Settings", compat: "Compatibility", faq: "FAQ"})) {
  ASSETS["h_" + k] = [800, 46, (r) => {
    r.style.cssText += "display:flex;align-items:center;gap:14px;padding:0 16px;border-top:2px solid var(--gold)";
    r.append(iconImg(30), half(pixelText(label, 5)));
  }];
}
const [w, h, build] = ASSETS[location.hash.slice(1) || "banner"];
const root = document.getElementById("root");
root.className = "stage";
root.style.cssText = `width:${w}px;height:${h}px`;
build(root);
</script>
</body>
</html>
"""
src = SRC.read_text(encoding="utf8")
head = src[:src.index("// ---------- sprites (original) ----------")].replace("Barely Questing", "Kitted")
(HERE / "banners.html").write_text(head + TAIL, encoding="utf8")

assets = {"banner": (800, 150, 2), "social": (1280, 640, 1), "features": (1920, 1080, 1), "looks": (1920, 1080, 1),
          **{f"h_{k}": (800, 46, 2) for k in ("features", "makers", "settings", "compat", "faq")}}
OUT.mkdir(parents=True, exist_ok=True)
page = (HERE / "banners.html").as_uri()
with tempfile.TemporaryDirectory(prefix="kitted-chrome-", ignore_cleanup_errors=True) as profile:
    for name, (w, h, scale) in assets.items():
        target = OUT / f"{name}.png"
        win_h = max(h, 400)
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--force-device-scale-factor={scale}",
                        "--allow-file-access-from-files", f"--user-data-dir={profile}", "--virtual-time-budget=2000",
                        f"--window-size={w},{win_h}", f"--screenshot={target}", f"{page}#{name}"],
                       check=True, capture_output=True, timeout=90)
        if win_h != h:
            with Image.open(target) as im:
                cropped = im.crop((0, 0, w * scale, h * scale))
                cropped.load()
            cropped.save(target, optimize=True)
        print("wrote", target.name)
