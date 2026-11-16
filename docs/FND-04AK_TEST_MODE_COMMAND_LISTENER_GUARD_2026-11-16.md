# FND-04AK — Test Mode command listener and Atlas route guard — 2026-11-16

Review of the Test Mode command stage found two bypasses around the new chat-command allow-list: `AtlasCommand` is a separate command executor, and `PlatinumCommand` is also registered as an inventory/listener handler.

The command bootstrap now binds Atlas and registers the `PlatinumCommand` Bukkit listener only in LIVE scope. Under TEST scope, the guarded chat executor is still bound so setup/catalogue/read-only diagnostics can operate, but the separate Atlas executor and inventory-click listener are not registered.

This closes those two command/UI entry points for a future TEST bootstrap. It does not change the unconditional `ModuleRegistry` TEST barrier or enable Test Mode.