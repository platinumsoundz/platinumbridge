# FND-04AL — Public API exposure guard for Test Mode — 2026-11-16

`Platinum` exposes a service-provider API to other Bukkit plugins. That public API can reach module/service surfaces outside the chat-command policy, so retaining its registration during a future TEST runtime would leave an external caller path into services whose data boundaries are not all isolated.

The public `PlatinumApi` service is now registered only in LIVE scope. TEST scope logs that external API exposure remains disabled until provider callers can be isolated. The existing API and LIVE registration behaviour are unchanged.

This is another future-facing guard. The `ModuleRegistry` TEST barrier remains unconditional; no Test Mode runtime was enabled.