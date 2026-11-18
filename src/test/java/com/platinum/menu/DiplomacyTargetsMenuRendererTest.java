package com.platinum.menu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiplomacyTargetsMenuRendererTest {

    @Test
    void snapshotRepresentsCurrentRelationForEachEligibleTarget() {
        var snapshot = new DiplomacyTargetsMenuRenderer.Snapshot(0, 2,
                List.of(new DiplomacyTargetsMenuRenderer.TargetEntry("Builders", "GUILD", "NEUTRAL"),
                        new DiplomacyTargetsMenuRenderer.TargetEntry("Harbour", "TOWN", "WAR")));

        assertEquals(2, snapshot.totalTargets());
        assertEquals("NEUTRAL", snapshot.targets().get(0).relation());
        assertEquals("WAR", snapshot.targets().get(1).relation());
    }

    @Test
    void snapshotDefensivelyCopiesTargetsAndValidatesPageCapacity() {
        var targets = new java.util.ArrayList<DiplomacyTargetsMenuRenderer.TargetEntry>();
        targets.add(new DiplomacyTargetsMenuRenderer.TargetEntry("Builders", "GUILD", "NEUTRAL"));
        var snapshot = new DiplomacyTargetsMenuRenderer.Snapshot(0, 1, targets);
        targets.clear();

        assertEquals(1, snapshot.targets().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.targets().clear());
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyTargetsMenuRenderer.Snapshot(0, 0, List.of(
                        new DiplomacyTargetsMenuRenderer.TargetEntry("Builders", "GUILD", "NEUTRAL"))));
    }

    @Test
    void targetDisplayRequiresNameTypeAndRelation() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyTargetsMenuRenderer.TargetEntry("", "GUILD", "NEUTRAL"));
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyTargetsMenuRenderer.TargetEntry("Builders", " ", "NEUTRAL"));
        assertThrows(IllegalArgumentException.class,
                () -> new DiplomacyTargetsMenuRenderer.TargetEntry("Builders", "GUILD", ""));
    }
}
