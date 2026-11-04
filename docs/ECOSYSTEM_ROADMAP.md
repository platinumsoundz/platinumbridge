# Platinum Bridge — Ecosystem Role & Delivery Plan
# Ecosystem Direction & Personal-Test Delivery Plan
**Baseline:** 4 November 2026  
**Status:** Planning approved by project owner; implementation batches are prepared, not started by this document.  
**Release rule:** Work on isolated feature branches and PRs. No merges, production deployments, DNS/provider changes, live payment configuration, production data migrations or account linking without explicit owner approval.

## Ecosystem architecture

The ecosystem has three distinct product environments and a creator toolchain:

1. **The Sanctuary** — a spiritual, faith/community-oriented co-developed platform. Its interface, navigation, content, roles and product language must not present Guild, console, gaming-world, game marketplace or creator-platform features. The sole gaming exception is **Cosmic Arcade**, a small, optional Sanctuary side experience containing lightweight minigames, playful progression and optional leaderboards/rewards. It must feel like a contained activity within Sanctuary, not a console, social gaming network or Guild clone. Keep Sanctuary governance, ownership, data, moderation and revenue boundaries explicit.
2. **The Guild** — a separately owned/operated entertainment, gaming and creator community. Its default home is a console-style game launcher, not a Sanctuary-style feed or dashboard. It hosts games, videos, art, animations, comics, collectibles, social/community features and one connected Creative Library. No Sanctuary branding, navigation, route, dependency, account assumption or cross-product content should appear here. Every game should be launchable from Guild; all game destinations should have proper navigation/placeholder pages so the product can be inspected before every feature is complete.
3. **SmartHub** — the central product/account hub: product discovery, account controls, permissions, subscriptions/entitlements, approved commerce and cross-product identity. It may coordinate accounts and permissions but must not collapse independent product databases, roles, ownership or governance into one shared database.
4. **Platinum Studio** — the browser-first multi-format creator toolchain for games, comics, animation, video, music, art/design and eventually apps/websites. The user's own games should become first-party example/test projects and editable starter projects, with clear attribution, licensing and resettable copies. This lets the owner finish projects using Studio, including on mobile, and gives other creators useful examples.

**Games portfolio:** The 5 Sleeves 2D, The 5 Sleeves 3D, The 5 Sleeves Fighting Game and Cipher Scanner are games. Cipher Scanner is a scanner-led collecting/discovery game, not a utility product. These games should be presented in Guild's console and, where technically suitable, as Studio example projects. They must not be surfaced as Sanctuary products; Cosmic Arcade is the only Sanctuary gaming surface.

## Account, saves, tokens and money boundaries

- Long-term goal: a player can use a SmartHub identity across supported products, carry approved cross-game save data and use a compatible token balance/entitlement system in participating games.
- Implement this through explicit product registration, OAuth/OIDC-style identity proof, scoped consent, short-lived signed tokens, server-to-server APIs, audit logs, revocation and per-product authorization. A SmartHub login must not itself grant access to another product's private records.
- Cross-game saves need a versioned, game-owned schema and explicit save namespaces, ownership checks, conflict/version handling, export/deletion and recovery. Each game remains authoritative for its gameplay state; SmartHub coordinates access rather than becoming an unreviewed universal save database.
- Token balances and spending must be server-authoritative, ledger-backed, idempotent and auditable. Define whether tokens are transferable, refundable, purchasable, redeemable or platform-specific before enabling transactions. Never trust client-side balances or accept a game-supplied arbitrary debit.
- **Stripe is a later, separate planning and approval milestone.** The owner's personal/business income must remain separate from Sanctuary's co-developed funds, ownership, reporting, payout destinations and permissions. Do not reuse Sanctuary's Stripe account, products, secrets, webhook signing keys or bank/payout configuration for the owner's independent income. Design the legal/accounting model and obtain co-owner agreement before any setup. No Stripe configuration is authorised by this plan.
- Sanctuary's own donations or any Sanctuary-owned revenue remain under its agreed governance and must not be silently routed through the owner's independent commercial account.

## Shared delivery method

A *session* means one focused multi-development batch with a reviewable outcome, not a promise that every task will fit into one uninterrupted coding run. Parallel work is allowed only where dependencies are clear. Each batch should have acceptance criteria, tests, a preview where available, screenshots for visual work, and a short progress report. Keep unfinished navigation destinations visible as clearly labelled placeholders rather than pretending they are implemented.

## Portfolio-wide batch sequence

| Batch | Focus | Exit condition |
|---|---|---|
| B0 | Architecture and docs alignment | Product boundaries, owners, dependencies and acceptance criteria documented in all repos |
| B1 | Identity and navigation separation | Sanctuary clean; Guild independent console shell; SmartHub links are explicit and safe |
| B2 | Core experience completion | Each product's main screen and key navigation destinations exist, with placeholders clearly labelled |
| B3 | Creator/game content loop | Games launch from Guild; games available as Studio example projects; Creative Library content types connect |
| B4 | Shared account/save/token contracts | Versioned contracts, sandbox mocks and tests only; no live money or production account migration |
| B5 | QA and personal-test release candidates | Responsive/device tests, seeded demo data, security checks, preview URLs and owner test checklist complete |
| B6 | Optional commercial setup planning | Stripe separation, accounting/legal ownership and co-owner approvals documented; configuration remains off until approved |

## Personal-testing definition of done

A project is ready for personal testing when its main journey works end-to-end in a preview or local build; every primary navigation destination either works or is an honest placeholder; no critical console errors or broken routes remain; mobile layout and relevant touch/controller paths are checked; sample data is resettable; and known limitations are documented. This is not public-launch, security-certification, payment-launch or production approval.

## Global safeguards

- Keep projects independently deployable and independently governed.
- Do not expose secrets, personal data, payment credentials or production tokens in client code, commits, logs or demo fixtures.
- Prefer mock adapters and sandbox data until contracts and approvals are complete.
- Keep branch work separate; reconcile existing PR histories before merging.
- Do not activate ads, checkout, real wallet spending, real account federation or cross-game production saves as part of personal-test batches.

## Project-specific direction
- Keep this repository's purpose narrow: define and implement only the shared contracts or lightweight integration utilities that genuinely cannot live in the owning product.
- Do not duplicate SmartHub's account service, Guild's Creative Library, Studio's editor, Sanctuary's community features or game-specific gameplay logic.
- Prefer versioned schemas, SDK examples, integration test fixtures and documentation over a new monolithic backend.
- Any cross-product identity, save or token contract must have a named owning service, security review, versioning and explicit participating-product opt-in.
- No Sanctuary/Guild co-mingling and no financial routing decisions are made here.

## Sessions to personal testing (2 focused sessions)
1. **Purpose and contract decision:** confirm whether Platinum Bridge is needed as a separate project; map every proposed responsibility to its owning repo and remove duplication.
2. **Minimal integration kit:** if justified, deliver versioned contract schemas, mock adapters, examples and cross-repo compatibility tests; otherwise keep the repo archived/documentation-only by owner decision.

**Target:** 2 sessions, conditional on proving a distinct need. Do not build another platform just to connect existing platforms.
