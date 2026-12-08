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
出力先: common/src/main/resources/data/ssextras/recipe/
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


def main() -> None:
    out_dir = Path(__file__).resolve().parent.parent / "common/src/main/resources/data/ssextras/recipe"
    out_dir.mkdir(parents=True, exist_ok=True)
    for modid, item_path, kind, wood, source in TARGETS:
        wt = wood_type_of(wood)
        name = recipe_name(modid, item_path, kind, wt)
        recipe = build_recipe(modid, item_path, kind, wt)
        text = json.dumps(recipe, indent=2) + "\n"
        (out_dir / f"{name}.json").write_text(text)
        print(f"{name}.json  <- {modid}:{item_path} ({source}) wood_type={wt}")
    print(f"total: {len(TARGETS)} recipes -> {out_dir}")


if __name__ == "__main__":
    main()
