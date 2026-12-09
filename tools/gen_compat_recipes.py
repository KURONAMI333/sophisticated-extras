#!/usr/bin/env python3
"""他MODの木のチェスト・樽から SS のチェスト・樽を作るレシピを生成する。

本体 Sophisticated Storage 1.21.1-1.6.2 の Quark 向け変換レシピ
(oak_chest_from_quark_oak_chest.json) の形を写す:
shapeless [他MODの箱 + minecraft:lever] -> sophisticatedstorage:chest/barrel、
結果に components sophisticatedstorage:wood_type を付ける。

結果の wood_type は元の木がバニラの木ならその木、MOD 独自の木なら oak。

対象アイテム ID は各 MOD の 1.21.1 実 JAR (assets/<modid>/models/item と lang) で
確かめた物だけを下の表に置く。出所は表のコメント参照。

使い方: python3 tools/gen_compat_recipes.py
出力先: common/src/main/resources/data/sophisticatedextras/recipe/（1.21.1）
      fabric-1.20.1/src/main/resources/data/sophisticatedextras/recipes/（1.20.1 Fabric。1.20.1 は recipes/ を読む）
      forge-1.20.1/src/main/resources/data/sophisticatedextras/recipes/（1.20.1 Forge）

1.20.1 版は本体がデータコンポーネントを持たないため、結果の木は NBT
{woodType:"<wood>"} で付ける（本体 1.20.1 の oak_chest.json と同じ形）。
対象は 1.20.1 Fabric 版の実 JAR で確かめた物だけ:
- Carved Wood 1.9.7-E Fabric 1.20.1 (Modrinth CJqM1pDd): 1.21.1 版と同じ23件
  （chest 12種・barrel 11種、spruce_barrel は無い、pale_oak は MOD 独自扱い -> oak）
- More Chest Variants 1.5.6 Fabric (Modrinth 4RTlXzWr、game_versions に 1.20.1):
  modid lolmcv、chest 11種（樽は無い）
- Woodworks: 1.20.1 は forge/neoforge のみで Fabric 版が無いため外す（3.0.2 を確認）
- Ars Nouveau: 1.20.1 は forge/neoforge のみで Fabric 版が無いため外す（4.12.7 を確認）
"""

import json
from pathlib import Path

VANILLA_WOODS = {
    "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
    "mangrove", "cherry", "bamboo", "crimson", "warped",
}

# (modid, item_path, kind, wood_of_item, source)
# kind: "chest" -> sophisticatedstorage:chest / "barrel" -> sophisticatedstorage:barrel
# wood_of_item: 元の箱の木。VANILLA_WOODS にあれば wood_type はそのまま、無ければ oak。
TARGETS = [
    # Carved Wood 1.9.8-B (CF 8845880 NeoForge / 8845882 Fabric, 1.21.1)
    # models/item と lang en_us で確認。spruce_barrel は存在しない。pale_oak は MOD 独自扱い -> oak
    ("carved_wood", "oak_chest", "chest", "oak", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "spruce_chest", "chest", "spruce", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "birch_chest", "chest", "birch", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "jungle_chest", "chest", "jungle", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "acacia_chest", "chest", "acacia", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "dark_oak_chest", "chest", "dark_oak", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "mangrove_chest", "chest", "mangrove", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "cherry_chest", "chest", "cherry", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "bamboo_chest", "chest", "bamboo", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "crimson_chest", "chest", "crimson", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "warped_chest", "chest", "warped", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "pale_oak_chest", "chest", "pale_oak", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "oak_barrel", "barrel", "oak", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "birch_barrel", "barrel", "birch", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "jungle_barrel", "barrel", "jungle", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "acacia_barrel", "barrel", "acacia", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "dark_oak_barrel", "barrel", "dark_oak", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "mangrove_barrel", "barrel", "mangrove", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "cherry_barrel", "barrel", "cherry", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "bamboo_barrel", "barrel", "bamboo", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "crimson_barrel", "barrel", "crimson", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "warped_barrel", "barrel", "warped", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),
    ("carved_wood", "pale_oak_barrel", "barrel", "pale_oak", "Carved Wood 1.9.8-B Neo/Fabric 1.21.1"),

    # More Chest Variants 1.5.15+1.21.1-Neo (CF 7310871, NeoForge のみ。1.21.1 の Fabric ファイル無し)
    # modid lolmcv。models/item と lang で確認。樽は無い。
    ("lolmcv", "oak_chest", "chest", "oak", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "spruce_chest", "chest", "spruce", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "birch_chest", "chest", "birch", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "jungle_chest", "chest", "jungle", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "acacia_chest", "chest", "acacia", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "dark_oak_chest", "chest", "dark_oak", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "mangrove_chest", "chest", "mangrove", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "cherry_chest", "chest", "cherry", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "bamboo_chest", "chest", "bamboo", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "crimson_chest", "chest", "crimson", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),
    ("lolmcv", "warped_chest", "chest", "warped", "More Chest Variants 1.5.15+1.21.1-Neo (NeoForge)"),

    # Woodworks 4.0.2 (CF 7118286, 1.21.1 NeoForge jar)。models/item と lang で確認。樽・bamboo_chest は無い。
    ("woodworks", "oak_chest", "chest", "oak", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "spruce_chest", "chest", "spruce", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "birch_chest", "chest", "birch", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "jungle_chest", "chest", "jungle", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "acacia_chest", "chest", "acacia", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "dark_oak_chest", "chest", "dark_oak", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "mangrove_chest", "chest", "mangrove", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "cherry_chest", "chest", "cherry", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "crimson_chest", "chest", "crimson", "Woodworks 4.0.2 (1.21.1 NeoForge)"),
    ("woodworks", "warped_chest", "chest", "warped", "Woodworks 4.0.2 (1.21.1 NeoForge)"),

    # Ars Nouveau 5.13.3 (1.21.1 NeoForge jar)。models/item/archwood_chest.json で確認。
    # archwood は MOD 独自の木 -> oak。樽は無い (Repository はチェストでないため除く)。
    ("ars_nouveau", "archwood_chest", "chest", "archwood", "Ars Nouveau 5.13.3 (1.21.1 NeoForge)"),
]

RESULT_ID = {"chest": "sophisticatedstorage:chest", "barrel": "sophisticatedstorage:barrel"}


def wood_type_of(wood: str) -> str:
    return wood if wood in VANILLA_WOODS else "oak"


def recipe_name(modid: str, item_path: str, kind: str, wood_type: str) -> str:
    return f"{wood_type}_{kind}_from_{modid}_{item_path}"


def build_recipe(modid: str, item_path: str, kind: str, wood_type: str) -> dict:
    item_id = f"{modid}:{item_path}"
    result_id = RESULT_ID[kind]
    return {
        "neoforge:conditions": [
            {"type": "neoforge:item_exists", "item": item_id},
            {
                "type": "sophisticatedcore:item_enabled",
                "itemRegistryName": result_id,
            },
        ],
        "fabric:load_conditions": [
            {"condition": "fabric:all_mods_loaded", "values": [modid]},
        ],
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [
            {"item": item_id},
            {"item": "minecraft:lever"},
        ],
        "result": {
            "components": {"sophisticatedstorage:wood_type": wood_type},
            "count": 1,
            "id": result_id,
        },
    }


# 1.20.1 Fabric 版の実 JAR で確かめた対象だけを置く（根拠は冒頭のdocstring）。
TARGETS_1201 = [
    # Carved Wood 1.9.7-E Fabric 1.20.1（models/item で確認。spruce_barrel は無い）
    ("carved_wood", "oak_chest", "chest", "oak", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "spruce_chest", "chest", "spruce", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "birch_chest", "chest", "birch", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "jungle_chest", "chest", "jungle", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "acacia_chest", "chest", "acacia", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "dark_oak_chest", "chest", "dark_oak", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "mangrove_chest", "chest", "mangrove", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "cherry_chest", "chest", "cherry", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "bamboo_chest", "chest", "bamboo", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "crimson_chest", "chest", "crimson", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "warped_chest", "chest", "warped", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "pale_oak_chest", "chest", "pale_oak", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "oak_barrel", "barrel", "oak", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "birch_barrel", "barrel", "birch", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "jungle_barrel", "barrel", "jungle", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "acacia_barrel", "barrel", "acacia", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "dark_oak_barrel", "barrel", "dark_oak", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "mangrove_barrel", "barrel", "mangrove", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "cherry_barrel", "barrel", "cherry", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "bamboo_barrel", "barrel", "bamboo", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "crimson_barrel", "barrel", "crimson", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "warped_barrel", "barrel", "warped", "Carved Wood 1.9.7-E Fabric 1.20.1"),
    ("carved_wood", "pale_oak_barrel", "barrel", "pale_oak", "Carved Wood 1.9.7-E Fabric 1.20.1"),

    # More Chest Variants 1.5.6 Fabric（1.20.1 対応を宣言。models/item で確認。樽は無い）
    ("lolmcv", "oak_chest", "chest", "oak", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "spruce_chest", "chest", "spruce", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "birch_chest", "chest", "birch", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "jungle_chest", "chest", "jungle", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "acacia_chest", "chest", "acacia", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "dark_oak_chest", "chest", "dark_oak", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "mangrove_chest", "chest", "mangrove", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "cherry_chest", "chest", "cherry", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "bamboo_chest", "chest", "bamboo", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "crimson_chest", "chest", "crimson", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
    ("lolmcv", "warped_chest", "chest", "warped", "More Chest Variants 1.5.6 Fabric (1.20.1)"),
]


def build_recipe_1201(modid: str, item_path: str, kind: str, wood_type: str) -> dict:
    item_id = f"{modid}:{item_path}"
    result_id = RESULT_ID[kind]
    return {
        "fabric:load_conditions": [
            {"condition": "fabric:all_mods_loaded", "values": [modid]},
            {
                "condition": "sophisticatedcore:item_enabled",
                "itemRegistryName": result_id,
            },
        ],
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [
            {"item": item_id},
            {"item": "minecraft:lever"},
        ],
        "result": {
            "item": result_id,
            "count": 1,
            "nbt": '{woodType:"' + wood_type + '"}',
        },
    }


# Forge 1.20.1 版。本体同梱の acacia_chest_from_quark_acacia_chest.json の形を写す。
# conditions の forge:item_exists と sophisticatedcore:item_enabled を持ち、
# 結果の wood は NBT {woodType:"<wood>"}。
TARGETS_FORGE_1201 = [
    # Carved Wood 1.9.7-E Forge 1.20.1（models/item と lang で確認。spruce_barrel は無し、pale_oak は MOD 独自扱い -> oak）
    ("carved_wood", "oak_chest", "chest", "oak", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "spruce_chest", "chest", "spruce", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "birch_chest", "chest", "birch", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "jungle_chest", "chest", "jungle", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "acacia_chest", "chest", "acacia", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "dark_oak_chest", "chest", "dark_oak", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "mangrove_chest", "chest", "mangrove", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "cherry_chest", "chest", "cherry", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "bamboo_chest", "chest", "bamboo", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "crimson_chest", "chest", "crimson", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "warped_chest", "chest", "warped", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "pale_oak_chest", "chest", "pale_oak", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "oak_barrel", "barrel", "oak", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "birch_barrel", "barrel", "birch", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "jungle_barrel", "barrel", "jungle", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "acacia_barrel", "barrel", "acacia", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "dark_oak_barrel", "barrel", "dark_oak", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "mangrove_barrel", "barrel", "mangrove", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "cherry_barrel", "barrel", "cherry", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "bamboo_barrel", "barrel", "bamboo", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "crimson_barrel", "barrel", "crimson", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "warped_barrel", "barrel", "warped", "Carved Wood 1.9.7-E Forge 1.20.1"),
    ("carved_wood", "pale_oak_barrel", "barrel", "pale_oak", "Carved Wood 1.9.7-E Forge 1.20.1"),

    # Woodworks 3.0.2 Forge 1.20.1（models/item で chest 10 種を確認。樽・bamboo_chest は無い）
    ("woodworks", "oak_chest", "chest", "oak", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "spruce_chest", "chest", "spruce", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "birch_chest", "chest", "birch", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "jungle_chest", "chest", "jungle", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "acacia_chest", "chest", "acacia", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "dark_oak_chest", "chest", "dark_oak", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "mangrove_chest", "chest", "mangrove", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "cherry_chest", "chest", "cherry", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "crimson_chest", "chest", "crimson", "Woodworks 3.0.2 Forge 1.20.1"),
    ("woodworks", "warped_chest", "chest", "warped", "Woodworks 3.0.2 Forge 1.20.1"),

    # Ars Nouveau 4.12.7 Forge 1.20.1（archwood_chest を確認。archwood は MOD 独自の木 -> oak）
    ("ars_nouveau", "archwood_chest", "chest", "archwood", "Ars Nouveau 4.12.7 Forge 1.20.1"),
]


def build_recipe_forge_1201(modid: str, item_path: str, kind: str, wood_type: str) -> dict:
    item_id = f"{modid}:{item_path}"
    result_id = RESULT_ID[kind]
    return {
        "conditions": [
            {"type": "forge:item_exists", "item": item_id},
            {
                "type": "sophisticatedcore:item_enabled",
                "itemRegistryName": result_id,
            },
        ],
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [
            {"item": item_id},
            {"item": "minecraft:lever"},
        ],
        "result": {
            "item": result_id,
            "count": 1,
            "nbt": '{woodType:"' + wood_type + '"}',
        },
    }


def main() -> None:
    out_dir = Path(__file__).resolve().parent.parent / "common/src/main/resources/data/sophisticatedextras/recipe"
    out_dir.mkdir(parents=True, exist_ok=True)
    for modid, item_path, kind, wood, source in TARGETS:
        wt = wood_type_of(wood)
        name = recipe_name(modid, item_path, kind, wt)
        recipe = build_recipe(modid, item_path, kind, wt)
        text = json.dumps(recipe, indent=2) + "\n"
        (out_dir / f"{name}.json").write_text(text)
        print(f"{name}.json  <- {modid}:{item_path} ({source}) wood_type={wt}")
    print(f"total: {len(TARGETS)} recipes -> {out_dir}")

    out_dir_1201 = (
        Path(__file__).resolve().parent.parent
        / "fabric-1.20.1/src/main/resources/data/sophisticatedextras/recipes"
    )
    out_dir_1201.mkdir(parents=True, exist_ok=True)
    for modid, item_path, kind, wood, source in TARGETS_1201:
        wt = wood_type_of(wood)
        name = recipe_name(modid, item_path, kind, wt)
        recipe = build_recipe_1201(modid, item_path, kind, wt)
        text = json.dumps(recipe, indent=2) + "\n"
        (out_dir_1201 / f"{name}.json").write_text(text)
        print(f"1.20.1 {name}.json  <- {modid}:{item_path} ({source}) woodType={wt}")
    print(f"total 1.20.1: {len(TARGETS_1201)} recipes -> {out_dir_1201}")

    out_dir_forge = (
        Path(__file__).resolve().parent.parent
        / "forge-1.20.1/src/main/resources/data/sophisticatedextras/recipes"
    )
    out_dir_forge.mkdir(parents=True, exist_ok=True)
    for modid, item_path, kind, wood, source in TARGETS_FORGE_1201:
        wt = wood_type_of(wood)
        name = recipe_name(modid, item_path, kind, wt)
        recipe = build_recipe_forge_1201(modid, item_path, kind, wt)
        text = json.dumps(recipe, indent=2) + "\n"
        (out_dir_forge / f"{name}.json").write_text(text)
        print(f"forge-1.20.1 {name}.json  <- {modid}:{item_path} ({source}) woodType={wt}")
    print(f"total forge-1.20.1: {len(TARGETS_FORGE_1201)} recipes -> {out_dir_forge}")



# --- NeoForge 26.3 -------------------------------------------------------
# 対象4MOD（Carved Wood / More Chest Variants(lolmcv) / Woodworks / Ars Nouveau）は
# 2026-12 時点で 26.3 NeoForge 版が無い（Modrinth と CurseForge の両方で確認済み）。
# そのため 26.3 の互換レシピは0本。26.3 版が出たら、実 JAR で ID を確かめた物だけを
# TARGETS_263 へ足す（無いMODのレシピは載せない）。
TARGETS_263 = []


def build_recipe_263(modid: str, item_path: str, kind: str, wood_type: str) -> dict:
    # 26.3 のレシピ形式は result の id キーを使うため、1.21.1 形式の build_recipe の
    # 出力を 26.3 形式へ寄せる（ingredients の item 形式は 26.3 でもそのまま使える）。
    recipe = build_recipe(modid, item_path, kind, wood_type)
    result = recipe.get("result", {})
    if "item" in result:
        result["id"] = result.pop("item")
    return recipe


def generate_263() -> None:
    out_dir = (
        Path(__file__).resolve().parent.parent
        / "neoforge-26.3/src/main/resources/data/sophisticatedextras/recipe"
    )
    out_dir.mkdir(parents=True, exist_ok=True)
    for modid, item_path, kind, wood, source in TARGETS_263:
        wt = wood_type_of(wood)
        name = recipe_name(modid, item_path, kind, wt)
        recipe = build_recipe_263(modid, item_path, kind, wt)
        text = json.dumps(recipe, indent=2) + "\n"
        (out_dir / f"{name}.json").write_text(text)
        print(f"26.3 {name}.json  <- {modid}:{item_path} ({source}) wood_type={wt}")
    print(f"total 26.3: {len(TARGETS_263)} recipes -> {out_dir}")

if __name__ == "__main__":
    main()
    generate_263()
