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
- PlatinumBridge is a Minecraft Paper plugin whose core purpose is to connect, coordinate and enhance other server plugins.
- Preserve verified specialist-plugin integrations and custom PlatinumBridge mechanics; modernise the architecture rather than replacing the product with a generic API-contract repository.
- Keep third-party adapters optional and independently managed. Missing optional plugins must not stop the core plugin from loading.
- Build toward a single installable JAR with internal modules and a future optional standalone mode. Do not remove existing adapters merely because equivalent native modules may be added later.
- Guild owns the player-facing connected-game profile experience; Minecraft/Paper remains authoritative for gameplay. SmartHub coordinates development, builds, release and approved operations, not game runtime.
- Keep cross-product identity, save and token contracts versioned and separately owned. Do not merge product databases, bypass Sanctuary's co-ownership or make Guild mandatory for Minecraft gameplay.


## Legal, terms, payments and support workstream (queued — not yet implemented)

### Proposed agreement structure
- Create one **SmartHub Master Terms of Service** as the account-level contract, presented during SmartHub registration and before account activation. The user must actively tick an unchecked acceptance box; record the exact terms version, timestamp and account identifier in an auditable acceptance record. Reject signup if required acceptance is absent.
- The Master Terms should explain that one SmartHub account may provide access to separately governed products: SmartHub, The Sanctuary, The Guild, Platinum Studio and supported games (including The 5 Sleeves 2D, 3D, Fighting Game and Cipher Scanner). Signing up does **not** automatically grant every role, paid tier, feature, creator permission, product entitlement or beta access. Each product remains distinct, with its own purpose, community rules, moderation, availability and any product-specific schedule.
- Preserve the Sanctuary's existing agreement as source material and migrate/rewrite it into the SmartHub-wide agreement after a legal/content audit; do not silently discard the old version or existing acceptance records. The Sanctuary may retain a clearly linked product-specific community schedule. Each other product should have concise supplemental rules only where needed, not conflicting duplicate master contracts.
- Keep the **Privacy Notice** separate from contractual Terms, and provide separate cookie information where applicable. A terms checkbox must not be treated as blanket consent to optional analytics, marketing, profiling or cross-product account linking.

### Required legal topics to draft and review
1. Correct legal operator identity, trading name, contact email and geographic/business address; service description; contract formation; eligibility/minimum age and parental-consent rules; account security and accurate information.
2. SmartHub account scope, optional product access, roles/permissions, beta/early-access status, product-specific rules, availability, maintenance, feature changes and discontinuation.
3. User content and creator tools: ownership remains with the creator; a limited, purpose-specific licence to host, process, display and distribute content as needed to operate chosen features; separate opt-in publishing/licensing; attribution, third-party assets, infringement reports, moderation, takedowns and appeals.
4. Community conduct, prohibited content/behaviour, reports, moderation powers, suspensions, termination, appeals, evidence retention and lawful disclosures.
5. Monetisation disclosures: clear GBP prices and taxes where applicable; one-off purchases, recurring subscriptions and renewal/cancellation terms; voluntary contributions/support payments; virtual tokens/credits and their limits; digital goods, creator marketplace fees/payouts (only when launched); promotional offers; third-party payment processors; receipts and transaction records. Never describe a payment as a charitable donation unless the legal structure and recipient genuinely support that description.
6. Refunds/cancellations: a fair, clear policy stating that purchases are generally non-refundable **only to the extent permitted by applicable law**, while preserving statutory rights, cooling-off/cancellation rights where applicable, remedies for faulty/misdescribed digital content or services, duplicate/unauthorised payments and other mandatory rights. Explain any lawful digital-content early-supply consent/acknowledgement flow at checkout. Do not use an absolute "no refunds" clause or make refunds conditional only on the operator accepting a payment dispute.
7. Payment disputes, chargebacks, suspected fraud, account compromise, duplicate webhook protection, entitlement reversal where lawful, evidence handling and cooperation with payment providers. A chargeback is not the same as an ordinary refund request; no retaliation or blanket account closure without a proportionate review.
8. Liability and disclaimers drafted fairly and transparently, with no exclusion of liability that cannot legally be excluded (including applicable consumer rights, death/personal injury caused by negligence, fraud and other mandatory protections). No blanket waiver of all responsibility.
9. Support expectations: explain that this is a small development team, responses may take time, support is not a 24/7 or guaranteed-response service unless expressly offered, and provide a reasonable target/triage approach without misleading users or removing legal remedies.
10. Governing law, complaints process, notices, term updates/versioning, severability, assignment, third-party services, data export/deletion and account closure.

### Technical implementation and release gates
- SmartHub signup: clear link to current Terms and Privacy Notice; required unchecked Terms acceptance; separate optional consent toggles; accessible summary; block account creation without acceptance; store immutable version/hash and timestamp; make accepted version viewable/downloadable.
- Product launches: pass SmartHub identity and product entitlement securely; show relevant product rules before first use where supplementary terms apply; never silently widen consent or access.
- Purchases: show item, total price, currency, billing frequency, renewal/cancellation route and digital-content supply terms before confirmation; server-verified payment events only; idempotent fulfilment and auditable ledger; accessible refund/support route.
- Maintain previous terms versions and acceptance history; re-consent when legally/materially required; do not rewrite historical acceptance records. Test guest, basic, VIP, moderator, admin, developer and owner boundaries without granting extra access.
- Do not enable live checkout, subscriptions, creator payouts, token sales, or new account federation as part of the legal-document task. Payment/provider settings and production data remain untouched without explicit owner approval.

### Open decisions — must be resolved before publication
- Legal operator: individual or registered business/entity, exact legal name, service address and contact details.
- Minimum age per product, parental/guardian consent and any child-safety requirements.
- Governing law and consumer markets served (UK-first assumption only; confirm before publication).
- Privacy controller identity, data categories, lawful bases, retention, processors, international transfers, cookies and user rights.
- Exact monetisation model and what each payment buys; whether any creator marketplace or payouts will exist.
- Cancellation route, subscription renewal/cancellation mechanics, digital-content instant-supply consent and refund workflow.
- Support contact and realistic response target; complaint and moderation appeal route.
- Whether any third-party collaborator has rights/obligations as an operator, co-owner or data controller.

### Delivery sequence
1. Audit the current Sanctuary Terms, signup acceptance implementation, stored acceptance records and all existing product/legal pages.
2. Draft SmartHub Master Terms plus separate Privacy Notice, Cookie Notice (if needed), Refund/Cancellation Policy and product/community schedules.
3. Obtain review from a UK-qualified solicitor familiar with consumer digital services, privacy and platform/creator marketplaces; resolve all open decisions.
4. Implement versioned acceptance and product-specific supplemental rules in SmartHub and each product's entry points.
5. Test signup blocking, consent separation, records, access boundaries, purchases/refunds in test mode, support links and account deletion.
6. Publish only after owner approval and legal review. No merge or deployment is authorised by this roadmap entry.

**Important:** This roadmap is a development brief, not legal advice or a final contract. Do not present draft wording as solicitor-approved or claim that it guarantees protection from claims.


## Shared SmartHub Support, Feedback and Complaints Case System (queued)

### Product direction
Build one shared, secure case-management foundation coordinated by SmartHub, with an easy-to-find Support / Feedback entry point in every product. Each product keeps its own context, rules and support categories, but cases flow into one authorised staff inbox with clear product labels and permission boundaries. Do not expose one product's private case data to another product's moderators or collaborators unless their role and the case purpose explicitly require it.

### User intake: guided, structured and accessible
- Start with a clear choice: **Feedback / idea**, **Complaint**, **Refund or payment**, **Technical problem**, **Account or access**, **Safety / abuse report**, **Privacy or data request**, **Copyright / creator-content report**, or **Other**. Offer a short explanation of each category.
- Use conditional questions based on the selected category rather than one huge form. Collect only what is needed: affected product/feature, what happened, when it happened, expected outcome, relevant transaction/reference ID where applicable, device/browser or error details for technical issues, and optional supporting evidence.
- For complaints, ask what the user would like us to consider (for example explanation, correction, apology, investigation, refund review, account review or another resolution), while making clear this is a request and not a guaranteed outcome.
- For payment/refund requests, collect transaction reference, date, product, item/subscription, amount/currency where known, reason, whether the content/service was accessed or used, and the user's requested resolution. Never request full card numbers, security codes, passwords or unnecessary sensitive information.
- For safety, privacy, legal and copyright reports, provide category-specific prompts, safe evidence upload guidance and clear urgent-risk instructions. Do not require a public post or expose reports to the reported user.
- Show a review screen before submission, a privacy explanation, accessibility-friendly labels, confirmation receipt and unique case reference. Let users add information later and view status securely.
- Offer anonymous feedback only where practical; explain that anonymous reports may limit follow-up or investigation. Keep feedback distinct from formal complaints and statutory rights requests.

### Staff inbox and case workflow
- Provide one authorised staff inbox with filters for product, category, severity, status, date, payment/provider reference and assigned owner. Show a concise case summary, original answers, evidence links, history and audit trail.
- Use a controlled lifecycle such as: received → triage → assigned → awaiting user → investigating → decision proposed → resolved / closed, with reopened and escalated states. Record timestamps and reasons for status changes.
- Provide configurable priority and escalation rules. Urgent safety threats, account compromise, privacy/data rights, legal notices, suspected fraud and payment-provider disputes must be routed to appropriately authorised staff promptly. Do not promise an instant or fixed response time unless the team can meet it.
- Assign cases to roles, not just named individuals. Enforce least privilege, product boundaries, private notes vs user-visible replies, secure evidence access and complete audit logs. Owner-only actions must remain owner-only.
- Provide saved response templates that staff can edit; templates must not substitute for reading the case or giving an accurate individual response.
- Keep a reasonable small-team support notice visible: responses may take time, cases are prioritised by risk and complexity, and support is not a 24/7 service. Publish a realistic target only after capacity is assessed.

### Resolution workspace: options, not automatic decisions
For each case, present only relevant actions with required permissions, a confirmation step and a recorded reason:
- **Reply / request more information:** send a message, ask a focused follow-up, attach approved help guidance, or explain the next step.
- **Acknowledge / thank:** mark feedback as received, thank the user, tag an idea for product review, or record that no response beyond acknowledgement is required.
- **Investigate / correct:** assign technical investigation, link a bug or development issue, apply a fix through the normal branch/PR process, or explain why a requested change will not be made.
- **Refund review:** show the verified transaction and applicable policy context; allow an authorised person to approve, decline with a reason, or request more evidence. If approved, initiate the supported payment-provider refund only after explicit confirmation and verify the provider result before marking complete. Record amount, currency, transaction, reason, actor and provider reference. Never promise a refund before confirmation.
- **Subscription / entitlement action:** provide safe routes to explain cancellation, stop future renewal, correct an entitlement, or investigate duplicate billing. Do not cancel, revoke paid access or alter balances automatically merely because a complaint was submitted.
- **Payment dispute / chargeback:** mark separately from ordinary refund requests, preserve relevant evidence and deadlines, restrict access to authorised finance/owner roles, and follow provider rules. Do not tell users that a chargeback is only valid if the platform accepts it.
- **Moderation / safety action:** route to authorised moderators; support warning, content restriction/removal, account restriction, escalation and appeal workflows with evidence and reasons. Avoid automatic sanctions from unverified allegations.
- **Legal / privacy / copyright response:** escalate to owner or designated authorised reviewer; support acknowledgement, evidence preservation, lawful takedown/retention review and a carefully approved response. Do not let general moderators issue legal conclusions or disclose private information.
- **Close / reopen / escalate:** require a resolution summary and category/outcome tags; allow users to reopen or add information within a clearly stated process, without removing statutory complaint or legal routes.

### Categories, reporting and quality controls
- Maintain standard category, subcategory, severity, product, outcome and root-cause taxonomies so reports can be compared across products without merging their governance.
- Dashboards should show case volumes, age, backlog, response/resolution times, repeat issues, refund requests and outcomes, bug clusters, safety/legal escalations and user satisfaction. Use aggregate reporting and restrict access to identifiable details.
- Feedback ideas may be tagged for product planning and linked to roadmap items, but submitting an idea does not transfer ownership of the user's intellectual property or guarantee implementation.
- Add duplicate detection suggestions without silently merging separate people or complaints. Allow linked cases for recurring incidents.
- Provide exportable audit history for authorised review and periodic checks for overdue, miscategorised or incorrectly closed cases.

### Data protection and security
- Collect the minimum necessary personal data; clearly explain purpose, visibility, retention and contact routes. Avoid collecting payment card data or passwords.
- Encrypt evidence and sensitive case fields in transit and at rest; use private storage, expiring access links, malware/type/size checks and access logs. Do not place private complaint content in public GitHub issues or public feeds.
- Apply role-based access, product scoping, owner/legal/finance restrictions, secure staff authentication and audit every read/write of sensitive cases.
- Define retention and deletion schedules with legal review, while preserving records where a lawful obligation, dispute hold or legitimate investigation requires it. Support applicable access, correction and erasure requests.
- Do not use complaint content to train public models or expose it to other users. Do not send marketing messages as a result of a complaint.

### Implementation sequence and release gates
1. Audit existing Sanctuary feedback inbox, support routes, current admin/moderation roles, database schema, storage policies and any existing case history. Preserve existing submissions and migrate carefully.
2. Design shared case schema, product scoping, categories, statuses, audit events, evidence storage and role matrix. Use server-side authorisation and row-level security; never trust client-supplied roles or case ownership.
3. Build guided user intake and case receipt/status view; make the form conditional and concise for each selected category.
4. Build staff inbox, assignment, private notes, user replies, templates, filters and escalation controls.
5. Build permission-gated resolution actions, initially with **manual-only refund decisions** and no automatic provider calls. Add provider integration only in a separately approved phase with test-mode verification and explicit confirmation.
6. Add dashboards, reporting, retention controls, accessibility checks, abuse/rate limits and audit review.
7. Test all roles, cross-product isolation, guest/basic/VIP/moderator/admin/developer/owner permissions, attachments, deletion/retention, refund edge cases, chargeback handling, safety/legal escalations and mobile layouts.
8. Release only after owner approval, security review and legal/privacy review. No production data migration, payment-provider action, merge or deployment is authorised by this roadmap entry.

### Product-specific entry points
- **SmartHub:** central Support Centre, account/billing/product access cases, cross-product routing and owner-level overview.
- **The Sanctuary:** faith/community feedback, conduct and safeguarding-sensitive reports, existing feedback inbox migration; retain Sanctuary-specific governance and access.
- **The Guild:** community, game launch, creator library, copyright/licensing and marketplace-related categories when those features exist.
- **Platinum Studio:** editor bugs, project recovery/export, asset licensing, creator publishing and accessibility feedback.
- **2D / 3D / Fighting Game:** in-game bug reports, controls/performance/save issues, gameplay feedback and purchase cases only if paid features are introduced.
- **Cipher Scanner:** scan errors, incorrect product matching, reward/cooldown issues, privacy/camera concerns and purchase cases only if paid features are introduced.
- **PlatinumBridge:** Minecraft plugin/runtime incidents may be routed through the relevant product's support process using redacted diagnostics; do not expose player data, secrets or raw server logs by default.

**Important:** Submission of feedback or a complaint does not itself decide entitlement to a refund, legal remedy, moderation outcome or account action. The workflow must preserve applicable consumer, privacy and other statutory rights. This is a development specification, not a legal determination.


### Support Centre distribution model: SmartHub service with native product apps

The Support and Case Management System is a **SmartHub-owned shared service**, distributed into each product as a first-party/third-party-style SmartHub app integration. It must not force users to leave the product they are using.

- **SmartHub is the central service:** it owns the shared case model, case references, secure staff inbox, routing, status history, response/action permissions, audit trail and cross-product support administration.
- **Each product has its own in-product Support app/entry point:** users can access the complete relevant support experience inside that product's own navigation and visual identity. This includes guided feedback/complaint submission, relevant conditional questions, evidence attachments, receipt/reference, case history/status, staff replies, user follow-up and reopening/appeal routes where supported. Users should not need to open a separate SmartHub website or switch products to use these everyday functions.
- **Sanctuary is explicitly a full native-feeling SmartHub app integration:** Sanctuary must expose the Support Centre from its own navigation and make the full Sanctuary support journey accessible within Sanctuary. It is not merely a link to SmartHub, an external redirect, or a staff-only connector. Sanctuary retains its own look, wording, accessibility and faith/community-specific categories while SmartHub provides the shared secure service behind it.
- **Every case must carry trustworthy origin metadata:** immutable originating product ID/key and display name, source surface/app, relevant product area, category, created timestamp and a unique SmartHub case reference. For example, a case submitted inside Sanctuary is labelled **Product: The Sanctuary** and **Source: Sanctuary Support app** in the SmartHub staff inbox and exports. The same pattern applies to Guild, Studio and each game. Do not infer origin from user-entered text or allow an ordinary user to overwrite it.
- **Identity and permissions:** use a narrowly scoped, short-lived integration session/token or equivalent approved secure hand-off; do not share raw session credentials or trust client-supplied user/product IDs. Verify account identity and product access server-side. Preserve least-privilege, product-scoped staff visibility and explicit consent for any cross-product account linking. A user should only see their own authorised cases.
- **Data and governance boundaries:** central case records may be hosted by SmartHub, but product-specific records and access rules remain scoped to their originating product. Sanctuary's existing feedback, complaint and acceptance records must be preserved and mapped deliberately; do not silently move, merge, expose or delete historical data. Define controller/processor responsibilities, retention, export/deletion handling and incident ownership before production rollout.
- **Resilience and portability:** each product should present a clear unavailable/retry path if the central service is temporarily unreachable, without falsely claiming a case was submitted. Preserve a secure receipt only after SmartHub confirms creation. Keep a standalone SmartHub Support Centre for central account/product issues and staff administration.
- **Implementation sequence:** define and document the integration contract; audit the Sanctuary inbox and data/RLS first; build the SmartHub service and staff workflows; integrate Sanctuary as the first complete in-product app; then add other products through the same contract. Test origin attribution, session expiry, authorisation, case isolation, attachments, accessibility, failure/retry and audit events.
- **No production migration, external account federation, provider/payment action, merge or deployment is authorised by this specification.** Implement on isolated branches and obtain approval before production changes.



### Architecture correction: two independent Support Centres (supersedes the earlier shared-service integration wording)

The intended design is **not one shared case-management backend embedded into every product**. Build the support capability twice, with a consistent feature set but separate ownership, records, permissions and operation.

**A. SmartHub Support Centre — central portfolio support**
- SmartHub is the central support headquarters for the user's wider app and creator ecosystem. It handles support, feedback and complaints for The Guild, Platinum Studio, The 5 Sleeves games, Cipher Scanner and other products explicitly onboarded to SmartHub support.
- Every SmartHub case has immutable origin metadata: product ID/key, product display name, source app/surface, product area, category, creation time and unique case reference. Staff can filter and report by originating product.
- SmartHub provides the central staff inbox, case triage, assignment, responses, evidence handling, status history, refund-review workflow, escalation and audit trail for those products.
- Products can provide an entry point or submit a case to SmartHub only where deliberately integrated and authorised. Do not assume all products are already integrated or that SmartHub can access their private data by default.

**B. Sanctuary Support Centre — independent implementation inside Sanctuary**
- Sanctuary keeps its existing Feedback page as the user-facing entry point and develops the same class of support mechanics there: structured feedback/complaint intake, conditional questions, secure attachments, confirmation/reference, case history/status, staff inbox, replies, triage, escalation, permissioned resolution actions and audit history.
- Sanctuary's implementation is a separate Sanctuary-native system, with its own case records, database/storage policies, staff permissions, governance and support administration. It must remain usable if SmartHub is unavailable.
- Do not embed, iframe, redirect to, authenticate through, or make Sanctuary dependent on the SmartHub Support Centre. Do not automatically copy Sanctuary cases into SmartHub or expose Sanctuary case content to SmartHub staff.
- Preserve Sanctuary's existing feedback records and page behaviour while extending it; any migration must be deliberate, reviewed, reversible and approved. Keep Sanctuary's independent governance, data and revenue boundaries.

**Shared product principles, not shared infrastructure:** both implementations should follow the same documented UX patterns, case lifecycle, category concepts, privacy/security standards, audit expectations and legal safeguards where appropriate. Reuse written specifications and independently portable components where safe, but do not share production case tables, credentials, staff roles, storage buckets or runtime dependencies merely to avoid duplicated work.

**Boundary and exceptions:** Sanctuary is a separately governed platform and is not automatically part of SmartHub's central support operation. If the owner later wants a cross-platform referral or reporting arrangement, design it as an explicit, consented, minimal-data hand-off with separate permissions and approval; it is not part of the current scope.

**Implementation order:** build SmartHub's portfolio Support Centre first for Guild, Studio, games and other onboarded products; then implement the parallel Sanctuary-native Support Centre using the same functional specification while preserving its existing Feedback page and records. Work on isolated branches. No production data migration, account federation, live provider/payment action, merge or deployment without explicit approval.


## PlatinumBridge — Minecraft plugin rebuild and ecosystem integration roadmap

### Confirmed product identity
PlatinumBridge is a **Minecraft Paper plugin** whose original purpose is to connect, coordinate and enhance other plugins. Preserve that identity. This repository is not merely a generic cross-product schema package, and it must not be archived on the assumption that its responsibilities belong elsewhere.

### Integration-first strategy
- Rebuild the plugin's foundations and improve lifecycle, configuration, persistence, diagnostics, testing and compatibility while retaining its existing feature set and integration purpose.
- Keep specialist plugins as specialist providers. Maintain optional adapters for the existing ecosystem (including AuraSkills, Vault, PlaceholderAPI, EliteMobs and other verified integrations) rather than immediately reimplementing every feature.
- Missing optional plugins must not prevent PlatinumBridge from starting. Each adapter must detect availability/version compatibility, register and unregister cleanly, and fail safely.
- Add PlatinumBridge-native modules where they provide genuinely custom value. Over time, make skills, progression, rewards, combat, movement and profiles available as optional standalone modules. Existing integrations remain supported where practical, so server owners can choose native or third-party providers.
- Target a single installable PlatinumBridge JAR initially, with internal module boundaries. Do not split it into multiple required plugins without a demonstrated need.

### Guild player-profile integration
- Minecraft/Paper remains authoritative for Minecraft UUIDs, characters, inventory, world state and gameplay progression.
- Guild is the player-facing identity and profile destination. A member can request a short-lived, single-use pairing code in Guild, enter it in-game, prove control of their Minecraft account, review the requested scopes and explicitly confirm linking.
- Sync only approved profile summaries/events, such as username/avatar, selected server, playtime, skills/levels, achievements, quest milestones and selected public statistics. Do not transmit chat, private messages, inventory, IP address, precise location or command history by default.
- Linking must be optional and revocable. Support scope changes, unlinking, data export/deletion and server-side account isolation.
- Use an approved HTTPS API with per-server revocable credentials, TLS, signed requests, timestamps/nonces or equivalent replay protection, rate limits, versioned payloads, audit events and idempotency keys. Never embed Supabase service-role/database secrets in the JAR.
- Queue events durably and retry when Guild/API is offline. Keep all network/database work off the Minecraft main thread; gameplay must remain available when external services fail.
- GitHub is only for source, issues, branches, PRs and build artifacts. **Never send player data to GitHub.**

### SmartHub operations and releases
- SmartHub coordinates development, build artifacts, compatibility reporting, release notes and approved server monitoring.
- GitHub remains authoritative for source/branches/PRs; CI for build/test results; the Minecraft host for installed version, runtime and deployment state.
- Initially, SmartHub provides a tested release artifact and the owner manually uploads `PlatinumBridge.jar` to the server's `plugins` folder and restarts it.
- Host-specific automated deployment may be added later if supported, with least-privilege credentials, explicit approval, pre-deploy backup, health verification and rollback. Do not claim SmartHub can deploy to a host until that integration exists and is tested.

### Rebuild phases
1. **Foundation and compatibility:** confirm Minecraft/Paper target versions; consolidate the build system; establish clean plugin lifecycle, configuration, logging and CI.
2. **Integration recovery:** repair optional dependency detection, bridge registration/unregistration, reload lifecycle and compatibility tests; preserve verified existing adapters.
3. **Profiles and persistence:** UUID-based durable profiles, migrations, bounded caches, safe shutdown/restart and offline placeholder support.
4. **Gameplay restoration:** restore and test existing custom movement, combat, rewards, progression, menus, commands and configured features.
5. **Guild linking:** sandbox pairing challenge, UUID proof, consent scopes, unlink/revoke and profile API contract.
6. **Profile sync:** reliable event/outbox queue, idempotent sync, privacy controls, export/deletion and Guild profile rendering.
7. **SmartHub operations:** release artifact, compatibility matrix, server heartbeat, plugin version, connector health and redacted diagnostics.
8. **Standalone expansion:** optional native skill/progression/combat/movement/reward modules while retaining third-party adapters.

### Installation and release model
- The first delivery remains a normal Paper plugin JAR. The owner uploads the tested JAR to the Minecraft server's `plugins` directory and restarts the server.
- Do not add a second connector file/plugin for Guild; the Guild connector is an optional built-in PlatinumBridge module.
- Automated installation/update is a later host-specific capability, not assumed. Require explicit owner approval, backup, staged rollout, health check and rollback before any automatic deployment.

### Acceptance and safety gates
- Test startup with each optional integration present, absent and incompatible; one missing adapter must never disable core features.
- Test clean install, upgrade, reload, shutdown/restart, database/API outage, duplicate event delivery and recovery.
- Verify UUID ownership, one-time pairing expiry, consent scopes, unlink/revoke, cross-account isolation and no unauthorised data fields.
- Verify no secrets or player data enter JAR contents, GitHub, CI logs or public diagnostics.
- Do not claim a feature or compatibility target complete until a reproducible Paper server test and CI evidence exist.
- No production player-data sync, server credential installation, production database migration, live server deployment or automatic update is authorised by this roadmap entry.
