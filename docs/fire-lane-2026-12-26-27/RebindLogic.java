// PlatinumBridge Sleeve logic (Paper, server-validated, flag-off default).
// Player-facing brand The 5 Sleeves Multiverse; Sleeve offhand item.
import java.util.List;
import java.util.Set;

public final class RebindLogic {
    public static final int MAX_ACTIVE = 2;
    public static final int CHANNEL_SECONDS = 3;
    private static final Set<String> STARTER = Set.of(
        "wind_dash","wind_updraft","water_surge","mist_veil",
        "earth_anchor","stone_step","fire_burst","ember_trail");

    public static boolean tryEquip(List<String> equipped, String moduleId) {
        return equipped.size() < MAX_ACTIVE
            && STARTER.contains(moduleId)
            && !equipped.contains(moduleId);
    }

    public static int score(double elapsedSeconds, int rings, boolean rebound) {
        int s = rings * 100 + (rebound ? 500 : 0);
        return s + Math.max(0, 90 - (int) Math.floor(elapsedSeconds)) * 5;
    }
}
