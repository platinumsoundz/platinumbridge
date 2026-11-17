# PlatinumBridge V1 — Open Jobs, Professions and Guild Employment Roadmap
Date: 2026-11-14
Status: Agreed direction — roadmap/documentation only; no implementation is included in this checkpoint.
Target branch: `feature/standalone-core`

## Purpose

Turn jobs and professions into an open employment system supported by funded public and Guild contracts. Players should be able to develop professions and find paid work without being forced to join a Guild. Guilds become organisations that can fund, publish and manage work, rather than owners of professions.

The economy must pay rewards from an identified, funded source. Completing an activity must not create unlimited money automatically.

## Agreed design principles

1. **Professions are open to everyone.** Any player may choose, level and change professions without Guild membership.
2. **Jobs are open to everyone.** Any eligible player may browse and accept public work. Guild membership is not a general employment requirement.
3. **Profession progression is separate from employment.** Legitimate profession activities award profession XP. Contract completion awards the agreed payment and may also award relevant profession XP, without double-counting the same action.
4. **Every paid job has a funding source.** The payer is identified before acceptance and enough money is reserved before the contract becomes active.
5. **No unfunded promises.** A job cannot be accepted or advertised as guaranteed paid work unless its reward is fully funded or the job is explicitly marked unpaid/voluntary.
6. **No routine money creation for ordinary profession actions.** Remove or disable automatic per-action profession cash payouts as the funded-contract model is introduced. Resource sales remain a separate economy activity and must be balanced against contract rewards.
7. **Auditability and anti-abuse are required.** Track creation, funding, acceptance, progress, completion, cancellation, payout, refunds and disputes.

## Employment types

### 1. Public contracts

- Visible on the server-wide job board and open to all eligible players.
- Funded by a controlled **Server Job Treasury**.
- The treasury must have a real balance and a controlled funding/withdrawal policy; it must not mint money on demand.
- Contract rules may define profession requirements, skill level, item/quantity targets, location, deadline, participant limits and reward.
- A public contract is only available for acceptance after its reward is reserved.

### 2. Guild contracts

- Created and funded by a Guild from its own Guild Bank.
- Public Guild contracts can be accepted by anyone, including players who are not members of that Guild.
- A Guild may optionally publish a clearly labelled member-only contract when there is a justified reason; this is an explicit contract restriction, not a general rule that jobs belong only to Guild members.
- Guild ranks and permissions control who can create contracts, approve work, manage the bank and view private Guild records.
- A Guild may hire independent players and pay them without requiring membership.

### 3. Private contracts

- Created by a player or other authorised contract owner and funded from that creator's eligible balance.
- Offered to named/invited players or a defined eligible group.
- The reward is reserved before acceptance and paid only after verified completion.
- Private contracts must not bypass economy limits, transaction records or anti-collusion checks.

## Funding and payment rules

- The Server Job Treasury and each Guild Bank are separate ledgers and balances.
- A contract records its payer, total reward, reserved amount, remaining amount, accepted worker(s), requirements, deadline and status.
- Reserve the full promised reward before acceptance. If reservation fails, the contract cannot be accepted.
- On successful verified completion, transfer the reserved reward to the worker and record both sides of the transaction.
- On valid cancellation, expiry or failed delivery, release or refund reserved funds according to the published contract rules.
- Never silently pay twice, exceed the reserved amount or create a negative bank balance.
- Multi-stage or multi-worker contracts must allocate reward shares up front and ensure the total shares never exceed the funded amount.
- Salaries or recurring Guild payments may be considered later, but only with explicit schedules, bank affordability checks, clear cancellation and full transaction history. They are not part of the first implementation slice.

## Guild system responsibilities

The Guild system should provide:
- Guild creation, membership and invitations.
- Defined ranks and permission checks.
- A protected Guild Bank with deposits, withdrawals and transaction history.
- Guild contract creation, funding, publication, review and cancellation.
- A way to hire and pay non-members.
- Read-only balance and contract status for ordinary members, with management actions restricted by rank.
- Protection against unauthorised withdrawals, duplicate claims and concurrent spending of the same funds.

Guild membership may provide community identity, shared resources and access to Guild management features, but it must not be required to choose a profession or take ordinary public work.

## Profession catalogue

Keep the existing 13 professions as the starting catalogue:
- Blacksmith
- Engineer
- Chef
- Alchemist
- Hunter
- Farmer
- Miner
- Fisher
- Explorer
- Forager
- Enchanting
- Woodcutter
- Merchant

Proposed additions, prioritised for review and phased delivery:
1. **Builder / Mason** — construction, qualifying block placement, structures and building contracts.
2. **Rancher / Animal Handler** — breeding, taming, care, shearing and animal products.
3. **Archaeologist / Relic Hunter** — archaeology, suspicious blocks, artefacts and ancient-site discoveries.
4. **Cartographer** — map-making, territory mapping and landmark recording.
5. **Tailor / Leatherworker** — leather goods, clothing, dyeing, banners and cosmetic crafting.
6. **Adventurer / Delver** — dungeons, elite encounters, bosses and expedition contracts.

Aim for roughly 18–20 useful, distinct professions before considering a much larger catalogue. Avoid shallow professions that duplicate existing activities.

## Profession progression and balancing

- Profession XP is earned from validated, relevant activity and persists when a player changes their selected profession.
- The existing active-profession bonus may remain, subject to a balance review; it must not be used to gate access to contracts.
- Ordinary materials and activity XP should not automatically generate cash.
- Selling gathered or crafted goods through the shop remains a separate income route. Balance shop sale values against contract rewards to avoid paying twice for the same output.
- Miner should receive modest XP for ordinary stone/deepslate work and greater XP for rarer ores, but should not receive automatic cash for each block mined.
- Scale other profession XP by effort, rarity, difficulty or value where appropriate. Add anti-farm checks for repeatable crafting, mob farms, crop loops, chunk-boundary movement and self-trading.
- Contract rewards should reflect objective difficulty, material costs, time, scarcity and the funding source's budget.
- Do not assume all current configured profession cash rewards can remain. Audit and migrate them deliberately; avoid silently changing live balances or player progress.

## Job board and contract lifecycle

A future job board should support:
1. Browse and filter available public, Guild and private contracts.
2. View payer, reward, funding status, requirements, profession/level guidance, deadline and restrictions before accepting.
3. Accept only if eligible and the full reward is reserved.
4. Track progress with server-verified evidence rather than trusting client claims.
5. Submit completion where manual review is needed.
6. Approve, reject with a reason, dispute or cancel according to permissions and clear rules.
7. Pay exactly once after successful verification.
8. Show personal work history and an appropriate public/private audit trail.

Potential objective types include delivering verified items, gathering materials, crafting specified goods, building approved structures, exploring locations, completing hunts/expeditions and completing supported service tasks. Each objective type needs its own validation and anti-exploit rules before it is enabled.

## Suggested implementation phases

1. **Economy and contract design:** define Server Job Treasury funding sources/limits, Guild Bank ledger rules, contract states, reservations, refunds, permissions and anti-abuse policy. No automatic money generation.
2. **Guild foundation:** membership/ranks and a protected Guild Bank with durable transaction records and safe balance operations.
3. **Contract foundation:** a small contract service with funded public, Guild and private contracts; reservation, acceptance, verification, payout, cancellation and recovery.
4. **Job board:** player-facing browsing, filtering, acceptance and progress views, with clear permission and availability feedback.
5. **Profession integration:** connect existing professions to validated contract objectives and remove routine automatic action cash rewards in a controlled migration.
6. **Profession balancing:** tune XP, cooldowns, daily limits and shop sale values using test evidence.
7. **New professions:** add Builder, Rancher, Archaeologist, Cartographer, Tailor and Adventurer in small independently testable slices.
8. **Later expansion:** consider Guild salaries, recurring contracts, specialisations, reputation and advanced multi-stage projects only after the core economy is reliable.

## Required safety and acceptance checks

- A player without a Guild can select, level and change professions.
- Any eligible player can accept an unrestricted public contract.
- A non-member can accept a public Guild contract and receive payment from that Guild's bank.
- A member-only contract is clearly labelled and enforced only when explicitly configured.
- A contract cannot be accepted without full reward reservation.
- Concurrent contract creation/acceptance cannot reserve the same funds twice.
- A failed or cancelled contract releases/refunds funds exactly once under its rules.
- Completion cannot be replayed to pay twice.
- Worker identity, objective evidence, payer and payout are recorded.
- Players cannot withdraw from a Guild Bank or treasury without the relevant permission.
- Restart/recovery cannot lose, duplicate or silently recreate reserved funds or payouts.
- Profession XP remains separate from cash payment and cannot be farmed through trivial repeated actions.
- Shop sales and contract payouts are tested together for economic balance.
- No contract type is exposed in menus until its validation path and permissions are implemented and tested.

## Scope and verification boundary

This is an agreed design roadmap, not a claim that the Guild employment system exists. It does not add Guild features, create a Server Job Treasury, change profession payouts/configuration, alter player balances or progress, add professions, change menus, build a JAR, install a plugin or modify any server. Implementation must be split into small, independently testable V1 changes on `feature/standalone-core`. Do not merge to `master`, deploy or change MineKeep/live-server state without separate explicit approval.
