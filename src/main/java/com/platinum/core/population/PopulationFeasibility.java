package com.platinum.core.population;

import java.util.ArrayList;
import java.util.List;

/**
 * LP-01 feasibility gate: which server-side entity representation may carry
 * the Living Population, decided by evidence rather than assumption.
 *
 * <p>The specification is explicit: a client-only fake-player packet
 * illusion is not sufficient, because ordinary mobs must recognise and
 * attack population NPCs; NMS or version-pinned packet tricks need a
 * documented compatibility decision and owner review. The Paper Mannequin
 * is the provisional native candidate, but API signatures alone do not
 * prove pathfinding, melee behaviour, knockback, death/loot or chunk
 * persistence, so it stays PROTOTYPE_ONLY until every critical criterion
 * has disposable-Paper evidence. READY_FOR_LP02 is still not a production
 * selection: it only permits building identity/persistence on top.
 *
 * <p>Pure evaluation, no entity is spawned here. no 5 Sleeves coupling.
 */
public final class PopulationFeasibility {

    public enum Candidate {
        /** Paper Mannequin: damageable living entity with profile skin. */
        PAPER_MANNEQUIN,
        /** Another native living entity plus controlled presentation. */
        NATIVE_LIVING_ENTITY,
        /** Explicitly versioned disguise/NPC adapter; needs owner review. */
        VERSIONED_ADAPTER,
        /** Packet-only player illusion: rejected by specification. */
        PACKET_ONLY_ILLUSION
    }

    /** Critical criteria that must all be proven together on disposable Paper. */
    public enum Criterion {
        PLAYER_LIKE_SKIN,
        VISIBLE_NAMETAG,
        MOB_TARGETING,
        DAMAGE_AND_KNOCKBACK,
        PATHFINDING_MOVEMENT,
        EQUIPMENT_RENDERING,
        DEATH_AND_LOOT,
        CHUNK_PERSISTENCE,
        NO_PLAYER_SLOT_OR_TAB_LIST
    }

    /** Evidence flags from the LP-01 prototype; false means unproven. */
    public record Evidence(boolean playerLikeSkin, boolean visibleNametag,
                           boolean mobTargeting, boolean damageAndKnockback,
                           boolean pathfindingMovement, boolean equipmentRendering,
                           boolean deathAndLoot, boolean chunkPersistence,
                           boolean noPlayerSlotOrTabList) {

        public static Evidence none() {
            return new Evidence(false, false, false, false, false, false, false, false, false);
        }

        boolean proven(Criterion criterion) {
            return switch (criterion) {
                case PLAYER_LIKE_SKIN -> playerLikeSkin;
                case VISIBLE_NAMETAG -> visibleNametag;
                case MOB_TARGETING -> mobTargeting;
                case DAMAGE_AND_KNOCKBACK -> damageAndKnockback;
                case PATHFINDING_MOVEMENT -> pathfindingMovement;
                case EQUIPMENT_RENDERING -> equipmentRendering;
                case DEATH_AND_LOOT -> deathAndLoot;
                case CHUNK_PERSISTENCE -> chunkPersistence;
                case NO_PLAYER_SLOT_OR_TAB_LIST -> noPlayerSlotOrTabList;
            };
        }
    }

    public enum Verdict {
        /** Specification-rejected representation, regardless of evidence. */
        REJECTED,
        /** Promising but unproven: prototype on disposable Paper only. */
        PROTOTYPE_ONLY,
        /** Every critical criterion proven: LP-02 may build on it. */
        READY_FOR_LP02
    }

    /** Verdict plus the exact criteria still missing (empty when ready). */
    public record Assessment(Candidate candidate, Verdict verdict,
                             List<Criterion> missingCriteria, String reason) {
        public Assessment {
            if (candidate == null || verdict == null || missingCriteria == null
                    || reason == null || reason.isBlank()) {
                throw new IllegalArgumentException("assessment fields must be present");
            }
            missingCriteria = List.copyOf(missingCriteria);
            if (verdict == Verdict.READY_FOR_LP02 && !missingCriteria.isEmpty()) {
                throw new IllegalArgumentException("ready verdict cannot miss criteria");
            }
        }
    }

    private PopulationFeasibility() { }

    public static Assessment assess(Candidate candidate, Evidence evidence) {
        if (candidate == null || evidence == null) {
            return new Assessment(Candidate.PACKET_ONLY_ILLUSION, Verdict.REJECTED,
                    List.of(Criterion.values()),
                    "missing candidate or evidence fails closed");
        }
        List<Criterion> missing = new ArrayList<>();
        for (Criterion criterion : Criterion.values()) {
            if (!evidence.proven(criterion)) {
                missing.add(criterion);
            }
        }
        if (candidate == Candidate.PACKET_ONLY_ILLUSION) {
            return new Assessment(candidate, Verdict.REJECTED, missing,
                    "packet-only illusion is not a server-side combat entity; "
                            + "ordinary mobs must be able to target population NPCs");
        }
        if (!missing.isEmpty()) {
            return new Assessment(candidate, Verdict.PROTOTYPE_ONLY, missing,
                    "critical criteria unproven on disposable Paper: " + missing);
        }
        String reason = candidate == Candidate.VERSIONED_ADAPTER
                ? "all criteria proven; adapter still needs the documented "
                        + "compatibility decision and owner review before production"
                : "all critical criteria proven together on disposable Paper";
        return new Assessment(candidate, Verdict.READY_FOR_LP02, List.of(), reason);
    }
}
