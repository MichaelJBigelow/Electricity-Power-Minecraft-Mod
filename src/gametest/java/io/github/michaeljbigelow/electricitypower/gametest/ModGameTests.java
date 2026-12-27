package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers the in-game tests that {@code ./gradlew runGameTestServer} runs.
 *
 * <p>To add a test, write a method that takes a {@link GameTestHelper} and list it in {@link #collect}. Every test gets
 * its own empty area of {@value #WIDTH} x {@value #HEIGHT} x {@value #WIDTH} blocks and places what it needs from code.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class ModGameTests {
    public static final int WIDTH = 16;
    public static final int HEIGHT = 8;
    /** Hand-made structure of the size above, all air. */
    private static final Identifier EMPTY_STRUCTURE = ElectricityPower.id("empty");
    private static final int DEFAULT_MAX_TICKS = 100;

    private static final Map<String, Test> TESTS = collect();

    private record Test(int maxTicks, boolean alone, Rotation rotation, boolean underTheSky, Consumer<GameTestHelper> function) {
    }

    private ModGameTests() {
    }

    private static Map<String, Test> collect() {
        Map<String, Test> tests = new LinkedHashMap<>();
        add(tests, "smoke", SmokeTests::gameTestsRun);
        add(tests, "network_row_is_energized", NetworkTests::rowIsEnergized);
        add(tests, "network_wires_work_both_ways", NetworkTests::wiresWorkBothWays);
        add(tests, "network_broken_wire", NetworkTests::brokenWire);
        add(tests, "network_removed_source", NetworkTests::removedSource);
        add(tests, "network_two_sources", NetworkTests::twoSources);
        add(tests, "network_vertical_wires", NetworkTests::verticalWires);
        add(tests, "network_commands_and_explosions", NetworkTests::commandsAndExplosions);
        add(tests, "network_quiet_removal", NetworkTests::quietRemoval);
        add(tests, "network_listener_is_told_once_per_change", NetworkTests::listenerIsToldOncePerChange);
        add(tests, "network_listener_changes_its_block", NetworkTests::listenerChangesItsBlock);
        addAlone(tests, "network_idle_ticks_cost_nothing", 600, NetworkTests::idleTicksCostNothing);
        addAlone(tests, "network_source_chunk_unloads", 600, helper -> NetworkTests.sourceChunkUnloads(helper, 0));
        addAlone(tests, "network_source_chunk_unloads_for_long", 600, helper -> NetworkTests.sourceChunkUnloads(helper, 200));
        add(tests, "wire_end_faces_the_player", WireTests::endFacesThePlayer);
        add(tests, "wire_corner_follows_the_second_direction", WireTests::cornerFollowsTheSecondDirection);
        add(tests, "wire_corner_leads_around_the_bend", 200, WireTests::cornerLeadsAroundTheBend);
        add(tests, "wire_junction_leads_to_all_sides", 200, WireTests::junctionLeadsToAllSides);
        add(tests, "wire_rotation_and_mirroring_move_the_sides", WireTests::rotationAndMirroringMoveTheSides);
        for (Rotation rotation : Rotation.values()) {
            add(tests, "wire_line_rotated_" + rotation.getSerializedName(),
                    new Test(DEFAULT_MAX_TICKS, false, rotation, false, WireTests::rotatedLineWorks));
        }
        add(tests, "wire_has_no_block_entity", WireTests::hasNoBlockEntity);
        add(tests, "generator_powers_all_sides_but_the_front", CoalGeneratorTests::powersAllSidesButTheFront);
        add(tests, "generator_burns_as_long_as_in_a_furnace", CoalGeneratorTests::burnsAsLongAsInAFurnace);
        add(tests, "generator_burns_two_pieces_without_a_gap", CoalGeneratorTests::burnsTwoPiecesWithoutAGap);
        add(tests, "generator_accepts_only_its_fuels", CoalGeneratorTests::acceptsOnlyItsFuels);
        add(tests, "generator_runs_out_of_fuel", CoalGeneratorTests::wiresGoDeadWhenTheFuelRunsOut);
        add(tests, "generator_dialog_holds_fuel", CoalGeneratorTests::dialogHoldsFuel);
        add(tests, "generator_dialog_shows_a_big_output", CoalGeneratorTests::dialogShowsABigOutput);
        add(tests, "generator_right_click_opens_the_dialog", CoalGeneratorTests::rightClickOpensTheDialog);
        add(tests, "generator_drops_itself_and_its_fuel", CoalGeneratorTests::dropsItselfAndItsFuel);
        add(tests, "generator_keeps_its_fuel_when_saved", CoalGeneratorTests::keepsItsFuelWhenSaved);
        add(tests, "outlet_lights_only_the_lamp_in_front", OutletTests::lightsOnlyTheLampInFront);
        add(tests, "outlet_takes_power_on_all_sides_but_the_front", 300, OutletTests::takesPowerOnAllSidesButTheFront);
        add(tests, "outlet_passes_power_to_all_other_sides", 200, OutletTests::passesPowerToAllOtherSides);
        add(tests, "outlet_passes_the_remaining_power_up", OutletTests::passesTheRemainingPowerUp);
        add(tests, "outlet_changes_direction", OutletTests::changesDirection);
        add(tests, "outlet_row", OutletTests::rowOfOutlets);
        add(tests, "outlet_follows_the_wire", OutletTests::followsTheWire);
        add(tests, "outlet_corrects_a_wrong_state", OutletTests::correctsAWrongState);
        add(tests, "outlet_front_faces_the_player", OutletTests::frontFacesThePlayer);
        add(tests, "lamp_needs_an_outlet", OutletTests::lampNeedsAnOutlet);
        add(tests, "lamp_between_two_outlets", OutletTests::lampBetweenTwoOutlets);
        add(tests, "doorbell_takes_power_only_at_the_top_and_the_bottom", 200, DoorbellTests::takesPowerOnlyAtTheTopAndTheBottom);
        add(tests, "doorbell_does_not_pass_power_on", DoorbellTests::doesNotPassPowerOn);
        add(tests, "doorbell_rings_once_for_every_press", DoorbellTests::ringsOnceForEveryPress);
        add(tests, "doorbell_dialog_changes_the_chime", DoorbellTests::dialogChangesTheChime);
        add(tests, "doorbell_sneaking_opens_the_dialog", DoorbellTests::sneakingOpensTheDialog);
        add(tests, "doorbell_keeps_its_chime", DoorbellTests::keepsItsChime);
        add(tests, "doorbell_is_silent_without_power", DoorbellTests::isSilentWithoutPower);
        add(tests, "doorbell_is_silent_during_an_overload", DoorbellTests::isSilentDuringAnOverload);
        add(tests, "doorbell_has_a_button_only_at_the_front", DoorbellTests::hasAButtonOnlyAtTheFront);
        add(tests, "doorbell_can_be_painted_while_it_rings", DoorbellTests::canBePaintedWhileItRings);
        add(tests, "doorbell_front_faces_the_player", DoorbellTests::frontFacesThePlayer);
        add(tests, "doorbell_corrects_a_wrong_state", DoorbellTests::correctsAWrongState);
        add(tests, "doorbell_has_recipe", DoorbellTests::hasRecipe);
        add(tests, "variable_piston_extends_as_far_as_chosen", 600, VariablePistonTests::extendsAsFarAsChosen);
        add(tests, "variable_piston_works_in_all_directions", 400, VariablePistonTests::worksInAllDirections);
        add(tests, "variable_piston_both_speeds_are_independent", 800, VariablePistonTests::bothSpeedsAreIndependent);
        add(tests, "variable_piston_takes_power_on_all_sides_but_the_front", 400, VariablePistonTests::takesPowerOnAllSidesButTheFront);
        add(tests, "variable_piston_keeps_the_sides_of_the_config_tool", 300, VariablePistonTests::keepsTheSidesOfTheConfigTool);
        add(tests, "variable_piston_uses_power_all_the_time", VariablePistonTests::usesPowerAllTheTime);
        add(tests, "variable_piston_pushes_blocks_and_leaves_them_there", 200, VariablePistonTests::pushesBlocksAndLeavesThemThere);
        add(tests, "variable_piston_sticky_pulls_blocks_back", 400, VariablePistonTests::stickyPullsBlocksBack);
        add(tests, "variable_piston_sticky_leaves_what_it_cannot_pull", 400, VariablePistonTests::stickyLeavesWhatItCannotPull);
        add(tests, "variable_piston_sticky_loses_nothing_on_the_way_back", 400, VariablePistonTests::stickyLosesNothingOnTheWayBack);
        add(tests, "variable_piston_switch_makes_it_sticky", 400, VariablePistonTests::switchMakesItSticky);
        add(tests, "variable_piston_waits_until_the_way_is_free", 200, VariablePistonTests::waitsUntilTheWayIsFree);
        add(tests, "variable_piston_pushes_twelve_blocks_at_most", 200, VariablePistonTests::pushesTwelveBlocksAtMost);
        add(tests, "variable_piston_turns_back_when_the_power_is_gone", 300, VariablePistonTests::turnsBackWhenThePowerIsGone);
        add(tests, "variable_piston_new_distance_counts_right_away", 200, VariablePistonTests::newDistanceCountsRightAway);
        add(tests, "variable_piston_breaks_as_a_whole", 300, VariablePistonTests::breaksAsAWhole);
        add(tests, "variable_piston_can_break_while_it_moves", 300, VariablePistonTests::canBreakWhileItMoves);
        add(tests, "variable_piston_pushes_entities", 300, VariablePistonTests::pushesEntities);
        add(tests, "variable_piston_lifts_entities", 400, VariablePistonTests::liftsEntities);
        add(tests, "variable_piston_dialog_changes_the_settings", VariablePistonTests::dialogChangesTheSettings);
        add(tests, "variable_piston_sneaking_opens_the_dialog", 200, VariablePistonTests::sneakingOpensTheDialog);
        add(tests, "variable_piston_goes_on_after_loading", 300, VariablePistonTests::goesOnAfterLoading);
        add(tests, "variable_piston_keeps_its_settings", VariablePistonTests::keepsItsSettings);
        add(tests, "variable_piston_front_faces_the_player", VariablePistonTests::frontFacesThePlayer);
        add(tests, "variable_piston_has_recipe", VariablePistonTests::hasRecipe);
        add(tests, "teleporter_takes_power_on_all_sides_but_the_top", 200, TeleporterTests::takesPowerOnAllSidesButTheTop);
        add(tests, "teleporter_needs_200_watts", TeleporterTests::needs200Watts);
        add(tests, "teleporter_passes_power_on_with_the_config_tool", TeleporterTests::passesPowerOnWithTheConfigTool);
        add(tests, "teleporter_takes_the_player_there_and_back", TeleporterTests::takesThePlayerThereAndBack);
        add(tests, "teleporter_only_works_while_standing_on_it", TeleporterTests::onlyWorksWhileStandingOnIt);
        add(tests, "teleporter_stays_without_power_or_destination", TeleporterTests::staysWithoutPowerOrDestination);
        add(tests, "teleporter_stays_if_there_is_no_room", TeleporterTests::staysIfThereIsNoRoom);
        add(tests, "teleporter_works_between_dimensions", TeleporterTests::worksBetweenDimensions);
        add(tests, "teleporter_dialog_chooses_the_destination", TeleporterTests::dialogChoosesTheDestination);
        add(tests, "teleporter_dialog_shows_a_missing_destination", TeleporterTests::dialogShowsAMissingDestination);
        add(tests, "teleporter_dialog_is_the_same_on_the_client", TeleporterTests::dialogIsTheSameOnTheClient);
        add(tests, "teleporter_directory_knows_all_teleporters", TeleporterTests::directoryKnowsAllTeleporters);
        add(tests, "teleporter_settings_are_saved", TeleporterTests::settingsAreSaved);
        add(tests, "teleporter_sneaking_opens_the_dialog", TeleporterTests::sneakingOpensTheDialog);
        add(tests, "teleporter_corrects_a_wrong_state", TeleporterTests::correctsAWrongState);
        add(tests, "teleporter_has_recipe", TeleporterTests::hasRecipe);
        add(tests, "uv_light_needs_a_wire_at_the_top", 600, UvLightTests::needsAWireAtTheTop);
        // No lamp of another test may shine into these.
        addAlone(tests, "uv_light_shines_only_downwards", 20_000, UvLightTests::shinesOnlyDownwards);
        addAlone(tests, "uv_light_crops_grow_twice_as_fast", DEFAULT_MAX_TICKS, UvLightTests::cropsGrowTwiceAsFast);
        add(tests, "uv_light_helps_only_the_crop_directly_below", UvLightTests::helpsOnlyTheCropDirectlyBelow);
        add(tests, "uv_light_has_recipe", UvLightTests::hasRecipe);
        add(tests, "recessed_light_passes_power_on_five_sides", 600, RecessedLightTests::passesPowerOnFiveSides);
        addAlone(tests, "recessed_light_row_of_lights", DEFAULT_MAX_TICKS, RecessedLightTests::rowOfLights);
        addAlone(tests, "recessed_light_shines_only_downwards", 20_000, RecessedLightTests::shinesOnlyDownwards);
        add(tests, "recessed_light_has_recipe", RecessedLightTests::hasRecipe);
        add(tests, "config_tool_offers_only_free_sides", ConfigToolTests::offersOnlyFreeSides);
        add(tests, "config_tool_settings_decide_where_power_flows", 200, ConfigToolTests::settingsDecideWherePowerFlows);
        add(tests, "config_tool_light_passes_power_on", ConfigToolTests::lightPassesPowerOn);
        add(tests, "config_tool_generator_side_can_be_closed", ConfigToolTests::generatorSideCanBeClosed);
        add(tests, "config_tool_settings_stay_with_the_block", ConfigToolTests::settingsStayWithTheBlock);
        add(tests, "config_tool_settings_are_saved", ConfigToolTests::settingsAreSaved);
        add(tests, "config_tool_opens_on_a_right_click", ConfigToolTests::opensOnARightClick);
        add(tests, "config_tool_buttons_change_the_block", ConfigToolTests::buttonsChangeTheBlock);
        add(tests, "config_tool_has_recipe", ConfigToolTests::hasRecipe);
        add(tests, "wall_lamp_turns_to_the_wire_next_to_it", 400, ExteriorWallLampTests::turnsToTheWireNextToIt);
        add(tests, "wall_lamp_clicked_wire_comes_first", ExteriorWallLampTests::clickedWireComesFirst);
        add(tests, "wall_lamp_needs_power_at_the_back", ExteriorWallLampTests::needsPowerAtTheBack);
        add(tests, "wall_lamp_can_be_dimmed", 200, ExteriorWallLampTests::canBeDimmed);
        add(tests, "wall_lamp_counts_as_load", ExteriorWallLampTests::countsAsLoad);
        add(tests, "wall_lamp_corrects_its_state", ExteriorWallLampTests::correctsItsState);
        add(tests, "wall_lamp_has_recipe", ExteriorWallLampTests::hasRecipe);
        add(tests, "dimmer_lamp_follows_the_dial", 200, DimmerTests::lampFollowsTheDial);
        add(tests, "dimmer_new_lamp_is_dimmed", DimmerTests::newLampIsDimmed);
        add(tests, "dimmer_ends_an_overload", DimmerTests::dimmingEndsAnOverload);
        add(tests, "dimmer_machines_are_not_dimmed", DimmerTests::machinesAreNotDimmed);
        add(tests, "dimmer_connects_all_sides_but_the_front", 400, DimmerTests::connectsAllSidesButTheFront);
        addAlone(tests, "dimmer_uv_light_helps_less", DEFAULT_MAX_TICKS, DimmerTests::uvLightHelpsLess);
        add(tests, "dimmer_dialog_turns_the_knob", DimmerTests::dialogTurnsTheKnob);
        add(tests, "dimmer_right_click_opens_the_dialog", DimmerTests::rightClickOpensTheDialog);
        add(tests, "dimmer_front_faces_the_player", DimmerTests::frontFacesThePlayer);
        add(tests, "dimmer_has_recipe", DimmerTests::hasRecipe);
        addAlone(tests, "timer_follows_the_clock", 300, AutomaticTimerTests::followsTheClock);
        addAlone(tests, "timer_connects_all_sides_but_the_front", 1200, AutomaticTimerTests::connectsAllSidesButTheFront);
        addAlone(tests, "timer_dialog_sets_the_times", DEFAULT_MAX_TICKS, AutomaticTimerTests::dialogSetsTheTimes);
        add(tests, "timer_keeps_its_times", AutomaticTimerTests::keepsItsTimes);
        add(tests, "timer_right_click_opens_the_dialog", AutomaticTimerTests::rightClickOpensTheDialog);
        add(tests, "timer_front_faces_the_player", AutomaticTimerTests::frontFacesThePlayer);
        add(tests, "timer_has_recipe", AutomaticTimerTests::hasRecipe);
        addAlone(tests, "daylight_sensor_follows_the_sun", 300, helper -> DaylightSensorTests.followsTheSun(helper, false));
        addAlone(tests, "daylight_sensor_can_be_inverted", 300, helper -> DaylightSensorTests.followsTheSun(helper, true));
        addAlone(tests, "daylight_sensor_needs_a_clear_sky", 20_000, DaylightSensorTests::needsAClearSky);
        addAlone(tests, "daylight_sensor_is_dark_in_a_thunderstorm", 20_000, DaylightSensorTests::isDarkInAThunderstorm);
        addAlone(tests, "daylight_sensor_connects_only_left_and_right", 1200, DaylightSensorTests::connectsOnlyLeftAndRight);
        addAlone(tests, "daylight_sensor_dialog_moves_the_switch", DEFAULT_MAX_TICKS, DaylightSensorTests::dialogMovesTheSwitch);
        add(tests, "daylight_sensor_right_click_opens_the_dialog", DaylightSensorTests::rightClickOpensTheDialog);
        add(tests, "daylight_sensor_turns_to_the_wire", DaylightSensorTests::turnsToTheWire);
        add(tests, "daylight_sensor_has_recipe", DaylightSensorTests::hasRecipe);
        // These look further than their own area.
        addAlone(tests, "motion_sensor_stays_on_until_the_time_is_over", 300, MotionSensorTests::staysOnUntilTheTimeIsOver);
        addAlone(tests, "motion_sensor_detects_players_and_objects", 300, MotionSensorTests::detectsPlayersAndObjects);
        addAlone(tests, "motion_sensor_cannot_see_through_walls", 300, MotionSensorTests::cannotSeeThroughWalls);
        addAlone(tests, "motion_sensor_sees_only_what_is_in_front", 300, MotionSensorTests::seesOnlyWhatIsInFront);
        addAlone(tests, "motion_sensor_range_has_limits", 600, MotionSensorTests::rangeHasLimits);
        addAlone(tests, "motion_sensor_works_only_with_power_at_the_back", 200, MotionSensorTests::worksOnlyWithPowerAtTheBack);
        addAlone(tests, "motion_sensor_needs_more_power_for_a_bigger_range", 200, MotionSensorTests::needsMorePowerForABiggerRange);
        addAlone(tests, "motion_sensor_detects_nothing_during_an_overload", 200, MotionSensorTests::detectsNothingDuringAnOverload);
        addAlone(tests, "motion_sensor_config_tool_changes_only_the_four_sides", 200,
                MotionSensorTests::configToolChangesOnlyTheFourSides);
        add(tests, "motion_sensor_dialog_changes_the_settings", MotionSensorTests::dialogChangesTheSettings);
        add(tests, "motion_sensor_keeps_its_settings", MotionSensorTests::keepsItsSettings);
        add(tests, "motion_sensor_right_click_opens_the_dialog", MotionSensorTests::rightClickOpensTheDialog);
        add(tests, "motion_sensor_front_faces_the_player", MotionSensorTests::frontFacesThePlayer);
        add(tests, "motion_sensor_has_recipe", MotionSensorTests::hasRecipe);
        add(tests, "floor_lamp_only_the_lower_half_plugs_in", 200, FloorLampTests::onlyTheLowerHalfPlugsIn);
        add(tests, "floor_lamp_can_be_dimmed", 200, FloorLampTests::canBeDimmed);
        add(tests, "floor_lamp_new_lamp_shines", FloorLampTests::newLampShines);
        add(tests, "floor_lamp_needs_room_for_both_halves", FloorLampTests::needsRoomForBothHalves);
        add(tests, "floor_lamp_breaks_as_one_block", FloorLampTests::breaksAsOneBlock);
        add(tests, "floor_lamp_has_recipe", FloorLampTests::hasRecipe);
        add(tests, "handbook_covers_every_item", HandbookTests::coversEveryItem);
        add(tests, "handbook_has_all_texts", HandbookTests::hasAllTexts);
        add(tests, "handbook_uses_the_settings", HandbookTests::usesTheSettings);
        add(tests, "handbook_can_be_used_on_a_server", HandbookTests::canBeUsedOnAServer);
        add(tests, "handbook_everything_has_a_recipe", HandbookTests::everythingHasARecipe);
        add(tests, "handbook_has_recipe", HandbookTests::hasRecipe);
        add(tests, "handbook_is_given_on_the_first_join", HandbookTests::isGivenOnTheFirstJoin);
        add(tests, "handbook_is_given_only_once", HandbookTests::isGivenOnlyOnce);
        add(tests, "handbook_drops_if_the_inventory_is_full", HandbookTests::dropsIfTheInventoryIsFull);
        add(tests, "ceiling_blocks_take_power_only_at_the_top", 200, CeilingTests::takePowerOnlyAtTheTop);
        add(tests, "ceiling_blocks_take_power_only_from_wires", 200, CeilingTests::takePowerOnlyFromWires);
        add(tests, "ceiling_blocks_can_be_placed_by_hand", 200, CeilingTests::canBePlacedByHand);
        add(tests, "ceiling_blocks_stop_in_an_overload", CeilingTests::stopInAnOverload);
        add(tests, "ceiling_blocks_have_recipes", CeilingTests::haveRecipes);
        add(tests, "chandelier_follows_the_power", 200, CeilingTests::chandelierFollowsThePower);
        add(tests, "ceiling_fan_follows_the_power", 200, CeilingTests::fanFollowsThePower);
        add(tests, "ceiling_fan_speeds_up_and_slows_down", CeilingTests::fanSpeedsUpAndSlowsDown);
        add(tests, "fireplace_takes_power_at_back_and_bottom", 200, ElectricFireplaceTests::takesPowerAtBackAndBottom);
        add(tests, "fireplace_takes_power_only_from_wires", 200, ElectricFireplaceTests::takesPowerOnlyFromWires);
        add(tests, "fireplace_light_and_load_follow_the_power", 200, ElectricFireplaceTests::lightAndLoadFollowThePower);
        add(tests, "fireplace_heat_melts_snow", 20_000, ElectricFireplaceTests::heatMeltsSnow);
        add(tests, "fireplace_heat_does_not_pass_walls", 20_000, ElectricFireplaceTests::heatDoesNotPassWalls);
        add(tests, "fireplace_heat_thaws_animals", 200, ElectricFireplaceTests::heatThawsAnimals);
        add(tests, "fireplace_dialog_changes_the_style", ElectricFireplaceTests::dialogChangesTheStyle);
        add(tests, "fireplace_right_click_opens_the_dialog", ElectricFireplaceTests::rightClickOpensTheDialog);
        add(tests, "fireplace_goes_out_in_an_overload", ElectricFireplaceTests::goesOutInAnOverload);
        add(tests, "fireplace_turns_to_the_clicked_wire", ElectricFireplaceTests::turnsToTheClickedWire);
        add(tests, "fireplace_has_recipe", ElectricFireplaceTests::hasRecipe);
        add(tests, "switch_connects_and_cuts_the_line", SwitchTests::connectsAndCutsTheLine);
        add(tests, "switch_connects_all_sides_but_the_front", 200, SwitchTests::connectsAllSidesButTheFront);
        add(tests, "switch_two_in_a_row", SwitchTests::twoInARow);
        add(tests, "switch_works_in_adventure_mode_with_an_item_in_hand", SwitchTests::worksInAdventureModeWithAnItemInHand);
        add(tests, "switch_ignores_redstone", SwitchTests::ignoresRedstone);
        add(tests, "switch_front_faces_the_player", SwitchTests::frontFacesThePlayer);
        add(tests, "gate_not", helper -> LogicGateTests.truthTable(helper, ModBlocks.NOT_GATE.get(), (left, right) -> !left && !right));
        add(tests, "gate_and", helper -> LogicGateTests.truthTable(helper, ModBlocks.AND_GATE.get(), (left, right) -> left && right));
        add(tests, "gate_or", helper -> LogicGateTests.truthTable(helper, ModBlocks.OR_GATE.get(), (left, right) -> left || right));
        add(tests, "gate_output_is_delayed", LogicGateTests::outputIsDelayed);
        add(tests, "gate_does_not_flow_backwards", LogicGateTests::doesNotFlowBackwards);
        addAlone(tests, "gate_loop_blinks", 300, LogicGateTests::loopBlinks);
        add(tests, "gate_latch_holds_its_state", 200, LogicGateTests::latchHoldsItsState);
        add(tests, "gate_latch_needs_a_pulse_of_three_ticks", 200, LogicGateTests::latchNeedsAPulseOfThreeTicks);
        add(tests, "gate_keeps_its_state_when_saved", 200, LogicGateTests::keepsItsStateWhenSaved);
        add(tests, "gate_corrects_a_wrong_state", LogicGateTests::correctsAWrongState);
        add(tests, "gate_chain_settles", LogicGateTests::chainSettles);
        add(tests, "gate_output_points_where_the_player_looks", LogicGateTests::outputPointsWhereThePlayerLooks);
        add(tests, "converter_electricity_to_redstone", 500, RedstoneConverterTests::electricityToRedstone);
        add(tests, "converter_redstone_to_electricity", 500, RedstoneConverterTests::redstoneToElectricity);
        add(tests, "converter_ignores_redstone_at_other_sides", RedstoneConverterTests::ignoresRedstoneAtOtherSides);
        add(tests, "converter_signal_goes_through_a_solid_block", RedstoneConverterTests::signalGoesThroughASolidBlock);
        add(tests, "converter_connects_to_redstone_dust", RedstoneConverterTests::connectsToRedstoneDust);
        add(tests, "converter_adds_no_supply", RedstoneConverterTests::addsNoSupply);
        add(tests, "converter_electricity_faces_the_player", RedstoneConverterTests::electricityFacesThePlayer);
        add(tests, "converter_corrects_a_wrong_state", RedstoneConverterTests::correctsAWrongState);
        add(tests, "converter_dialog_changes_the_sides", RedstoneConverterTests::dialogChangesTheSides);
        add(tests, "converter_output_follows_the_dialog", RedstoneConverterTests::outputFollowsTheDialog);
        add(tests, "converter_wrench_opens_the_dialog", RedstoneConverterTests::wrenchOpensTheDialog);
        add(tests, "converter_has_recipe", RedstoneConverterTests::hasRecipe);
        add(tests, "relay_needs_a_signal_at_a_control_side", 500, RedstoneRelayTests::needsASignalAtAControlSide);
        add(tests, "relay_switches_a_lamp", RedstoneRelayTests::switchesALamp);
        add(tests, "relay_works_both_ways", RedstoneRelayTests::worksBothWays);
        add(tests, "relay_connects_to_redstone_dust", RedstoneRelayTests::connectsToRedstoneDust);
        add(tests, "relay_signal_does_not_get_through", RedstoneRelayTests::signalDoesNotGetThrough);
        add(tests, "relay_wrench_moves_the_control_sides", RedstoneRelayTests::wrenchMovesTheControlSides);
        add(tests, "relay_notices_the_signal_when_placed", RedstoneRelayTests::noticesTheSignalWhenPlaced);
        add(tests, "relay_can_be_pushed_by_a_piston", RedstoneRelayTests::canBePushedByAPiston);
        add(tests, "relay_has_recipe", RedstoneRelayTests::hasRecipe);
        addAlone(tests, "range_line_ends_at_the_range", DEFAULT_MAX_TICKS, RangeTests::lineEndsAtTheRange);
        addAlone(tests, "range_booster_restores_the_range", DEFAULT_MAX_TICKS, RangeTests::boosterRestoresTheRange);
        addAlone(tests, "range_no_limit", DEFAULT_MAX_TICKS, RangeTests::noLimit);
        add(tests, "range_default_is_64_wires", RangeTests::defaultIs64Wires);
        add(tests, "range_junction_counts_like_a_wire", RangeTests::junctionCountsLikeAWire);
        add(tests, "booster_reversed_blocks_the_line", RangeTests::reversedBoosterBlocksTheLine);
        add(tests, "booster_points_where_the_player_looks", RangeTests::boosterPointsWhereThePlayerLooks);
        add(tests, "limit_eleventh_lamp_is_too_much", PowerLimitTests::eleventhLampIsTooMuch);
        add(tests, "limit_second_generator_helps", PowerLimitTests::secondGeneratorHelps);
        add(tests, "limit_circuits_are_independent", PowerLimitTests::circuitsAreIndependent);
        add(tests, "limit_creative_source_is_unlimited", PowerLimitTests::creativeSourceIsUnlimited);
        addAlone(tests, "limit_can_be_turned_off", DEFAULT_MAX_TICKS, PowerLimitTests::limitsCanBeTurnedOff);
        add(tests, "limit_overload_does_not_flicker", 200, PowerLimitTests::overloadDoesNotFlicker);
        add(tests, "limit_gate_adds_no_supply", PowerLimitTests::gateAddsNoSupply);
        add(tests, "limit_outlet_tells_the_player", PowerLimitTests::outletTellsThePlayer);
        add(tests, "limit_outlet_corrects_a_wrong_state", PowerLimitTests::correctsAWrongState);
        add(tests, "limit_gate_without_supply_is_no_overload", PowerLimitTests::gateWithoutSupplyIsNoOverload);
        add(tests, "wired_block_catalog_is_registered", WiredBlockTests::catalogIsRegistered);
        add(tests, "wired_block_names_contain_the_original", WiredBlockTests::namesContainTheOriginal);
        add(tests, "wired_block_properties_are_the_same", WiredBlockTests::propertiesAreTheSame);
        add(tests, "wired_block_tags_loot_and_recipes", WiredBlockTests::tagsLootAndRecipes);
        add(tests, "wired_block_items_burn_like_the_originals", WiredBlockTests::itemsBurnLikeTheOriginals);
        add(tests, "wired_block_looks_are_shared", WiredBlockTests::looksAreShared);
        add(tests, "wired_block_stone_carries_power", WiredBlockTests::stoneCarriesPower);
        add(tests, "wired_block_end_faces_the_player", WiredBlockTests::endFacesThePlayer);
        add(tests, "wired_block_keeps_the_rain_out", WiredBlockTests::blocksKeepTheRainOut);
        add(tests, "wired_block_all_can_be_placed_and_broken", WiredBlockTests::allCanBePlacedAndBroken);
        add(tests, "wrench_turns_around_the_clicked_side", WrenchTests::turnsAroundTheClickedSide);
        add(tests, "wrench_turns_back_while_sneaking", WrenchTests::turnsBackWhileSneaking);
        add(tests, "wrench_reaches_every_direction", WrenchTests::reachesEveryDirection);
        add(tests, "wrench_power_follows", WrenchTests::powerFollows);
        add(tests, "wrench_leaves_other_blocks_alone", WrenchTests::leavesOtherBlocksAlone);
        add(tests, "wrench_has_recipe_and_tag", WrenchTests::hasRecipeAndTag);
        add(tests, "wire_tool_leads_from_the_generator_to_the_outlet", WireToolTests::leadsFromTheGeneratorToTheOutlet);
        add(tests, "wire_tool_fills_a_single_gap", WireToolTests::fillsASingleGap);
        add(tests, "wire_tool_connects_to_what_is_next_to_the_floor", WireToolTests::connectsToWhatIsNextToTheFloor);
        add(tests, "wire_tool_does_not_use_the_clicked_block", WireToolTests::doesNotUseTheClickedBlock);
        add(tests, "wire_tool_goes_around_obstacles", WireToolTests::goesAroundObstacles);
        add(tests, "wire_tool_takes_both_kinds_of_wire", WireToolTests::takesBothKindsOfWire);
        add(tests, "wire_tool_joins_two_generators", WireToolTests::joinsTwoGenerators);
        add(tests, "wire_tool_refuses_what_cannot_work", WireToolTests::refusesWhatCannotWork);
        add(tests, "wire_tool_does_not_load_the_chunk_of_a_far_away_start", WireToolTests::doesNotLoadTheChunkOfAFarAwayStart);
        add(tests, "wire_tool_picks_nothing_where_no_wire_connects", WireToolTests::picksNothingWhereNoWireConnects);
        add(tests, "wire_tool_sneaking_cancels", WireToolTests::sneakingCancels);
        add(tests, "wire_tool_esc_cancels", WireToolTests::escCancels);
        add(tests, "wire_tool_does_not_build_into_animals", WireToolTests::doesNotBuildIntoAnimals);
        add(tests, "wire_tool_respects_protected_land", WireToolTests::respectsProtectedLand);
        add(tests, "wire_tool_has_recipe", WireToolTests::hasRecipe);
        add(tests, "placement_connects_to_a_source", PlacementTests::connectsToASource);
        add(tests, "placement_connects_to_a_generator", PlacementTests::connectsToAGenerator);
        add(tests, "placement_continues_a_line", PlacementTests::continuesALine);
        add(tests, "placement_connects_to_a_line_without_power", PlacementTests::connectsToALineWithoutPower);
        add(tests, "placement_connects_next_to_the_clicked_block", PlacementTests::connectsNextToTheClickedBlock);
        add(tests, "placement_connects_to_every_side_of_an_outlet", PlacementTests::connectsToEverySideOfAnOutlet);
        add(tests, "placement_corner_leads_to_a_useful_side", PlacementTests::cornerLeadsToAUsefulSide);
        add(tests, "meter_shows_the_flow", PowerMeterTests::showsTheFlow);
        addAlone(tests, "meter_shows_an_overload", DEFAULT_MAX_TICKS, PowerMeterTests::showsAnOverload);
        addAlone(tests, "meter_works_without_limits", DEFAULT_MAX_TICKS, PowerMeterTests::worksWithoutLimits);
        add(tests, "meter_connects_on_five_sides", 400, PowerMeterTests::connectsOnFiveSides);
        add(tests, "meter_takes_only_two_wires", PowerMeterTests::takesOnlyTwoWires);
        add(tests, "meter_is_placed_at_the_end_of_a_line", PowerMeterTests::isPlacedAtTheEndOfALine);
        add(tests, "meter_connects_after_a_command", PowerMeterTests::connectsAfterACommand);
        add(tests, "meter_connects_to_the_wire_tool", PowerMeterTests::connectsToTheWireTool);
        add(tests, "meter_can_be_turned_and_mirrored", PowerMeterTests::canBeTurnedAndMirrored);
        add(tests, "meter_shortens_big_numbers", PowerMeterTests::shortensBigNumbers);
        add(tests, "meter_sends_its_display", PowerMeterTests::sendsItsDisplay);
        add(tests, "machines_have_recipes", MachineTests::haveRecipes);
        add(tests, "washing_needs_the_start_button", MachineTests::washingNeedsTheStartButton);
        add(tests, "washing_takes_time_per_durability", 300, MachineTests::washingTakesTimePerDurability);
        add(tests, "washing_needs_power_and_detergent", 300, MachineTests::washingNeedsPowerAndDetergent);
        add(tests, "washing_stops_when_the_armor_is_taken_out", MachineTests::washingStopsWhenTheArmorIsTakenOut);
        add(tests, "washing_continues_after_loading", MachineTests::washingContinuesAfterLoading);
        add(tests, "washing_machine_takes_only_armor_and_detergent", MachineTests::washingMachineTakesOnlyArmorAndDetergent);
        add(tests, "washing_machine_plugs_in_at_the_back", MachineTests::washingMachinePlugsInAtTheBack);
        add(tests, "microwave_plugs_in_everywhere_but_the_front", MachineTests::microwavePlugsInEverywhereButTheFront);
        add(tests, "microwave_needs_the_front_of_the_outlet", MachineTests::microwaveNeedsTheFrontOfTheOutlet);
        add(tests, "microwave_tells_about_an_overload", 300, MachineTests::microwaveTellsAboutAnOverload);
        add(tests, "microwave_cooks_what_a_furnace_cooks", MachineTests::microwaveCooksWhatAFurnaceCooks);
        add(tests, "microwave_makes_zombie_jerky", 300, MachineTests::microwaveMakesZombieJerky);
        add(tests, "microwave_waits_for_power_and_room", 500, MachineTests::microwaveWaitsForPowerAndRoom);
        add(tests, "charging_station_runs_on_an_outlet_below", MachineTests::chargingStationRunsOnAnOutletBelow);
        add(tests, "charging_station_needs_an_output_below", 200, MachineTests::chargingStationNeedsAnOutputBelow);
        add(tests, "charging_station_runs_on_a_generator", MachineTests::chargingStationRunsOnAGenerator);
        add(tests, "charging_station_can_overload_its_circuit", MachineTests::chargingStationCanOverloadItsCircuit);
        add(tests, "charging_station_charges", 200, MachineTests::chargingStationCharges);
        add(tests, "charging_station_holds_one_tool", MachineTests::chargingStationHoldsOneTool);
        add(tests, "charging_station_dust_bin_can_only_be_emptied", MachineTests::chargingStationDustBinCanOnlyBeEmptied);
        add(tests, "machine_overload_does_not_flicker", 300, MachineTests::tooManyMachinesDoNotFlicker);
        add(tests, "machine_hoppers_fill_and_empty", 300, MachineTests::hoppersFillAndEmptyMachines);
        add(tests, "machine_drops_its_items", MachineTests::machinesDropTheirItems);
        add(tests, "machine_front_faces_the_player", MachineTests::frontFacesThePlayer);
        add(tests, "flashlight_right_click_turns_it_on_and_off", FlashlightTests::rightClickTurnsItOnAndOff);
        add(tests, "flashlight_bar_shows_the_charge", FlashlightTests::barShowsTheCharge);
        add(tests, "flashlight_shines_only_while_selected", FlashlightTests::shinesOnlyWhileSelected);
        add(tests, "flashlight_loses_charge_while_in_use", 300, FlashlightTests::losesChargeWhileInUse);
        add(tests, "flashlight_light_leaves_the_world_as_it_was", FlashlightTests::lightLeavesTheWorldAsItWas);
        add(tests, "flashlight_blocks_can_be_placed_in_the_light", FlashlightTests::blocksCanBePlacedInTheLight);
        add(tests, "flashlight_left_over_light_goes_away", FlashlightTests::leftOverLightGoesAway);
        add(tests, "flashlight_has_recipe", FlashlightTests::hasRecipe);
        add(tests, "flashlight_light_cannot_be_obtained", FlashlightTests::lightCannotBeObtained);
        add(tests, "navigation_tablet_right_click_opens_the_map", NavigationTabletTests::rightClickOpensTheMap);
        add(tests, "navigation_tablet_loses_charge_only_while_open", 300, NavigationTabletTests::losesChargeOnlyWhileOpen);
        add(tests, "navigation_tablet_charges_in_the_station", 200, NavigationTabletTests::chargesInTheStation);
        add(tests, "navigation_tablet_map_has_the_player_in_the_middle", NavigationTabletTests::mapHasThePlayerInTheMiddle);
        add(tests, "navigation_tablet_map_shows_heights", NavigationTabletTests::mapShowsHeights);
        add(tests, "navigation_tablet_map_leaves_out_what_is_not_loaded", NavigationTabletTests::mapLeavesOutWhatIsNotLoaded);
        add(tests, "navigation_tablet_has_recipe", NavigationTabletTests::hasRecipe);
        add(tests, "mower_is_as_large_as_a_slab", RobotLawnmowerTests::isAsLargeAsASlab);
        add(tests, "mower_mows_the_whole_lawn", 6000, RobotLawnmowerTests::mowsTheWholeLawn);
        add(tests, "mower_gets_through_holes", 1600, RobotLawnmowerTests::getsThroughHoles);
        add(tests, "mower_cuts_and_collects_the_chosen_plants", 6000, RobotLawnmowerTests::cutsAndCollectsTheChosenPlants);
        add(tests, "mower_waits_with_a_full_collector", 6000, RobotLawnmowerTests::waitsWithAFullCollector);
        addAlone(tests, "mower_empties_its_collector_into_the_station", 1200, RobotLawnmowerTests::emptiesItsCollectorIntoTheStation);
        add(tests, "mower_dialog_chooses_the_plants", RobotLawnmowerTests::dialogChoosesThePlants);
        add(tests, "mower_gives_up_soon_when_it_gets_nowhere", 800, RobotLawnmowerTests::givesUpSoonWhenItGetsNowhere);
        addAlone(tests, "mower_charges_and_goes_on", 3000, RobotLawnmowerTests::chargesAndGoesOn);
        addAlone(tests, "mower_chooses_the_nearest_station_with_power", 600, RobotLawnmowerTests::choosesTheNearestStationWithPower);
        addAlone(tests, "mower_waits_at_a_station_without_power", 600, RobotLawnmowerTests::waitsAtAStationWithoutPower);
        addAlone(tests, "mower_waits_for_a_station", 800, RobotLawnmowerTests::waitsForAStation);
        add(tests, "mower_right_click_turns_it_off_and_on", 200, RobotLawnmowerTests::rightClickTurnsItOffAndOn);
        add(tests, "mower_sneaking_opens_the_dialog", RobotLawnmowerTests::sneakingOpensTheDialog);
        addAlone(tests, "mower_rests_at_night", 800, RobotLawnmowerTests::restsAtNight);
        addAlone(tests, "mower_follows_the_schedule", 200, RobotLawnmowerTests::followsTheSchedule);
        add(tests, "mower_keeps_its_state_when_saved", RobotLawnmowerTests::keepsItsStateWhenSaved);
        add(tests, "mower_one_hit_picks_it_up", RobotLawnmowerTests::oneHitPicksItUp);
        add(tests, "mower_has_recipe", RobotLawnmowerTests::hasRecipe);
        add(tests, "vacuum_fits_through_a_door", RoboticVacuumTests::fitsThroughADoor);
        add(tests, "vacuum_cleans_the_next_room", 6000, RoboticVacuumTests::cleansTheNextRoom);
        add(tests, "vacuum_does_not_open_doors", 6000, RoboticVacuumTests::doesNotOpenDoors);
        add(tests, "vacuum_takes_the_stairs", 9000, RoboticVacuumTests::takesTheStairs);
        addUnderTheSky(tests, "vacuum_never_leaves_the_house", 3000, RoboticVacuumTests::neverLeavesTheHouse);
        addUnderTheSky(tests, "vacuum_does_not_work_outdoors", DEFAULT_MAX_TICKS, RoboticVacuumTests::doesNotWorkOutdoors);
        add(tests, "vacuum_stays_within_twenty_blocks", 3000, RoboticVacuumTests::staysWithinTwentyBlocks);
        add(tests, "vacuum_waits_with_a_full_bin", 3000, RoboticVacuumTests::waitsWithAFullBin);
        add(tests, "vacuum_empties_its_bin_into_the_station", 6000, RoboticVacuumTests::emptiesItsBinIntoTheStation);
        add(tests, "vacuum_empties_its_bin_when_it_rests", 3000, RoboticVacuumTests::emptiesItsBinWhenItRests);
        add(tests, "vacuum_waits_at_a_full_station", 6000, RoboticVacuumTests::waitsAtAFullStation);
        add(tests, "vacuum_charges_and_goes_on", 4000, RoboticVacuumTests::chargesAndGoesOn);
        add(tests, "vacuum_right_click_turns_it_off_and_on", RoboticVacuumTests::rightClickTurnsItOffAndOn);
        add(tests, "vacuum_sneaking_opens_the_dialog", RoboticVacuumTests::sneakingOpensTheDialog);
        add(tests, "vacuum_keeps_its_bin_when_saved", RoboticVacuumTests::keepsItsBinWhenSaved);
        add(tests, "vacuum_one_hit_picks_it_up", RoboticVacuumTests::oneHitPicksItUp);
        add(tests, "vacuum_has_recipe", RoboticVacuumTests::hasRecipe);
        add(tests, "paintbrush_keeps_kind_and_state", PaintbrushTests::keepsKindAndState);
        add(tests, "paintbrush_every_facade_works", PaintbrushTests::everyFacadeWorks);
        add(tests, "paintbrush_paints_plain_blocks", PaintbrushTests::paintsPlainBlocks);
        add(tests, "paintbrush_leaves_other_blocks_alone", PaintbrushTests::leavesOtherBlocksAlone);
        add(tests, "paintbrush_sometimes_paints_nothing", PaintbrushTests::sometimesPaintsNothing);
        add(tests, "paintbrush_painted_line_keeps_working", PaintbrushTests::paintedLineKeepsWorking);
        add(tests, "paintbrush_dialog_chooses_the_facade", PaintbrushTests::dialogChoosesTheFacade);
        add(tests, "paintbrush_has_recipe", PaintbrushTests::hasRecipe);
        add(tests, "turbine_powers_two_lamps", WindTurbineTests::powersTwoLamps);
        add(tests, "turbine_power_comes_out_at_the_bottom",
                helper -> WindTurbineTests.powerComesOutAtTheBottom(helper, ModBlocks.SMALL_WIND_TURBINE.get()));
        add(tests, "turbine_turns_only_while_connected",
                helper -> WindTurbineTests.turnsOnlyWhileConnected(helper, ModBlocks.SMALL_WIND_TURBINE.get()));
        addAlone(tests, "turbine_supplies_twice_as_much_in_a_thunderstorm", DEFAULT_MAX_TICKS, helper ->
                WindTurbineTests.suppliesTwiceAsMuchInAThunderstorm(helper, ModBlocks.SMALL_WIND_TURBINE.get(), 20, 3));
        add(tests, "large_turbine_power_comes_out_at_the_bottom",
                helper -> WindTurbineTests.powerComesOutAtTheBottom(helper, ModBlocks.LARGE_WIND_TURBINE.get()));
        add(tests, "large_turbine_turns_only_while_connected",
                helper -> WindTurbineTests.turnsOnlyWhileConnected(helper, ModBlocks.LARGE_WIND_TURBINE.get()));
        addAlone(tests, "large_turbine_supplies_twice_as_much_in_a_thunderstorm", DEFAULT_MAX_TICKS, helper ->
                WindTurbineTests.suppliesTwiceAsMuchInAThunderstorm(helper, ModBlocks.LARGE_WIND_TURBINE.get(), 40, 5));
        add(tests, "large_turbine_has_two_halves", WindTurbineTests::largeOneHasTwoHalves);
        add(tests, "large_turbine_breaks_as_one_block", WindTurbineTests::largeOneBreaksAsOneBlock);
        add(tests, "small_turbine_has_recipe", WindTurbineTests::smallOneHasRecipe);
        add(tests, "large_turbine_has_recipe", WindTurbineTests::largeOneHasRecipe);
        add(tests, "reactor_right_click_turns_it_on_and_off", PortableReactorTests::rightClickTurnsItOnAndOff);
        add(tests, "reactor_powers_all_sides_but_the_front", PortableReactorTests::powersAllSidesButTheFront);
        add(tests, "reactor_supplies_1000_watts", PortableReactorTests::supplies1000Watts);
        add(tests, "reactor_hurts_players_nearby", 200, PortableReactorTests::hurtsPlayersNearby);
        add(tests, "reactor_two_hurt_like_one", PortableReactorTests::twoReactorsHurtLikeOne);
        add(tests, "reactor_armor_does_not_help", PortableReactorTests::armorDoesNotHelp);
        add(tests, "reactor_has_death_messages", PortableReactorTests::hasDeathMessages);
        add(tests, "reactor_has_recipe", PortableReactorTests::hasRecipe);
        add(tests, "reactor_drops_itself", PortableReactorTests::dropsItself);
        add(tests, "hazmat_whole_suit_protects", HazmatSuitTests::wholeSuitProtects);
        add(tests, "hazmat_part_of_the_suit_protects_partly", HazmatSuitTests::partOfTheSuitProtectsPartly);
        add(tests, "hazmat_wears_out_within_4_blocks", HazmatSuitTests::wearsOutWithin4Blocks);
        add(tests, "hazmat_does_not_wear_out_at_a_reactor_that_is_off", HazmatSuitTests::doesNotWearOutWhileTheReactorIsOff);
        add(tests, "hazmat_two_reactors_wear_it_out_like_one", HazmatSuitTests::twoReactorsWearItOutLikeOne);
        add(tests, "hazmat_breaks", HazmatSuitTests::breaks);
        add(tests, "hazmat_is_armor", HazmatSuitTests::isArmor);
        add(tests, "hazmat_has_recipes", HazmatSuitTests::hasRecipes);
        // These change the time and the weather.
        addAlone(tests, "solar_panel_works_by_day", 300, SolarPanelTests::worksByDay);
        addAlone(tests, "solar_panel_needs_a_clear_sky", 20_000, SolarPanelTests::needsAClearSky);
        addAlone(tests, "solar_panel_charges_a_bank_for_the_night", 300, SolarPanelTests::chargesABankForTheNight);
        addAlone(tests, "solar_panel_power_comes_out_at_the_bottom", DEFAULT_MAX_TICKS, SolarPanelTests::powerComesOutAtTheBottom);
        addAlone(tests, "solar_panel_powers_only_wires_and_wired_blocks", 200, SolarPanelTests::powersOnlyWiresAndWiredBlocks);
        add(tests, "solar_panel_is_as_big_as_a_slab", SolarPanelTests::isAsBigAsASlab);
        add(tests, "solar_panel_has_recipe", SolarPanelTests::hasRecipe);
        add(tests, "bank_takes_over_from_the_generator", PowerBankTests::takesOverFromTheGenerator);
        add(tests, "bank_helps_a_weak_generator", PowerBankTests::helpsAWeakGenerator);
        add(tests, "bank_stores_what_is_left_over", 200, PowerBankTests::storesWhatIsLeftOver);
        add(tests, "bank_fills_up_and_stops", 200, PowerBankTests::fillsUpAndStops);
        add(tests, "bank_runs_out_of_power", 200, PowerBankTests::runsOutOfPower);
        add(tests, "bank_empty_one_starts_late", 200, PowerBankTests::emptyOneStartsLate);
        add(tests, "bank_can_be_overloaded", PowerBankTests::canBeOverloaded);
        addAlone(tests, "bank_works_without_limits", DEFAULT_MAX_TICKS, PowerBankTests::worksWithoutLimits);
        add(tests, "bank_connects_on_all_sides_but_the_front", PowerBankTests::connectsOnAllSidesButTheFront);
        add(tests, "bank_front_faces_the_player", PowerBankTests::frontFacesThePlayer);
        add(tests, "bank_keeps_its_power_when_saved", PowerBankTests::keepsItsPowerWhenSaved);
        add(tests, "bank_has_recipe", PowerBankTests::hasRecipe);
        add(tests, "energy_converter_makes_fe_of_what_is_left_over", 200, EnergyConverterTests::makesFeOfWhatIsLeftOver);
        add(tests, "energy_converter_takes_nothing_from_the_lamps", 200, EnergyConverterTests::takesNothingFromTheLamps);
        add(tests, "energy_converter_helps_a_weak_generator", 200, EnergyConverterTests::helpsAWeakGenerator);
        add(tests, "energy_converter_keeps_its_fe_while_the_generator_is_strong_enough", 200, EnergyConverterTests::keepsItsFeWhileTheGeneratorIsStrongEnough);
        add(tests, "energy_converter_supplies_until_it_is_empty", 200, EnergyConverterTests::suppliesUntilItIsEmpty);
        add(tests, "energy_converter_can_be_overloaded", 200, EnergyConverterTests::canBeOverloaded);
        add(tests, "energy_converter_fills_up_and_stops", 200, EnergyConverterTests::fillsUpAndStops);
        add(tests, "energy_converter_gives_fe_to_the_block_in_front", 200, EnergyConverterTests::givesFeToTheBlockInFront);
        add(tests, "energy_converter_other_mods_use_only_the_front", 200, EnergyConverterTests::otherModsUseOnlyTheFront);
        add(tests, "energy_converter_wires_connect_on_all_sides_but_the_front", 200, EnergyConverterTests::wiresConnectOnAllSidesButTheFront);
        add(tests, "energy_converter_switch_changes_the_direction", 200, EnergyConverterTests::switchChangesTheDirection);
        add(tests, "energy_converter_front_faces_the_player", 200, EnergyConverterTests::frontFacesThePlayer);
        add(tests, "energy_converter_keeps_its_fe_when_saved", 200, EnergyConverterTests::keepsItsFeWhenSaved);
        add(tests, "energy_converter_has_recipe", 200, EnergyConverterTests::hasRecipe);
        add(tests, "tv_takes_power_only_at_the_back", VintageTvTests::takesPowerOnlyAtTheBack);
        add(tests, "tv_needs_the_front_of_an_outlet", VintageTvTests::needsTheFrontOfAnOutlet);
        add(tests, "tv_right_click_goes_through_the_channels", VintageTvTests::rightClickGoesThroughTheChannels);
        add(tests, "tv_keeps_the_channel_without_power", VintageTvTests::keepsTheChannelWithoutPower);
        add(tests, "tv_plays_videos_on_all_channels_but_the_first", VintageTvTests::playsVideosOnAllChannelsButTheFirst);
        add(tests, "tv_remembers_when_the_video_started", VintageTvTests::remembersWhenTheVideoStarted);
        add(tests, "tv_uses_power_only_while_it_is_on", VintageTvTests::usesPowerOnlyWhileItIsOn);
        add(tests, "tv_overload_turns_the_screen_off", VintageTvTests::overloadTurnsTheScreenOff);
        add(tests, "tv_sneaking_changes_the_channel_too", VintageTvTests::sneakingChangesTheChannelToo);
        add(tests, "tv_keeps_the_start_when_saved", VintageTvTests::keepsTheStartWhenSaved);
        add(tests, "tv_front_faces_the_player", VintageTvTests::frontFacesThePlayer);
        add(tests, "tv_has_recipe", VintageTvTests::hasRecipe);
        add(tests, "vcr_plays_only_on_the_left_top_and_right", VcrTests::playsOnlyOnTheLeftTopAndRight);
        add(tests, "vcr_has_to_touch_the_tv", VcrTests::hasToTouchTheTv);
        add(tests, "vcr_right_click_puts_the_tape_in_and_takes_it_out", VcrTests::rightClickPutsTheTapeInAndTakesItOut);
        add(tests, "vcr_another_tape_replaces_the_first", VcrTests::anotherTapeReplacesTheFirst);
        add(tests, "vcr_other_items_take_the_tape_out", VcrTests::otherItemsTakeTheTapeOut);
        add(tests, "vcr_creative_players_keep_one_tape", VcrTests::creativePlayersKeepOneTape);
        add(tests, "vcr_needs_power", VcrTests::needsPower);
        add(tests, "vcr_takes_power_only_at_the_back", VcrTests::takesPowerOnlyAtTheBack);
        add(tests, "vcr_uses_power_only_with_a_tape", VcrTests::usesPowerOnlyWithATape);
        add(tests, "vcr_click_on_the_tv_only_turns_it_off_during_a_tape", VcrTests::clickOnTheTvOnlyTurnsItOffDuringATape);
        add(tests, "vcr_drops_the_tape_when_it_breaks", VcrTests::dropsTheTapeWhenItBreaks);
        add(tests, "vcr_keeps_the_tape_when_saved", VcrTests::keepsTheTapeWhenSaved);
        add(tests, "vcr_front_faces_the_player", VcrTests::frontFacesThePlayer);
        add(tests, "vcr_has_recipe", VcrTests::hasRecipe);
        add(tests, "vcr_every_tape_has_recipe", VcrTests::everyTapeHasRecipe);
        add(tests, "radio_takes_power_only_at_the_back", VintageRadioTests::takesPowerOnlyAtTheBack);
        add(tests, "radio_right_click_goes_through_the_programs", VintageRadioTests::rightClickGoesThroughThePrograms);
        add(tests, "radio_remembers_when_the_program_started", VintageRadioTests::remembersWhenTheProgramStarted);
        add(tests, "radio_runs_on_one_small_wind_turbine", VintageRadioTests::runsOnOneSmallWindTurbine);
        add(tests, "radio_front_faces_the_player", VintageRadioTests::frontFacesThePlayer);
        add(tests, "radio_has_recipe", VintageRadioTests::hasRecipe);
        add(tests, "computer_takes_power_only_at_the_back", ComputerTests::takesPowerOnlyAtTheBack);
        add(tests, "computer_power_button_turns_it_on_and_off", ComputerTests::powerButtonTurnsItOnAndOff);
        add(tests, "computer_keeps_the_painting_when_saved", ComputerTests::keepsThePaintingWhenSaved);
        add(tests, "computer_canvas_is_as_big_as_a_map", ComputerTests::canvasIsAsBigAsAMap);
        add(tests, "computer_closes_when_the_block_is_gone", ComputerTests::closesWhenTheBlockIsGone);
        add(tests, "computer_finds_the_other_players", ComputerTests::findsTheOtherPlayers);
        addAlone(tests, "computer_knows_the_weather", 100, ComputerTests::knowsTheWeather);
        add(tests, "computer_and_printer_front_faces_the_player", ComputerTests::frontFacesThePlayer);
        add(tests, "computer_and_printer_have_recipes", ComputerTests::haveRecipes);
        add(tests, "printer_takes_power_only_at_the_back", PrinterTests::takesPowerOnlyAtTheBack);
        add(tests, "printer_right_click_puts_in_up_to_one_stack", PrinterTests::rightClickPutsInUpToOneStack);
        add(tests, "printer_creative_players_keep_their_maps", PrinterTests::creativePlayersKeepTheirMaps);
        add(tests, "printer_other_items_open_the_dialog", PrinterTests::otherItemsOpenTheDialog);
        add(tests, "printer_only_slot_takes_only_empty_maps", PrinterTests::onlySlotTakesOnlyEmptyMaps);
        add(tests, "printer_has_to_be_on_the_left_or_right", PrinterTests::hasToBeOnTheLeftOrRight);
        add(tests, "printer_prints_the_painting_on_a_map", 200, PrinterTests::printsThePaintingOnAMap);
        add(tests, "printer_works_for_two_computers", 300, PrinterTests::worksForTwoComputers);
        add(tests, "printer_goes_on_after_a_power_cut", 300, PrinterTests::goesOnAfterAPowerCut);
        add(tests, "printer_only_prints_for_a_running_computer", PrinterTests::onlyPrintsForARunningComputer);
        add(tests, "printer_map_comes_out_at_the_top_if_the_front_is_blocked", 200,
                PrinterTests::mapComesOutAtTheTopIfTheFrontIsBlocked);
        add(tests, "printer_drops_the_maps_when_it_breaks", PrinterTests::dropsTheMapsWhenItBreaks);
        return tests;
    }

    private static void add(Map<String, Test> tests, String name, Consumer<GameTestHelper> function) {
        add(tests, name, DEFAULT_MAX_TICKS, function);
    }

    private static void add(Map<String, Test> tests, String name, int maxTicks, Consumer<GameTestHelper> function) {
        add(tests, name, new Test(maxTicks, false, Rotation.NONE, false, function));
    }

    /** Adds a test without the invisible ceiling that the others have. */
    private static void addUnderTheSky(Map<String, Test> tests, String name, int maxTicks, Consumer<GameTestHelper> function) {
        add(tests, name, new Test(maxTicks, false, Rotation.NONE, true, function));
    }

    /** Adds a test that does not run at the same time as others, because it looks at something all of them share. */
    private static void addAlone(Map<String, Test> tests, String name, int maxTicks, Consumer<GameTestHelper> function) {
        add(tests, name, new Test(maxTicks, true, Rotation.NONE, false, function));
    }

    private static void add(Map<String, Test> tests, String name, Test test) {
        if (tests.put(name, test) != null) {
            throw new IllegalStateException("Two game tests are called " + name);
        }
    }

    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        // Every entry needs an object of its own, also if several tests share a method.
        event.register(Registries.TEST_FUNCTION, helper ->
                TESTS.forEach((name, test) -> helper.register(ElectricityPower.id(name), testHelper -> run(test, testHelper))));
    }

    /** Every test starts with the default settings, no matter what the server or the test before uses. */
    private static void run(Test test, GameTestHelper helper) {
        PowerNetwork.get(helper.getLevel()).useSettings(PowerSettings.defaults());
        test.function().accept(helper);
    }

    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> together = event.registerEnvironment(ElectricityPower.id("default"));
        TESTS.forEach((name, test) -> {
            // Tests with the same environment run at the same time.
            Holder<TestEnvironmentDefinition<?>> environment =
                    test.alone() ? event.registerEnvironment(ElectricityPower.id(name)) : together;
            event.registerTest(ElectricityPower.id(name), new FunctionGameTestInstance(
                    ResourceKey.create(Registries.TEST_FUNCTION, ElectricityPower.id(name)),
                    new TestData<>(environment, Level.OVERWORLD, EMPTY_STRUCTURE, test.maxTicks(), 0, true, test.rotation(),
                            false, 1, 1, test.underTheSky(), 0)));
        });
    }
}
