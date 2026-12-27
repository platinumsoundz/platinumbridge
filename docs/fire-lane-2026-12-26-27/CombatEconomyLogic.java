// Minecraft PlatinumBridge mirror: combat + exactly-once economy.
// Server-validated, flag-off until docs/build proof. Credits never money.
import java.util.Set;
public final class CombatEconomyLogic {
  public static double knockdownStamina(double stamina, double damage) {
    if (!Double.isFinite(stamina) || !Double.isFinite(damage)) return 50.0;
    double r = Math.max(0.0, stamina - damage);
    return r == 0.0 ? 50.0 : r;
  }
  public static int applyReward(Set<String> applied, String id,
      int amount, boolean cheatsOn) {
    if (!applied.add(id)) return 0;
    return cheatsOn ? 0 : Math.max(0, amount);
  }
}
