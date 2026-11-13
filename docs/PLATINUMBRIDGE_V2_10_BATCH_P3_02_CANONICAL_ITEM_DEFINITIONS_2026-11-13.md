# V2-10 P3-02 — Canonical built-in item definitions

**Date:** 2026-11-13  
**Branch:** `feature/standalone-core`  
**Status:** Source implemented; verification pending.

## Delivered

- Promoted the existing Platinum Sword and Grappling Hook content definitions to the current content schema.
- Added canonical display names and stable classification tags to both built-in item definitions.
- Preserved existing namespaced ContentIds and legacy item IDs (`weapon.platinum_sword`, `utility.grappling_hook`).
- Extended the built-in catalogue source test to assert the canonical names and classification tags.
- No numeric damage, durability, rarity, affix, enchantment or crafting balance was invented.

## Remaining

- Full rarity/affix and equipment-stat definitions need a balance and item-progression design.
- Crafting recipes, repair, salvage, sockets, sets, transmog and loadouts remain separate V2-10 work.
- Item conservation and duplicate/transfer/restart acceptance remain unverified.
- No build, tests, CI, Paper runtime, client, server, deployment, merge or release operation was performed.
