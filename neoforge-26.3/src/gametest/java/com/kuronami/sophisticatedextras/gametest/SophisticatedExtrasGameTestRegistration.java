package com.kuronami.sophisticatedextras.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * 26.x でのテスト登録。{@link RegisterGameTestsEvent#registerTest} にインスタンスを渡す方式で、
 * 1.21.1 セルのアノテーション（{@code @GameTestHolder} + {@code @GameTest(template=...)}）を置き換える。
 *
 * <p>全 32 件（1.21.1 セルの 29 件に、旧形式の読み込み2件とレシピ・タグの読み込みを追加）が
 * 同じ構造（{@code sophisticatedextras:empty3x3x3}）を使う。
 * 件数が変わったらこの一覧が正本なので、テストを足したらここにも足す。
 */
public final class SophisticatedExtrasGameTestRegistration {

    /** 1.21.1 の {@code @GameTest} 既定値と同じ。 */
    private static final int MAX_TICKS = 100;
    private static final int SETUP_TICKS = 0;

    private static final Identifier STRUCTURE =
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "empty3x3x3");

    private SophisticatedExtrasGameTestRegistration() {
    }

    public static void register(RegisterGameTestsEvent event) {
        final Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "default"),
                new TestEnvironmentDefinition.AllOf(List.of()));

        // 前面表示の自動化 (AutoDisplayGameTests)
        add(event, environment, "switches_to_most_abundant_item", AutoDisplayGameTests::switchesToMostAbundantItem);
        add(event, environment, "keeps_manually_selected_slot", AutoDisplayGameTests::keepsManuallySelectedSlot);
        add(event, environment, "returns_to_auto_when_all_selections_removed", AutoDisplayGameTests::returnsToAutoWhenAllSelectionsRemoved);
        add(event, environment, "disabled_chest_stays_off_when_items_change", AutoDisplayGameTests::disabledChestStaysOffWhenItemsChange);
        add(event, environment, "reenabling_restores_most_abundant_item", AutoDisplayGameTests::reenablingRestoresMostAbundantItem);
        add(event, environment, "replacement_chest_does_not_inherit_disabled_state", AutoDisplayGameTests::replacementChestDoesNotInheritDisabledState);
        add(event, environment, "saved_data_round_trip_keeps_auto_and_manual_distinct", AutoDisplayGameTests::savedDataRoundTripKeepsAutoAndManualDistinct);
        add(event, environment, "legacy_saved_data_format_loads", AutoDisplayGameTests::legacySavedDataFormatLoads);
        add(event, environment, "legacy_saved_data_with_empty_entries_restores_disabled", AutoDisplayGameTests::legacySavedDataWithEmptyEntriesRestoresDisabled);
        add(event, environment, "ignores_limited_barrel", AutoDisplayGameTests::ignoresLimitedBarrel);

        // コンポストアップグレード (CompostUpgradeGameTests)
        add(event, environment, "empty_filter_does_nothing", CompostUpgradeGameTests::emptyFilterDoesNothing);
        add(event, environment, "cake_raises_stage_and_outputs_bone_meal", CompostUpgradeGameTests::cakeRaisesStageAndOutputsBoneMeal);
        add(event, environment, "matching_but_not_compostable_item_stays", CompostUpgradeGameTests::matchingButNotCompostableItemStays);
        add(event, environment, "full_chest_waits_before_consuming", CompostUpgradeGameTests::fullChestWaitsBeforeConsuming);
        add(event, environment, "compatible_only_with_storage_chest", CompostUpgradeGameTests::compatibleOnlyWithStorageChest);
        add(event, environment, "compost_and_magnet_share_a_chest", CompostUpgradeGameTests::compostAndMagnetShareAChest);
        add(event, environment, "compost_stays_in_storage_upgrade_tag", CompostUpgradeGameTests::compostStaysInStorageUpgradeTag);
        add(event, environment, "compost_recipe_and_upgrade_tag_are_loaded", CompostUpgradeGameTests::compostRecipeAndUpgradeTagAreLoaded);
        add(event, environment, "legacy_stage_key_is_inherited", CompostUpgradeGameTests::legacyStageKeyIsInherited);

        // コントローラ合算一覧 (ControllerListGameTests)
        add(event, environment, "aggregate_sums_both_chests", ControllerListGameTests::aggregateSumsBothChests);
        add(event, environment, "extract_to_player_inventory_moves_one_stack", ControllerListGameTests::extractToPlayerInventoryMovesOneStack);
        add(event, environment, "requests_beyond_stock_move_nothing", ControllerListGameTests::requestsBeyondStockMoveNothing);
        add(event, environment, "insert_into_controller_adds_to_aggregate", ControllerListGameTests::insertIntoControllerAddsToAggregate);

        // チェスト自動合体設定 (ChestAutoMergeGameTests)
        add(event, environment, "non_sneak_placement_stays_single_when_auto_merge_disabled", ChestAutoMergeGameTests::nonSneakPlacementStaysSingleWhenAutoMergeDisabled);
        add(event, environment, "sneak_side_placement_merges_when_auto_merge_disabled", ChestAutoMergeGameTests::sneakSidePlacementMergesWhenAutoMergeDisabled);
        add(event, environment, "non_sneak_placement_merges_when_auto_merge_enabled", ChestAutoMergeGameTests::nonSneakPlacementMergesWhenAutoMergeEnabled);
        add(event, environment, "packed_double_chest_survives_waterlogging", ChestAutoMergeGameTests::packedDoubleChestSurvivesWaterlogging);
        add(event, environment, "packed_double_chest_survives_waterlogging_when_auto_merge_disabled", ChestAutoMergeGameTests::packedDoubleChestSurvivesWaterloggingWhenAutoMergeDisabled);

        // 他MODの箱からのレシピ (CompatRecipeGameTests)
        add(event, environment, "carved_wood_spruce_chest_keeps_wood_type", CompatRecipeGameTests::carvedWoodSpruceChestKeepsWoodType);
        add(event, environment, "carved_wood_pale_oak_barrel_falls_back_to_oak", CompatRecipeGameTests::carvedWoodPaleOakBarrelFallsBackToOak);

        // フィルタの効く面 (FilterFaceGameTests)
        add(event, environment, "selected_face_filters_other_faces_do_not", FilterFaceGameTests::selectedFaceFiltersOtherFacesDoNot);

        // マグネット範囲 (MagnetRangeGameTests)
        add(event, environment, "range_two_picks_up_near_item_but_not_far_item", MagnetRangeGameTests::rangeTwoPicksUpNearItemButNotFarItem);
    }

    private static void add(RegisterGameTestsEvent event,
                            Holder<TestEnvironmentDefinition<?>> environment,
                            String name,
                            Consumer<GameTestHelper> body) {
        final TestData<Holder<TestEnvironmentDefinition<?>>> data =
                new TestData<>(environment, STRUCTURE, MAX_TICKS, SETUP_TICKS, true);
        event.registerTest(Identifier.fromNamespaceAndPath(Constants.MOD_ID, name),
                new SophisticatedExtrasTestInstance(name, data, body));
    }
}
