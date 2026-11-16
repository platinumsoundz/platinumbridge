# FND-04AG — Plugin inventory refresh task ownership — 2026-11-16

The one remaining direct delayed task in `Platinum` bootstrap was the one-tick plugin inventory refresh scheduled after startup. It is now stored as an explicit `BukkitTask` handle and cancelled/cleared at the start of `onDisable()`.

The callback already performed a read-only plugin inventory scan and checked `isEnabled()` before running; this change makes its lifecycle ownership explicit and avoids relying solely on Bukkit's automatic plugin-task cancellation.

No inventory scan behaviour or third-party plugin state was changed. Tests/build were not run; no runtime verification is claimed.