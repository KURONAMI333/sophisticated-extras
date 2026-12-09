"""Sophisticated Extras のアイコン（R1 の A: SS の木のアップグレード札に「+」）を書き出す。

素材は Sophisticated Storage 1.21.1-1.6.2 の textures/item/upgrade_base.png（branding/src_upgrade_base.png）。
16px の札に 1px 単位で「+」を置き、整数倍の最近傍で拡大する。色は本体のマグネット札の最暗色。
台帳: _work/storage-search-2026-11/logo/CAMPAIGN_LEDGER.md
"""
from pathlib import Path
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
GLYPH = (56, 43, 24, 255)
PLUS = [(x, y) for x in (7, 8) for y in range(4, 12)] + [(x, y) for y in (7, 8) for x in range(4, 12)]

card = Image.open(HERE / "src_upgrade_base.png").convert("RGBA")
for p in PLUS:
    card.putpixel(p, GLYPH)

for size in (512, 256, 128, 64):
    card.resize((size, size), Image.NEAREST).save(HERE / f"sophisticatedextras_icon_{size}.png")

logo = card.resize((256, 256), Image.NEAREST)
for res in ("common", "forge-1.20.1", "fabric-1.20.1", "neoforge-26.3"):
    logo.save(ROOT / res / "src/main/resources/logo.png")
