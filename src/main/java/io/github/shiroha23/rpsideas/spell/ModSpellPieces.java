package io.github.shiroha23.rpsideas.spell;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.registry.ModRegistries;
import io.github.shiroha23.rpsideas.spell.macro.PieceMacros;
import io.github.shiroha23.rpsideas.spell.operator.bitwise.PieceBitwiseOperators;
import io.github.shiroha23.rpsideas.spell.operator.energy.PieceEnergyOperators;
import io.github.shiroha23.rpsideas.spell.operator.entity.PieceEntityOperators;
import io.github.shiroha23.rpsideas.spell.operator.math.PieceMathOperators;
import io.github.shiroha23.rpsideas.spell.operator.string.PieceStringOperators;
import io.github.shiroha23.rpsideas.spell.operator.vector.PieceRaycastOperators;
import io.github.shiroha23.rpsideas.spell.operator.vector.PieceVectorOperators;
import io.github.shiroha23.rpsideas.spell.other.PieceInOutConnector;
import io.github.shiroha23.rpsideas.spell.selector.PieceSelectors;
import io.github.shiroha23.rpsideas.spell.trick.PieceBlockTricks;
import io.github.shiroha23.rpsideas.spell.trick.PieceBroadcastTricks;
import io.github.shiroha23.rpsideas.spell.trick.PieceConjureTricks;
import io.github.shiroha23.rpsideas.spell.trick.PieceEntityTricks;
import io.github.shiroha23.rpsideas.spell.trick.PieceMiscTricks;
import io.github.shiroha23.rpsideas.spell.trick.PieceWorldTricks;
import net.minecraft.resources.ResourceLocation;
import vazkii.psi.api.spell.SpellPiece;
import vazkii.psi.api.spell.SpellPieceType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers every spell piece and records which piece group it belongs to. The groups are written
 * to data packs by datagen ({@code data/rpsideas/psi/spell_piece_group}).
 * <p>
 * Piece names are kept from the original mod so translations and textures carry over. Pieces that
 * Psi now ships itself (tau, list operations, block property operators, ...) are not registered.
 */
public final class ModSpellPieces {

    /** A piece group: its main piece and the other pieces, by registry name. */
    public record Group(String name, ResourceLocation main, List<ResourceLocation> pieces) {}

    private static final Map<String, GroupBuilder> GROUPS = new LinkedHashMap<>();

    // Group names
    public static final String RADIX_NUMERICS = "radix_numerics";
    public static final String TRIGONOMETRY = "trigonometry";
    public static final String SECONDARY_OPERATORS = "secondary_operators";
    public static final String SECONDARY_VECTORS = "secondary_vectors";
    public static final String MACROS = "macros";
    public static final String STRING_OPERATIONS = "string_operations";
    public static final String ENTITY_QUERIES = "entity_queries";
    public static final String BLOCK_PROPERTIES = "block_properties";
    public static final String ADVANCED_LOOPCAST_CONTROL = "advanced_loopcast_control";
    public static final String BLOCK_CONJURATION = "block_conjuration";
    public static final String REDSTONE_CONJURATION = "redstone_conjuration";
    public static final String BLOCK_WORKS = "block_works";
    public static final String LIVING_MANIPULATION = "living_manipulation";
    public static final String MOVEMENT = "movement";
    public static final String SMELTERY = "smeltery";
    public static final String VISUAL_AUDITIVE = "visual_auditive";
    public static final String INTER_CAD = "inter_cad";

    static {
        // Radix numerics
        main(RADIX_NUMERICS, "operator_bitwise_not", PieceBitwiseOperators.Not.class);
        piece(RADIX_NUMERICS, "operator_bitwise_and", PieceBitwiseOperators.And.class);
        piece(RADIX_NUMERICS, "operator_bitwise_or", PieceBitwiseOperators.Or.class);
        piece(RADIX_NUMERICS, "operator_bitwise_xor", PieceBitwiseOperators.Xor.class);
        piece(RADIX_NUMERICS, "operator_bitwise_shl", PieceBitwiseOperators.ShiftLeft.class);
        piece(RADIX_NUMERICS, "operator_bitwise_shr", PieceBitwiseOperators.ShiftRight.class);
        piece(RADIX_NUMERICS, "operator_bitwise_logic_shr", PieceBitwiseOperators.LogicalShiftRight.class);
        piece(RADIX_NUMERICS, "operator_visualize_number", PieceMathOperators.VisualizeNumber.class);
        piece(RADIX_NUMERICS, "operator_swizzle", PieceMathOperators.Swizzle.class);

        // Trigonometry extras
        main(TRIGONOMETRY, "operator_to_degrees", PieceMathOperators.ToDegrees.class);
        piece(TRIGONOMETRY, "operator_to_radians", PieceMathOperators.ToRadians.class);

        // Secondary operators
        main(SECONDARY_OPERATORS, "operator_truncate", PieceMathOperators.Truncate.class);
        piece(SECONDARY_OPERATORS, "operator_distance_from_ground", PieceEntityOperators.DistanceFromGround.class);
        piece(SECONDARY_OPERATORS, "selector_eidos_timestamp", PieceSelectors.EidosTimestamp.class);
        piece(SECONDARY_OPERATORS, "in_out_connector", PieceInOutConnector.class);

        // Vector operators II
        main(SECONDARY_VECTORS, "vector_fallback", PieceVectorOperators.Fallback.class);
        piece(SECONDARY_VECTORS, "strong_vector_raycast", PieceRaycastOperators.Strong.class);
        piece(SECONDARY_VECTORS, "strong_vector_raycast_axis", PieceRaycastOperators.StrongAxis.class);
        piece(SECONDARY_VECTORS, "operator_weak_raycast", PieceRaycastOperators.Weak.class);
        piece(SECONDARY_VECTORS, "operator_weak_raycast_axis", PieceRaycastOperators.WeakAxis.class);
        piece(SECONDARY_VECTORS, "vector_suppress", PieceVectorOperators.Suppress.class);

        // Macros
        main(MACROS, "macro_caster_raycast", PieceMacros.Raycast.class);
        piece(MACROS, "macro_caster_raycast_axis", PieceMacros.RaycastAxis.class);
        piece(MACROS, "macro_caster_strong_raycast", PieceMacros.StrongRaycast.class);
        piece(MACROS, "macro_caster_strong_raycast_axis", PieceMacros.StrongRaycastAxis.class);
        piece(MACROS, "macro_caster_weak_raycast", PieceMacros.WeakRaycast.class);
        piece(MACROS, "macro_caster_weak_raycast_axis", PieceMacros.WeakRaycastAxis.class);
        piece(MACROS, "macro_defaulted_vector", PieceMacros.DefaultedVector.class);

        // Strings and comments
        main(STRING_OPERATIONS, "operator_get_comment", PieceStringOperators.GetComment.class);
        piece(STRING_OPERATIONS, "operator_get_comment_number", PieceStringOperators.GetCommentNumber.class);
        piece(STRING_OPERATIONS, "operator_evaluate_comment", PieceStringOperators.EvaluateComment.class);
        piece(STRING_OPERATIONS, "operator_comment_format", PieceStringOperators.CommentFormat.class);
        piece(STRING_OPERATIONS, "operator_string_concatenate", PieceStringOperators.Concatenate.class);
        piece(STRING_OPERATIONS, "operator_string_join", PieceStringOperators.JoinWithSpace.class);
        piece(STRING_OPERATIONS, "operator_get_sign_text", PieceStringOperators.GetSignText.class);
        piece(STRING_OPERATIONS, "trick_labeled_debug", PieceMiscTricks.LabeledDebugTrick.class);
        piece(STRING_OPERATIONS, "trick_labeled_channeled_debug", PieceMiscTricks.LabeledChanneledDebug.class);

        // Entity lists and queries
        main(ENTITY_QUERIES, "selector_empty_list", PieceSelectors.EmptyList.class);
        piece(ENTITY_QUERIES, "selector_list_filter", PieceSelectors.ListFilter.class);
        piece(ENTITY_QUERIES, "selector_visible_entities", PieceSelectors.VisibleEntities.class);
        piece(ENTITY_QUERIES, "selector_affected_by_potions", PieceEntityOperators.AffectedByPotions.class);
        piece(ENTITY_QUERIES, "operator_is_visible", PieceEntityOperators.IsVisible.class);
        piece(ENTITY_QUERIES, "operator_max_entity_health", PieceEntityOperators.MaxHealth.class);

        // Block properties (energy)
        main(BLOCK_PROPERTIES, "operator_stored_energy", PieceEnergyOperators.Stored.class);
        piece(BLOCK_PROPERTIES, "operator_max_energy_stored", PieceEnergyOperators.MaxStored.class);
        piece(BLOCK_PROPERTIES, "operator_max_input", PieceEnergyOperators.MaxInput.class);
        piece(BLOCK_PROPERTIES, "operator_max_output", PieceEnergyOperators.MaxOutput.class);
        piece(BLOCK_PROPERTIES, "operator_can_receive_energy", PieceEnergyOperators.CanReceive.class);
        piece(BLOCK_PROPERTIES, "operator_can_extract_energy", PieceEnergyOperators.CanExtract.class);
        piece(BLOCK_PROPERTIES, "operator_get_damage", PieceEntityOperators.GetDamage.class);
        piece(BLOCK_PROPERTIES, "operator_vector_ruler_origin", PieceVectorOperators.RulerOrigin.class);

        // Advanced loopcast control
        main(ADVANCED_LOOPCAST_CONTROL, "selector_number_charges", PieceSelectors.NumberCharges.class);
        piece(ADVANCED_LOOPCAST_CONTROL, "trick_supress_next_trick", PieceMiscTricks.SuppressNextTrick.class);
        piece(ADVANCED_LOOPCAST_CONTROL, "trick_slot_match", PieceMiscTricks.SlotMatch.class);
        piece(ADVANCED_LOOPCAST_CONTROL, "selector_keypad", PieceSelectors.KeypadDigit.class);

        // Block conjuration
        main(BLOCK_CONJURATION, "trick_conjure_ethereal_block", PieceConjureTricks.Ethereal.class);
        piece(BLOCK_CONJURATION, "trick_conjure_ethereal_block_sequence", PieceConjureTricks.EtherealSequence.class);
        piece(BLOCK_CONJURATION, "trick_conjure_gravity", PieceConjureTricks.Gravity.class);
        piece(BLOCK_CONJURATION, "trick_conjure_gravity_sequence", PieceConjureTricks.GravitySequence.class);

        // Alternate (redstone) conjuration
        main(REDSTONE_CONJURATION, "trick_pulsar", PieceConjureTricks.Pulsar.class);
        piece(REDSTONE_CONJURATION, "trick_pulsar_sequence", PieceConjureTricks.PulsarSequence.class);
        piece(REDSTONE_CONJURATION, "trick_pulsar_light", PieceConjureTricks.PulsarLight.class);
        piece(REDSTONE_CONJURATION, "trick_conjure_star", PieceConjureTricks.Star.class);

        // Block works
        main(BLOCK_WORKS, "trick_plant", PieceBlockTricks.Plant.class);
        piece(BLOCK_WORKS, "trick_plant_sequence", PieceBlockTricks.PlantSequence.class);
        piece(BLOCK_WORKS, "trick_freeze_block", PieceBlockTricks.Freeze.class);
        piece(BLOCK_WORKS, "trick_rotate_block", PieceBlockTricks.Rotate.class);

        // Living manipulation
        main(LIVING_MANIPULATION, "trick_flashbang", PieceEntityTricks.Flashbang.class);
        piece(LIVING_MANIPULATION, "trick_soothe", PieceEntityTricks.Soothe.class);
        piece(LIVING_MANIPULATION, "trick_riot", PieceEntityTricks.Riot.class);
        piece(LIVING_MANIPULATION, "trick_clairvoyance", PieceWorldTricks.Clairvoyance.class);
        piece(LIVING_MANIPULATION, "trick_summon_hail", PieceWorldTricks.SummonHail.class);

        // Visual and auditive
        main(VISUAL_AUDITIVE, "trick_conjure_text", PieceWorldTricks.ConjureText.class);
        piece(VISUAL_AUDITIVE, "trick_firework", PieceWorldTricks.Firework.class);
        piece(VISUAL_AUDITIVE, "trick_silence", PieceWorldTricks.Silence.class);

        // Inter-CAD communication
        main(INTER_CAD, "trick_num_broadcast", PieceBroadcastTricks.Broadcast.class);
        piece(INTER_CAD, "selector_transmission", PieceBroadcastTricks.Transmission.class);

        // Movement
        main(MOVEMENT, "trick_open_elytra", PieceEntityTricks.OpenElytra.class);
        piece(MOVEMENT, "trick_close_elytra", PieceEntityTricks.CloseElytra.class);

        // Smeltery
        main(SMELTERY, "trick_repair", PieceMiscTricks.Repair.class);
    }

    private ModSpellPieces() {}

    /** Called from the mod constructor so the static registrations above run before registry events. */
    public static void init() {}

    public static List<Group> groups() {
        List<Group> out = new ArrayList<>();
        for (GroupBuilder builder : GROUPS.values()) {
            if (builder.main == null) {
                throw new IllegalStateException("Spell piece group " + builder.name + " has no main piece");
            }
            out.add(new Group(builder.name, builder.main, Collections.unmodifiableList(builder.pieces)));
        }
        return out;
    }

    private static void main(String group, String name, Class<? extends SpellPiece> clazz) {
        GroupBuilder builder = register(group, name, clazz);
        if (builder.main != null) {
            throw new IllegalStateException("Spell piece group " + group + " already has a main piece");
        }
        builder.main = RPSIdeas.id(name);
    }

    private static void piece(String group, String name, Class<? extends SpellPiece> clazz) {
        register(group, name, clazz).pieces.add(RPSIdeas.id(name));
    }

    private static GroupBuilder register(String group, String name, Class<? extends SpellPiece> clazz) {
        ModRegistries.SPELL_PIECES.register(name, () -> SpellPieceType.ofClass(clazz));
        return GROUPS.computeIfAbsent(group, GroupBuilder::new);
    }

    private static final class GroupBuilder {
        final String name;
        ResourceLocation main;
        final List<ResourceLocation> pieces = new ArrayList<>();

        GroupBuilder(String name) {
            this.name = name;
        }
    }
}
