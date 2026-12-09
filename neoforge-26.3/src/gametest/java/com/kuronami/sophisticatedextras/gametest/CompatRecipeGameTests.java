package com.kuronami.sophisticatedextras.gametest;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

import java.util.List;
import java.util.Optional;

/**
 * 他MODの箱から SS の箱を作る変換レシピの確認。
 * 対象の MOD が読み込まれていない時はそのまま succeed（skip）にする。
 */
public class CompatRecipeGameTests {

    private static final net.minecraft.core.BlockPos POS = new net.minecraft.core.BlockPos(1, 1, 1);


    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(Identifier.parse(id))
                .map(reference -> reference.value()).orElse(Items.AIR);
    }

    private static WoodType expectedWoodType(String name) {
        return switch (name) {
            case "spruce" -> WoodType.SPRUCE;
            case "oak" -> WoodType.OAK;
            default -> throw new IllegalArgumentException(name);
        };
    }

    private static void check(GameTestHelper helper, String modId, String ingredientId,
                              String recipePath, String expectedWood) {
        if (!ModList.get().isLoaded(modId)) {
            return;
        }
        Item ingredient = item(ingredientId);
        if (ingredient == Items.AIR) {
            fail(helper, "mod " + modId + " is loaded but item " + ingredientId + " is missing", POS);
            return;
        }
        Identifier recipeId = Identifier.fromNamespaceAndPath(Constants.MOD_ID, recipePath);
        Optional<RecipeHolder<?>> holder = helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, recipeId));
        if (holder.isEmpty()) {
            fail(helper, "recipe " + recipeId + " was not loaded although " + modId + " is present", POS);
            return;
        }
        if (!(holder.get().value() instanceof CraftingRecipe recipe)) {
            fail(helper, "recipe " + recipeId + " is not a crafting recipe", POS);
            return;
        }
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(ingredient), new ItemStack(Items.LEVER)));
        ItemStack result = recipe.assemble(input);
        if (result.isEmpty()) {
            fail(helper, "recipe " + recipeId + " produced nothing for " + ingredientId + " + lever", POS);
            return;
        }
        Optional<WoodType> woodType = WoodStorageBlockItem.getWoodType(result);
        if (woodType.isEmpty() || woodType.get() != expectedWoodType(expectedWood)) {
            fail(helper, "recipe " + recipeId + " wood_type=" + woodType + ", expected " + expectedWood, POS);
        }
    }

    public static void carvedWoodSpruceChestKeepsWoodType(GameTestHelper helper) {
        check(helper, "carved_wood", "carved_wood:spruce_chest",
                "spruce_chest_from_carved_wood_spruce_chest", "spruce");
        helper.succeed();
    }

    public static void carvedWoodPaleOakBarrelFallsBackToOak(GameTestHelper helper) {
        check(helper, "carved_wood", "carved_wood:pale_oak_barrel",
                "oak_barrel_from_carved_wood_pale_oak_barrel", "oak");
        helper.succeed();
    }

    /** 26.3 では {@code fail(String, BlockPos)} が無いため、Component へ包んで渡す。 */
    private static void fail(GameTestHelper helper, String message, BlockPos pos) {
        helper.fail(Component.literal(message), pos);
    }
}
