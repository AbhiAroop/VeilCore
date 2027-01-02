================================================================================
                    VEILCORE BINDINGS SYSTEM -- GAME DESIGN DOCUMENT
                                Version 1.0 | January 2027
================================================================================

TABLE OF CONTENTS
-----------------
  1. System Overview
  2. Architecture & Integration Points
  3. Core Mechanics Shared Across All Bindings
  4. CONFIRMED BINDING #1: Beastwright (Summoner / Commander)
  5. CONFIRMED BINDING #2: Spireward (Zone Controller)
  6. CONFIRMED BINDING #3: Riftmaw (Damage Absorber / Rift Walker)
  7. NEW BINDING PROPOSALS (6 Concepts for Brainstorming)
  8. Inter-Binding Interactions (Counters, Synergies, Group Roles)
  9. Evolution Requirements Beyond Levels
  10. Elemental System Integration
  11. Visual Identity & Particle Design Language
  12. Skill Tree Design Philosophy
  13. Rejected Concepts (Archive for Inspiration)
  14. Open Questions & Brainstorming Prompts


================================================================================
SECTION 1: SYSTEM OVERVIEW
================================================================================

"Bindings" are VeilCore's class/path system. When a player reaches a certain
point in their progression, they choose a Binding -- a permanent (or costly-
to-respec) commitment that defines their combat playstyle, unlocks a unique
ability kit, and shapes how they interact with every other system in the game.

KEY DESIGN PILLARS:
  - ONE DEFINING MECHANIC per Binding. Not a grab-bag of abilities -- a single
    core idea that every ability extends from.
  - Evolutions are POWER SPIKES, not just stat bumps. Each evolution should
    change HOW you play, not just how hard you hit.
  - Clear strengths AND weaknesses. No Binding should be "the best." Every
    Binding should have matchups it dreads and matchups it dominates.
  - Designed for Minecraft's combat system: melee swings, projectiles, entity
    spawning, particle effects, armor-stand tricks, and the existing custom
    stat framework.
  - Integration with VeilCore's elemental system (Fire, Nature, Earth,
    Lightning, Water, Air, Shadow, Light and hybrids like Ice, Storm, Ash).

NAMING CONVENTION: All Bindings use evocative compound words. The rejected
concepts used "-bound" suffixes (Threadbound, Glyphbound, etc.) but the
confirmed Bindings use unique names (Beastwright, Spireward, Riftmaw). New
proposals can use either convention as long as the name is memorable and hints
at the playstyle.


================================================================================
SECTION 2: ARCHITECTURE & INTEGRATION POINTS
================================================================================

This section documents the existing VeilCore systems that Bindings must
integrate with. Anyone brainstorming new abilities or mechanics should
understand what is already built and available.

2.1 PLAYER STATS (PlayerStats.java)
------------------------------------
Every player has these stats, which Binding abilities should scale from:

  COMBAT STATS:
    health (int, default 100)
    armor (int, default 0) -- physical damage reduction: armor*100/(100+armor)
    magicResist (int, default 0) -- magic damage reduction: MR*100/(100+MR)
    physicalDamage (int, default 5)
    magicDamage (int, default 5)
    rangedDamage (int, default 5)
    mana (int, current pool, default 100)
    totalMana (int, maximum mana pool)
    manaRegen (int, per tick, default 1)
    cooldownReduction (int, 0-100%, default 0)
    criticalChance (double, 0.0-1.0, default 0.00)
    criticalDamage (double, multiplier, default 1.5x)
    burstChance (double, 0.0-1.0, default 0.01)
    burstDamage (double, multiplier, default 2.0x)
    attackSpeed (double, attacks/sec, default 0.5)
    speed (double, movement speed, default 0.1)
    lifeSteal (double, % of physical damage healed)
    omnivamp (double, % of ALL damage healed)
    healthRegen (double, HP/tick, default 0.3)

  UTILITY STATS:
    luck (int)
    miningFortune, farmingFortune, lootingFortune, fishingFortune
    attackRange (double, default 3.0 blocks)
    size (double, 0.0625 to 16.0, default 1.0)

  DAMAGE FORMULAS:
    Physical: base physicalDamage * critMultiplier * burstMultiplier
    Magic: base magicDamage * critMultiplier * burstMultiplier
    Reduction: damage * (1 - stat*100/(100+stat)/100)

  Binding abilities should use these stats as scaling inputs. For example:
    - Beastwright summon HP could scale with: summonerHealth * 0.5 + magicDamage * 2
    - Spireward aura damage could scale with: magicDamage * 0.3 per tick
    - Riftmaw void release could scale with: storedDamage * (1 + magicDamage/100)

2.2 ABILITY SYSTEM (AbilityManager.java)
-----------------------------------------
Existing pattern for abilities:
  - Check mana cost via profile.getStats().canUseMana(cost)
  - Deduct mana via profile.getStats().useMana(cost)
  - Calculate cooldown: baseCooldown * (1 - CDR/100), minimum 1 second
  - Set cooldown via setCooldown(player, abilityId, milliseconds)
  - Damage application through applyAbilityDamageToTarget() which handles
    both regular entities AND NPCs (Citizens integration)
  - Omnivamp healing is applied automatically for magic damage
  - Entity hit cooldowns prevent the same ability from hitting the same
    target more than once per 2 seconds

  Binding abilities MUST follow this pattern for consistency.

2.3 SKILL TREE SYSTEM (SkillTree.java, SkillTreeNode.java)
------------------------------------------------------------
  - Visual grid-based trees displayed in chest GUIs (6 rows x 9 columns)
  - Nodes have: id, name, description, Material icon, ChatColor, grid position
  - Nodes can be upgradable (maxLevel > 1) with per-level descriptions/costs
  - Token tiers: BASIC, ADVANCED, EXPERT (higher tiers for deeper nodes)
  - Connections between nodes with minimum level requirements
  - Root node is always available; other nodes require a connected parent
  - SkillTreeBuilder pattern for programmatic tree construction

  Each Binding will need its OWN skill tree (separate from the 5 gathering/
  combat skill trees that already exist). Binding trees should use 5-6 rows
  and branch into the Binding's sub-specializations.

2.4 ELEMENTAL SYSTEM
---------------------
  8 base elements with a counter cycle:
    Fire > Nature > Earth > Lightning > Water > Air > Shadow > Light > Fire

  Damage multipliers:
    Strong matchup: 1.4x damage
    Weak matchup: 0.6x damage
    Neutral: 1.0x

  7 hybrid elements:
    Ice (Air + Water), Storm (Fire + Lightning), Mist (Water + Air),
    Decay (Earth + Shadow), Radiance (Light + Lightning),
    Ash (Fire + Shadow), Purity (Water + Light)

  Bindings can have ELEMENTAL AFFINITIES that make certain elements stronger
  or unlock hybrid interactions. See Section 10 for detailed integration.

2.5 PROFILE SYSTEM (PlayerProfile.java)
-----------------------------------------
  - Multi-slot characters (multiple profiles per account)
  - Currencies: Units, Premium Units, Essence, Bits
  - Profile levels 1-100 with XP progression
  - Skill data per profile (Mining, Excavating, Fishing, Farming, Combat)
  - Inventory/equipment tracked per profile
  - Unlocked abilities and enabled abilities tracked as Sets of Strings
  - Playtime tracking per profile

  The Binding choice should be stored on the PlayerProfile. It is a per-
  character decision, not per-account.

2.6 ENTITY SYSTEM (CustomEntityManager.java)
----------------------------------------------
  - Custom mob spawning with VeilCoreModels integration
  - Model attachment and animation state management (IDLE, WALK, ATTACK, HURT, DEATH)
  - Custom mob stats (CustomMobStats)
  - Summon tracking: Map<UUID, List<LivingEntity>> for owner -> summons
  - Interactive behavior interface for custom entity interactions
  - Hurt tinting system for visual feedback

  This is critical for Beastwright (summon creatures) and potentially other
  Bindings that spawn entities. The system already supports summon ownership
  tracking.

2.7 EXISTING SKILLS (5 Gathering/Combat Skills)
-------------------------------------------------
  Mining, Excavating, Fishing, Farming, Combat -- each with:
    - Leveling (XP-based)
    - Subskills with milestones
    - Skill trees with token-based node unlocking
    - Active and passive abilities
    - Stat rewards per level (health, armor, damage, etc.)

  Bindings are a SEPARATE progression track from these skills. A player can
  be a high-level Miner AND a Beastwright. The two systems complement each
  other but don't overlap.


================================================================================
SECTION 3: CORE MECHANICS SHARED ACROSS ALL BINDINGS
================================================================================

3.1 BINDING LEVELS (1-50)
---------------------------
  Unlike profile levels (1-100) which are general, Binding levels represent
  mastery of your chosen path. XP sources:
    - Using Binding abilities in combat
    - Completing Binding-specific challenges
    - Defeating enemies while Binding abilities are active
    - Binding-specific gathering/crafting tasks (varies by Binding)

  XP curve should feel rewarding early and challenging late:
    Levels 1-10:  ~500 XP per level (fast, pre-evolution grind)
    Levels 11-25: ~2,000 XP per level (steady, learning your kit)
    Levels 26-40: ~5,000 XP per level (invested, deeper mastery)
    Levels 41-50: ~12,000 XP per level (prestige, final push)

3.2 EVOLUTION STAGES
----------------------
  Every Binding shares the same evolution framework:

  STAGE 0: UNAWAKENED (Levels 1-9)
    - No Binding abilities yet.
    - Each level grants STAT BUFFS specific to the Binding's scaling.
    - The player is learning their role through stat identity alone.
    - Example: Beastwright gets +Magic Damage, +Mana, +Health per level.

  STAGE 1: AWAKENED (Level 10, Evolution Quest required)
    - First ability unlock -- the Binding's SIGNATURE mechanic.
    - This single ability defines the entire playstyle going forward.
    - 3-4 additional abilities unlock between levels 10-24.

  STAGE 2: ASCENDED (Level 25, Evolution Quest required)
    - Major power spike. Core mechanic expands significantly.
    - 4-5 new abilities, including the first ULTIMATE-tier ability.
    - Existing abilities gain enhanced versions or modifiers.

  STAGE 3: TRANSCENDED (Level 40, Evolution Quest required)
    - Final form. Full kit unlocked. Mastery territory.
    - 3-4 capstone abilities including the PINNACLE ability.
    - All previous abilities have their final enhanced forms.
    - Passive auras/effects that change the battlefield around you.

3.3 STAT PROGRESSION PER LEVEL
---------------------------------
  Each level (1-50) grants small stat bonuses matching the Binding's identity.
  These are applied to the player's DEFAULT stats (not equipment), so they
  persist across gear changes.

  Format: +X per level to relevant stats.
  Pre-evolution levels (1-9) give slightly higher stat gains to compensate
  for having no abilities.

3.4 BINDING SKILL TREE
------------------------
  Each Binding has a dedicated skill tree with 25-40 nodes across a 9x6 grid.
  The tree branches into 2-3 SUB-PATHS that let players specialize further
  within their Binding.

  Token sources for Binding trees:
    - Binding level-ups grant Binding Tokens (separate from skill tokens)
    - Evolution quests grant bonus tokens
    - Special challenges grant rare tokens for deep nodes

  Tree structure (universal template):
    Row 1: Root node (always unlocked) + 2 early branches
    Row 2: Branch into sub-paths (3 columns)
    Row 3: Mid-tier specialization nodes
    Row 4: Advanced nodes (require ADVANCED tier tokens)
    Row 5: Expert/capstone nodes (require EXPERT tier tokens)
    Row 6: Ultimate node per sub-path (1 per branch, mutually exclusive?)

3.5 MANA ECONOMY
------------------
  All Binding abilities cost mana. Mana management is a universal skill
  requirement. Design targets:
    - Basic abilities: 15-30 mana (spammable with regen)
    - Core abilities: 40-60 mana (use thoughtfully)
    - Powerful abilities: 80-120 mana (commit to using)
    - Ultimate abilities: 150-250 mana (all-in moments)

  With default mana of 100 and regen of 1/tick, players start mana-starved
  and need to invest in Mana/Mana Regen through gear and skill trees to
  sustain their kit.


================================================================================
SECTION 4: BEASTWRIGHT (Summoner / Commander)
================================================================================

CORE FANTASY: "Earn the loyalty of creatures, build a team of kin, and win
battles through preparation, bonds, and smart summon composition."

CORE MECHANIC: Summon and command creatures from your roster. Team Size (TS)
system -- summons cost 1-5 TS, and your maximum TS grows with evolution.
Players curate a roster of unlocked creatures, customize their stats, and
select squads before combat.

ROLE: Sustained damage + tactical flexibility (through summon composition)
DIFFICULTY: Medium (easy to summon, hard to optimize compositions)

STAT SCALING:
  Primary: Magic Power, Mana, Mana Regen
  Secondary: Cooldown Reduction, Armor, Magic Resist
  Per-level gains (1-50):
    +3 Magic Damage per level
    +5 Mana per level
    +1 Mana Regen every 3 levels
    +2 Health per level
    +1 Armor every 5 levels

STRENGTHS:
  - Sustained damage output (summons fight while you maneuver)
  - Tactical preparation (right squad for the right fight)
  - Sustained mana pools (summons persist, not spammed)
  - Group utility (summons can tank, DPS, or support)
  - Strongest when you know the fight and prepare the correct squad

WEAKNESSES:
  - Isolated summoner is extremely vulnerable (squishy without summons)
  - AoE damage clusters and kills summons
  - Mana drain effects remove your entire army
  - Assassins can bypass summons and burst the summoner
  - Long setup time -- ambushed Beastwrights lose hard
  - Summons can be crowd-controlled individually

4.1 EVOLUTION PROGRESSION
---------------------------

  UNAWAKENED (Levels 1-9):
    - No summons. Stat buffs only.
    - Level 1: +10 Magic Damage, +20 Mana
    - Level 5: +5 Armor, +5 Magic Resist
    - Level 9: +15 Magic Damage, +30 Mana (preparing for Awakening)
    - Passive: "Kinship Sense" -- nearby passive mobs are highlighted with
      particles. Flavor ability that hints at the Binding's theme.

  AWAKENED (Level 10-24, Max TS: 3):
    - SIGNATURE ABILITY: "Call Kin" -- Summon a single creature from your
      roster. The creature has its own HP bar, attacks enemies, and follows
      basic commands (Attack, Defend, Follow, Stay).
    - Level 12: "Bond Pulse" (Passive) -- When a summon kills an enemy, you
      gain a small heal and mana restore.
    - Level 15: "Kin Shield" (Active, 40 mana, 15s CD) -- Your nearest
      summon leaps in front of you, absorbing the next hit. The summon takes
      the damage instead of you.
    - Level 18: "Pack Tactics" (Passive) -- When 2+ summons attack the same
      target, each deals 15% bonus damage.
    - Level 22: "Wild Surge" (Active, 60 mana, 25s CD) -- All active summons
      gain +50% attack speed and +25% movement speed for 8 seconds.

  ASCENDED (Level 25-39, Max TS: 6):
    - Evolution unlocks multiple simultaneous summons (up to TS limit).
    - Level 25: "Kin Evolution" (Active, 80 mana, 60s CD) -- Target one of
      your summons to permanently evolve it. Evolved kin gain a stat boost
      and a unique ability based on their species.
    - Level 28: "Summon Swap" (Active, 25 mana, 10s CD) -- Instantly
      desummon one creature and summon another from your roster. No TS
      gap -- it's seamless.
    - Level 30: "Pack Howl" (Active, 50 mana, 30s CD) -- All summons
      release a fear aura. Enemies within 5 blocks are Slowed for 3 seconds.
      If 3+ summons are active, enemies are also Weakened (-20% damage).
    - Level 33: "Shared Senses" (Passive) -- You can see through any
      summon's eyes by looking at them and sneaking. Useful for scouting.
    - Level 37: ULTIMATE: "Alpha's Command" (Active, 120 mana, 45s CD) --
      All summons simultaneously charge a single target, dealing combined
      burst damage equal to 200% of their individual DPS for 3 seconds.

  TRANSCENDED (Level 40-50, Max TS: 10):
    - Level 40: "Pack Mastery Aura" (Passive) -- All summons within 15
      blocks gain +20% to all stats. Summons further away lose the bonus
      but gain +30% movement speed to return to you.
    - Level 43: "Primal Bond" (Active, 100 mana, 90s CD) -- Fuse with one
      of your summons. You gain their stats as bonuses, their abilities as
      your own, and your model transforms to a hybrid form for 20 seconds.
      The summon is consumed for the duration.
    - Level 45: "Kin Resurgence" (Passive) -- When a summon dies, it leaves
      behind a spirit echo. After 10 seconds, the echo revives the summon
      at 50% HP. Each summon can only resurrect once per fight.
    - Level 48: PINNACLE: "Beast Sovereign" (Active, 250 mana, 120s CD) --
      Summon a Legendary Kin -- a massive 5-TS creature chosen from a special
      elite roster. Legendary Kin have their own ability kit, unique models,
      and last for 60 seconds. Only one Legendary Kin can exist at a time.

4.2 SUMMON ROSTER SYSTEM
---------------------------
  Players unlock creatures by:
    - Defeating certain mobs and having a chance for "Kin Bond" drop
    - Completing Beastwright-specific challenges
    - Discovering rare creatures in specific biomes

  Each creature has:
    - Base stats (HP, Damage, Speed, Armor) that scale with summoner level
    - A TS cost (1 = small specialist, 3 = versatile, 5 = elite centerpiece)
    - A species ability (e.g., Wolf: Pack Howl, Spider: Web Snare)
    - A level (1-20) that increases through combat alongside you
    - Customizable stat distribution (player allocates points on level-up)

  Squad Presets: Save up to 5 squad loadouts for quick switching between
  fights. Each preset specifies which kin are summoned and in what order.

4.3 SKILL TREE BRANCHES
--------------------------
  BRANCH A: "Pack Alpha" (Command & Tactics)
    - Increases max TS
    - Improves summon commands (adds "Flank," "Retreat," "Guard Area")
    - Passive: Summons inherit a portion of your elemental affinity
    - Capstone: "Warlord" -- summons gain their own mini-skill-tree

  BRANCH B: "Kin Shaper" (Summon Enhancement)
    - Increases individual summon stats
    - Unlocks summon evolution paths
    - Passive: Evolved summons gain a second species ability
    - Capstone: "Chimera" -- fuse two summons into one hybrid creature

  BRANCH C: "Symbiote" (Summoner-Summon Bond)
    - Increases benefits the summoner gets FROM summons
    - Shared HP pool options, damage reflection through summons
    - Passive: When you heal, summons heal. When summons deal damage, you heal.
    - Capstone: "One With the Pack" -- your stats are the average of you and
      all active summons (can be very strong with buffed summons)


================================================================================
SECTION 5: SPIREWARD (Zone Controller)
================================================================================

CORE FANTASY: "Summon a mystical Spire, control the battlefield through aura
zones, and punish enemies who fight inside your domain."

CORE MECHANIC: Place a Spire/Locus entity that creates concentric aura rings.
Inner Ring (3-block radius, strongest effects), Middle Ring (6-block radius,
standard effects), Outer Ring (10-block radius, weakest effects). Enemies
and allies inside rings receive different effects based on your chosen auras.

ROLE: Mage-controller hybrid, short-to-mid range, area denial
DIFFICULTY: Medium-to-High (positioning the Spire is everything)

STAT SCALING:
  Primary: Magic Power, Mana, Mana Regen, Cooldown Reduction
  Secondary: Health, Armor
  Per-level gains (1-50):
    +4 Magic Damage per level
    +4 Mana per level
    +1 Mana Regen every 2 levels
    +2 Health per level
    +1 Cooldown Reduction every 4 levels

STRENGTHS:
  - Extreme zone control -- enemies must leave or suffer
  - Very strong in chokepoints, objectives, and island defense
  - High sustained AoE damage to enemies in your zones
  - Ally buffs make you a powerful team player
  - Punishes melee-heavy opponents who have to enter your domain

WEAKNESSES:
  - Spire is destructible -- killing it removes all zones
  - Mobile enemies can kite you out of your own zones
  - Useless if forced to move constantly (chases, open-field PvP)
  - Setup time before the Spire's auras are at full power
  - Long-range attackers can snipe from outside outer ring

THREE UPGRADE SUB-PATHS (chosen through skill tree, not mutually exclusive):
  OFFENCE: Increases magic damage, aura tick damage, adds aggressive effects
  DEFENCE: Increases Spire durability, self-healing, damage reduction in zones
  UTILITY: Increases zone radius, efficiency, adds crowd control effects

5.1 EVOLUTION PROGRESSION
---------------------------

  UNAWAKENED (Levels 1-9):
    - No Spire. Stat buffs only.
    - Level 1: +10 Magic Damage, +15 Mana
    - Level 5: +5 Armor, +10 Mana Regen (total, not per level)
    - Level 9: +15 Magic Damage, +20 Mana
    - Passive: "Ley Sense" -- You can feel mana currents. Standing still for
      3 seconds reveals nearby entity locations through walls (8-block radius,
      particle outlines). Flavor utility for the zone-control theme.

  AWAKENED (Level 10-24, 1 Ring):
    - SIGNATURE ABILITY: "Summon Spire" (Active, 50 mana, 30s CD to resummon)
      Place your Spire at your current location. The Spire has its own HP bar
      (scales with your Magic Damage + Health). Only the Inner Ring is active.
      Inner Ring (3 blocks): Enemies take magic damage per second. Allies
      gain +10% mana regen.
    - Level 12: "Desummon Spire" (Active, no cost) -- Recall your Spire,
      refunding 30% of its remaining HP as mana.
    - Level 15: "Laser Focus" (Passive) -- While you stand within your Inner
      Ring, your Magic Damage is increased by 15%.
    - Level 18: "Armor Shred" (Passive) -- Enemies in your Inner Ring lose
      5 Armor and 5 Magic Resist per second they remain (stacks up to 25).
    - Level 22: "Stomp" (Active, 35 mana, 12s CD) -- Slam the ground near
      your Spire. Enemies in Inner Ring are knocked back and stunned for 1s.
      Only usable within 5 blocks of your Spire.

  ASCENDED (Level 25-39, 3 Rings):
    - Middle Ring (6 blocks) and Outer Ring (10 blocks) become active.
    - Middle Ring: Enemies are Slowed by 20%. Allies gain +5% damage.
    - Outer Ring: Enemies are revealed (no invisibility). Allies gain a
      movement speed boost.
    - Level 25: "Ally Binding Buffs" (Passive) -- Allies in your zones gain
      specific stat bonuses based on THEIR Binding type. (This encourages
      team diversity.)
    - Level 28: "Spire Pulse" (Active, 60 mana, 20s CD) -- Your Spire
      releases a shockwave. All enemies in ALL rings take a burst of magic
      damage. Damage is highest in Inner, lowest in Outer.
    - Level 30: "Slices" (Active, 45 mana, 8s CD) -- Launch crescent-shaped
      projectiles from your Spire toward a target direction. The projectiles
      travel through all rings and deal damage to enemies they pass through.
    - Level 33: "Dampening Field" (Passive) -- Enemies in your Middle Ring
      have their Cooldown Reduction reduced by 30%. Their abilities take
      longer to come back while in your domain.
    - Level 37: ULTIMATE: "Barrier Flight" (Active, 100 mana, 45s CD) --
      Become tethered to your Spire by an energy beam. You can fly freely
      within your Outer Ring for 10 seconds. While flying, your abilities
      cost 50% less mana and you are immune to crowd control.

  TRANSCENDED (Level 40-50, 3+ Rings + Spire Network):
    - Level 40: "Jump to Spire" (Active, 30 mana, 15s CD) -- Teleport
      instantly to your Spire's location. If you have multiple Spires
      (from Spire Network), cycle between them.
    - Level 42: "Spire Network" (Passive) -- You can now place UP TO 3
      Spires simultaneously. Each Spire has its own ring system. Overlapping
      rings STACK their effects (but with diminishing returns: 100% + 60% +
      30% for overlaps).
    - Level 45: "Warden's Judgment" (Active, 80 mana, 30s CD) -- Mark an
      enemy. That enemy takes 25% increased damage from all sources while
      inside ANY of your rings. Lasts 10 seconds.
    - Level 48: PINNACLE: "Domain Expansion" (Active, 250 mana, 120s CD) --
      For 15 seconds, ALL your ring radii TRIPLE. The Inner Ring extends to
      9 blocks, Middle to 18, Outer to 30. During Domain Expansion, ring
      effects are 50% stronger, and a new effect activates: enemies cannot
      leave the Outer Ring (a barrier prevents exit). You gain 30% damage
      reduction for the duration. THE SPIRE BECOMES INVULNERABLE during
      Domain Expansion.

5.2 PASSIVE DETAILS
---------------------
  Laser Focus: +15% Magic Damage in Inner Ring, +8% in Middle, +3% in Outer.
  Armor Shred: -5/sec in Inner, -3/sec in Middle, -1/sec in Outer (capped).
  Dampening Field: -30% CDR in Middle, -15% in Outer.
  Ally Binding Buffs: Depends on ally's Binding:
    - Beastwright allies: Summons gain +10% damage in your zones
    - Riftmaw allies: Void meter charges 20% faster in your zones
    - Other Bindings: Generic +5% damage, +5% damage reduction

5.3 SKILL TREE BRANCHES
--------------------------
  BRANCH A: "Siege" (Offence)
    - Increases aura tick damage
    - Adds elemental damage types to rings (Fire inner, Lightning middle, etc.)
    - Passive: Spire Pulse chains lightning between enemies
    - Capstone: "Annihilation Aura" -- Inner Ring deals 3x damage but shrinks
      to 2-block radius

  BRANCH B: "Bastion" (Defence)
    - Increases Spire HP and self-healing
    - Adds damage reduction inside your zones
    - Passive: Spire regenerates HP when not taking damage
    - Capstone: "Fortress" -- Spire gains a physical shield barrier that
      absorbs a percentage of damage for allies standing next to it

  BRANCH C: "Dominion" (Utility)
    - Increases ring radii
    - Adds crowd control effects to rings
    - Passive: Outer Ring applies silence (prevents ability use) for 2s on
      entry
    - Capstone: "All-Seeing" -- enemies in ANY of your rings are permanently
      revealed to your entire team, even through walls


================================================================================
SECTION 6: RIFTMAW (Damage Absorber / Rift Walker)
================================================================================

CORE FANTASY: "Tear holes in reality -- swallow attacks into the void and
unleash them when your enemies least expect it."

CORE MECHANIC: Maintain a VOID METER that fills by absorbing incoming damage,
projectiles, and debuffs. Release stored energy as devastating burst damage.
Create portal pairs for repositioning. Phase shift for invulnerability windows.

ROLE: Burst damage + utility hybrid, counter-puncher
DIFFICULTY: High (timing absorbs and releases is everything)

STAT SCALING:
  Primary: Magic Power, Mana, Cooldown Reduction
  Secondary: Health, Magic Resist
  Per-level gains (1-50):
    +4 Magic Damage per level
    +3 Mana per level
    +1 Cooldown Reduction every 3 levels
    +3 Health per level
    +1 Magic Resist every 4 levels

STRENGTHS:
  - Punishes aggressive attackers (the more they hit you, the harder you hit back)
  - Excellent repositioning with portals
  - Phase shift provides clutch invulnerability
  - Scales with fight length (long fights = more stored damage)
  - Counter-play specialist -- absorbs enemies' strongest attacks and throws
    them back

WEAKNESSES:
  - Low sustained damage output (must absorb before bursting)
  - Void meter decays if you don't absorb or release
  - Useless against passive/kiting enemies who don't give you damage to absorb
  - Phase shift has a hard cooldown and can be baited out
  - Portals are visible to enemies and can be camped
  - Mana-hungry -- absorbing costs mana, releasing costs mana

VOID METER MECHANICS:
  - Maximum capacity scales with Magic Damage + Mana: base 200 + magicDamage*2
  - Fills by: taking damage (1:1 ratio), absorbing projectiles, absorbing
    debuffs (flat amounts per debuff type)
  - Decays at 5% per second after 5 seconds of not absorbing or releasing
  - Visual indicator: particle ring around player grows with void charge
  - Color shifts from dark purple (low) to bright violet (mid) to white-hot
    (full)

6.1 EVOLUTION PROGRESSION
---------------------------

  UNAWAKENED (Levels 1-9):
    - No void abilities. Stat buffs only.
    - Level 1: +10 Magic Damage, +15 Mana
    - Level 5: +5 Magic Resist, +5 CDR
    - Level 9: +15 Magic Damage, +10 Health
    - Passive: "Void Whispers" -- Occasionally see brief flickers of
      translucent reality tears near you (particle-only, no gameplay effect).
      Enemies near you hear a faint whispering sound. Flavor ability for
      the theme.

  AWAKENED (Level 10-24, Basic Void):
    - SIGNATURE ABILITY: "Void Absorb" (Active, 20 mana, 3s CD) -- Activate
      to enter a 1.5-second absorb state. During this state, 60% of incoming
      damage is stored in your Void Meter instead of damaging you. Visual:
      dark purple shield particles.
    - Level 12: "Rift Step" (Active, 25 mana, 8s CD) -- Short-range teleport
      (8 blocks) in the direction you're looking. Leaves a brief rift particle
      trail. Can teleport through walls if thin enough.
    - Level 15: "Void Spit" (Active, costs 30% of Void Meter, 5s CD) --
      Release a small portion of stored damage as a projectile. Deals damage
      equal to the void energy spent. Fast, spammable for chip damage.
    - Level 18: "Rift Echo" (Passive) -- After using Rift Step, your next
      attack within 3 seconds deals bonus magic damage equal to 10% of your
      current Void Meter.
    - Level 22: "Entropy Aura" (Passive) -- Enemies within 3 blocks of you
      have their healing reduced by 20%. If your Void Meter is above 50%,
      the reduction increases to 40%.

  ASCENDED (Level 25-39, Portal Pairs + Phase Shift):
    - Level 25: "Void Release" (Active, costs 100% of Void Meter, 15s CD) --
      Release ALL stored damage in a devastating AoE explosion centered on
      you (6-block radius). Damage equals stored void energy * (1 + magicDamage
      /200). You are stunned for 0.5 seconds after release (commit cost).
    - Level 27: "Portal Pair" (Active, 60 mana, 30s CD) -- Place two linked
      portals within 30 blocks of each other. You and allies can step through
      one to teleport to the other. Portals last 20 seconds. Enemies can see
      portals but cannot use them.
    - Level 30: "Phase Shift" (Active, 50 mana, 25s CD) -- Become intangible
      for 2 seconds. You cannot take damage, be targeted, or be crowd-
      controlled. You also cannot deal damage or use other abilities during
      Phase Shift. You appear translucent to others.
    - Level 33: "Void Hunger" (Passive) -- Your Void Absorb now also absorbs
      projectiles (arrows, tridents, fireballs) that would hit you. Each
      projectile absorbed adds a flat amount to Void Meter based on the
      projectile's base damage.
    - Level 37: ULTIMATE: "Dimensional Tear" (Active, 100 mana + 50% Void
      Meter, 60s CD) -- Tear open a rift at a target location (15-block
      range). The tear persists for 5 seconds and pulls enemies toward its
      center (like a black hole, 8-block pull radius). Enemies at the center
      take continuous magic damage. When the tear closes, it explodes for
      damage equal to all void energy consumed plus 50% of your Magic Damage.

  TRANSCENDED (Level 40-50, Full Void Mastery):
    - Level 40: "Maw's Hunger" (Passive) -- Passively absorb 10% of ALL
      incoming damage into your Void Meter without needing to activate Void
      Absorb. This is automatic and has no mana cost.
    - Level 43: "Void Walk" (Active, 40 mana, 20s CD) -- Enter a pocket
      dimension for up to 5 seconds. You are completely removed from the
      battlefield (invisible, intangible, untargetable). While in Void Walk,
      you can see the battlefield as a ghostly overlay and choose where to
      re-emerge within 15 blocks. When you exit, deal AoE damage at your
      emergence point based on 25% of your Void Meter.
    - Level 45: "Cascade Release" (Passive upgrade to Void Release) -- Void
      Release no longer stuns you. Additionally, if Void Release kills an
      enemy, 30% of the spent void energy is immediately restored.
    - Level 48: PINNACLE: "Dimensional Collapse" (Active, 250 mana + 100%
      Void Meter, 180s CD) -- Channel for 3 seconds, then release the
      ENTIRE contents of your Void Meter as a massive reality collapse.
      20-block radius. Enemies take the full stored void damage PLUS 100%
      of your Magic Damage as bonus. Additionally, gravity inverts in the
      area for 3 seconds (enemies float upward), and all portals you've
      placed detonate for bonus damage. After Dimensional Collapse, your
      Void Meter capacity is doubled for 30 seconds.

6.2 SKILL TREE BRANCHES
--------------------------
  BRANCH A: "Devourer" (Absorption Focus)
    - Increases Void Meter capacity
    - Void Absorb absorbs 80% of damage instead of 60%
    - Passive: Absorbing damage heals you for 5% of damage absorbed
    - Capstone: "Endless Maw" -- Void Meter no longer decays

  BRANCH B: "Detonator" (Release Focus)
    - Increases release damage multipliers
    - Void Spit becomes piercing and hits multiple targets
    - Passive: Void Release applies a DoT to enemies hit
    - Capstone: "Critical Mass" -- When Void Meter is 100% full, ALL your
      attacks deal bonus damage equal to 5% of your stored void energy

  BRANCH C: "Phase Walker" (Mobility Focus)
    - Rift Step gains 2 additional charges
    - Portal Pair lasts 60 seconds and can be placed 50 blocks apart
    - Passive: Phase Shift leaves a damage trail
    - Capstone: "Between Worlds" -- you exist partially in the void at all
      times, taking 15% less damage from all sources permanently


================================================================================
SECTION 7: NEW BINDING PROPOSALS (6 Concepts for Brainstorming)
================================================================================

These are NEW Binding concepts designed to fill different playstyle niches
without overlapping with Beastwright (summons), Spireward (zone control), or
Riftmaw (absorption/burst). Each follows the same evolution framework.

------------------------------------------------------------------------
7.1 IRONVEIL (Living Fortress / Adaptive Tank)
------------------------------------------------------------------------

CORE FANTASY: "Absorb punishment and grow stronger. Your body becomes the
weapon -- every hit you take forges new armor, new weapons, new forms."

CORE MECHANIC: A resource called TEMPER that accumulates when you take damage.
Temper can be spent to grow armor plating (increasing Armor/MR), manifest
weapons (increasing damage), or shed accumulated mass as projectiles/barriers.
The longer you fight, the more dangerous you become -- but you can also
"overheat" if you accumulate too much Temper without spending it, taking
damage over time.

ROLE: Tank / Bruiser
DIFFICULTY: Low-Medium (straightforward but rewards smart Temper management)

STAT SCALING:
  Primary: Health, Armor, Physical Damage
  Secondary: Magic Resist, Attack Speed, Health Regen
  Per-level gains:
    +5 Health per level, +2 Armor per level, +2 Physical Damage per level

STRENGTHS:
  - Extremely durable in extended fights
  - Gets STRONGER as the fight goes on (opposite of most Bindings)
  - Excellent frontline for group content
  - Can switch between tank and damage modes mid-fight

WEAKNESSES:
  - Slow and easily kited
  - Low damage at fight start (needs Temper to ramp up)
  - Overheat mechanic punishes poor Temper management
  - Magic damage bypasses physical armor plating
  - No mobility skills -- relies on teammates to engage

EVOLUTION PROGRESSION:

  UNAWAKENED (1-9): Stat buffs. +Health, +Armor, +Physical Damage per level.
    Passive: "Iron Blood" -- taking damage has a 10% chance to restore 1% HP.

  AWAKENED (10-24):
    - "Forge Skin" (Passive) -- Taking damage generates Temper (1 Temper per
      10 damage taken). Max Temper: 100. Visual: iron-colored particles
      accumulate around you as Temper rises.
    - "Iron Plating" (Active, costs 25 Temper, 5s CD) -- Consume Temper to
      gain +15 Armor and +15 Magic Resist for 10 seconds. Stacks up to 3x.
    - "Slag Throw" (Active, costs 20 Temper, 8s CD) -- Hurl accumulated
      metal shards in a cone. Damage scales with Temper consumed.
    - "Tempered Strikes" (Passive) -- While above 50 Temper, your melee
      attacks deal bonus physical damage equal to 10% of your current Temper.

  ASCENDED (25-39):
    - Max Temper: 250.
    - "Overheat" mechanic: Above 200 Temper, you take 2% max HP per second.
      Spend Temper to stay below threshold or embrace the burn for power.
    - "Bulwark" (Active, 50 Temper + 40 mana, 30s CD) -- Slam a massive
      iron wall into the ground in front of you (3 blocks wide, 4 tall).
      The wall blocks projectiles and movement for 8 seconds. HP scales
      with your Armor stat.
    - "Magnetize" (Active, 40 Temper + 30 mana, 20s CD) -- Pull all enemies
      within 8 blocks toward you by 3 blocks. Affected enemies are Slowed
      for 2 seconds.
    - "Molten Core" (Passive) -- When you Overheat, instead of only taking
      damage, you also deal AoE fire damage to enemies within 3 blocks
      (damage = 3% of your max HP per second).
    - ULTIMATE: "Titan Form" (Active, 100 Temper + 80 mana, 60s CD) --
      Transform into a towering iron giant for 15 seconds. Size increases
      by 50%, HP increases by 30%, Armor doubles, but speed is reduced by
      30%. Your attacks cleave in a 3-block radius. Temper generation is
      doubled in this form.

  TRANSCENDED (40-50):
    - Max Temper: 500.
    - "Living Arsenal" (Active, costs variable Temper) -- Shapeshift your
      arms into different weapons. Sword (fast, single target), Hammer
      (slow, AoE), Shield (blocks 80% frontal damage). Switch freely with
      a 2-second transform animation.
    - "Iron Maiden" (Active, 150 Temper + 60 mana, 45s CD) -- Encase a
      single enemy in an iron cage for 4 seconds. They cannot move, attack,
      or use abilities. They also cannot take damage from other sources
      (isolates the target).
    - "Tempered Beyond" (Passive) -- Overheat threshold rises to 400. At
      maximum Temper, you gain a passive 20% damage reduction to all sources.
    - PINNACLE: "Cataclysm" (Active, 500 Temper + 200 mana, 150s CD) --
      Expend ALL Temper in a massive ground slam. 15-block radius earthquake.
      Damage scales with Temper spent (500 Temper = 1000 base damage + 200%
      Physical Damage). All enemies are knocked up and stunned for 2 seconds.
      The terrain is visually cracked for 30 seconds (particle effect).

  SKILL TREE BRANCHES:
    A: "Juggernaut" -- More Armor, more Temper from damage, auto-Iron Plating
    B: "Berserker" -- More damage from Temper, lower Overheat threshold but
       more damage during Overheat, attack speed bonuses
    C: "Sentinel" -- Ally-protecting abilities, taunt mechanics, shared
       damage reduction aura

------------------------------------------------------------------------
7.2 THREADWEAVER (Fate Weaver / Connection Mage)
------------------------------------------------------------------------

CORE FANTASY: "Weave invisible threads between all things. Pull, bind, share,
transfer -- the connections between entities are your weapon."

CORE MECHANIC: Create THREADS -- visible particle-beam connections between
entities (players, mobs, NPCs). Threads transfer effects between connected
entities: damage sharing, buff sharing, healing transfer, movement sync.
Different thread types do different things.

ROLE: Support / Disruptor
DIFFICULTY: Very High (managing multiple threads and their effects is complex)

STAT SCALING:
  Primary: Magic Power, Mana, Cooldown Reduction
  Secondary: Health, Mana Regen
  Per-level gains:
    +3 Magic Damage per level, +5 Mana per level, +3 Health per level

STRENGTHS:
  - Unmatched utility in group play (buff/heal/damage distribution)
  - Can turn enemies' strength against them (link two enemies, damage one,
    both take it)
  - Excellent at protecting allies (redirect damage to yourself or spread it)
  - Unique disruption -- can forcibly move enemies along thread connections

WEAKNESSES:
  - Very low personal damage
  - Threads have limited range (15 blocks max) and break if exceeded
  - Extremely team-dependent -- mediocre solo
  - Vulnerable while channeling thread creation
  - Counter: AoE damage ignores thread distribution (hits everyone directly)
  - Mana-intensive to maintain multiple threads

EVOLUTION PROGRESSION:

  UNAWAKENED (1-9): Stat buffs. Passive: "Thread Sight" -- see faint lines
    between nearby entities and their targets/allies (visual only).

  AWAKENED (10-24, Max 2 Threads):
    - "Bind Thread" (Active, 25 mana, 4s CD) -- Create a thread between you
      and a target (ally or enemy, 15-block range). Thread type depends on
      target: ALLY = healing thread (your heals also heal them at 50%). ENEMY
      = pain thread (damage you deal to them is increased by 15%).
    - "Thread Snap" (Active, 15 mana, 6s CD) -- Break a thread violently.
      If it was an enemy pain thread, the enemy takes burst damage. If it was
      an ally healing thread, both you and the ally receive a small heal.
    - "Puppet Pull" (Active, 30 mana, 10s CD) -- Pull a threaded enemy 3
      blocks toward you. Only works on enemies you have a thread to.
    - "Shared Burden" (Passive) -- When a threaded ally takes damage, 20% of
      it is redirected to you instead.

  ASCENDED (25-39, Max 5 Threads + Thread Types):
    - New thread types unlocked:
      LINK THREAD: Connect two enemies. 30% of damage dealt to one is also
        dealt to the other.
      SIPHON THREAD: Connect to an enemy. Drain 3% of their mana per second,
        restoring your own.
      ANCHOR THREAD: Connect to a location (not an entity). You cannot be
        knocked back further than 5 blocks from the anchor.
    - "Web of Fate" (Active, 80 mana, 30s CD) -- Instantly create threads
      between ALL enemies within 10 blocks, linking them together. For 8
      seconds, damage to any linked enemy is split among all of them.
    - "Thread Walk" (Active, 35 mana, 12s CD) -- Teleport to any entity
      you have a thread to. Ally or enemy.
    - ULTIMATE: "Entangle" (Active, 100 mana, 45s CD) -- Target an enemy.
      All threads connected to that enemy TIGHTEN -- the enemy is rooted for
      3 seconds and takes damage equal to 5% of their max HP per thread
      connected to them.

  TRANSCENDED (40-50, Max 8 Threads + Master Weaving):
    - "Thread of Life" (Active, 80 mana, 60s CD) -- Create a special golden
      thread to an ally. If that ally would die within the next 15 seconds,
      they are instead healed to 30% HP and the thread breaks. (Single-use
      per cast.)
    - "Sever" (Active, 60 mana, 20s CD) -- Cut ALL threads on a target
      entity. Each severed thread deals burst damage (to enemies) or provides
      burst healing (to allies).
    - "Loom" (Passive) -- Threads no longer have a maximum range. Once
      created, they persist until broken by ability or death. (Previously
      15-block range limit.)
    - PINNACLE: "Tapestry of Fate" (Active, 250 mana, 120s CD) -- For 10
      seconds, you become the Loom. ALL entities within 20 blocks are
      automatically threaded to you. You can redistribute damage freely:
      choose one entity to receive ALL damage dealt to any threaded entity,
      or spread damage equally among all. During Tapestry, your threads
      cannot be broken.

  SKILL TREE BRANCHES:
    A: "Puppeteer" -- Focus on enemy manipulation (pulls, roots, forced movement)
    B: "Lifeline" -- Focus on ally support (healing threads, damage redirect,
       Thread of Life upgrades)
    C: "Web Spinner" -- Focus on thread quantity and AoE effects (more max
       threads, Web of Fate upgrades, passive thread creation)

------------------------------------------------------------------------
7.3 ASHBORN (Ember Revenant / Death-Defying Pyromancer)
------------------------------------------------------------------------

CORE FANTASY: "Burn brighter as you approach death. When you should die, you
don't -- you ignite. The closer to death, the more devastating your flames."

CORE MECHANIC: A PYRE GAUGE that fills as your HP drops. At low HP, you enter
increasing stages of combustion that massively boost your Fire damage and
grant fire-based abilities. When you would die, you instead enter EMBER FORM
-- a burning ghost state where you deal continuous AoE fire damage and have
a brief window to kill enemies and restore your HP.

ROLE: Berserker / Last-Stand Specialist
DIFFICULTY: Medium-High (playing at low HP on purpose is risky and thrilling)

STAT SCALING:
  Primary: Magic Power (Fire), Health, Omnivamp
  Secondary: Mana, Health Regen, Speed
  Per-level gains:
    +4 Magic Damage per level, +4 Health per level, +0.5% Omnivamp every 5 levels

STRENGTHS:
  - Terrifyingly strong at low HP -- enemies can't finish you off easily
  - Ember Form is a second life that can turn fights
  - High sustained fire damage to anyone near you
  - Synergizes perfectly with Fire elemental affinity
  - The "clutch" Binding -- excels at last-stand scenarios

WEAKNESSES:
  - Must be at LOW HP to access strongest abilities (risky)
  - One-shot damage bypasses the low-HP power spike entirely
  - Water/Ice elemental damage is devastating (1.4x counter)
  - Healing received is reduced by Pyre Gauge (you WANT to stay low)
  - Ember Form has a hard timer -- if you don't kill, you die for real
  - Relatively predictable playstyle (enemies know you get stronger low)

PYRE GAUGE:
  - Inversely linked to HP percentage.
  - At 100% HP: 0% Pyre (no bonus)
  - At 50% HP: 50% Pyre (moderate fire bonuses)
  - At 25% HP: 75% Pyre (major fire bonuses)
  - At 10% HP: 100% Pyre (maximum power)
  - Bonuses per Pyre percentage: +0.5% Fire damage per 1% Pyre,
    +0.2% movement speed per 1% Pyre, fire particle aura intensity scales.
  - At 100% Pyre: all attacks deal bonus fire damage equal to 30% of your
    Magic Damage.

EVOLUTION PROGRESSION:

  UNAWAKENED (1-9): Stat buffs. Passive: "Warm Blood" -- your HP regen is
    slightly faster when below 50% HP (+50% health regen effectiveness).

  AWAKENED (10-24):
    - "Ignition" (Passive) -- Pyre Gauge system activates. Fire particles
      emanate from you proportional to your Pyre level.
    - "Cinder Dash" (Active, 20 mana, 6s CD) -- Dash forward 6 blocks,
      leaving a fire trail that damages enemies for 3 seconds. Dash distance
      increases by 1 block per 25% Pyre.
    - "Sear" (Active, 25 mana, 4s CD) -- Point-blank fire blast (3-block
      range). Damage scales with Pyre: at 0% Pyre, deals base magic damage.
      At 100% Pyre, deals 3x base magic damage.
    - "Flare Shield" (Passive) -- When hit by a melee attack while Pyre is
      above 50%, the attacker takes fire damage equal to 5% of your Magic
      Damage. Visual: brief flame burst on hit.

  ASCENDED (25-39):
    - "Ember Form" activates. When you would die (HP reaches 0), instead
      enter Ember Form for 6 seconds. In Ember Form:
        * You have a separate HP bar (30% of your max HP).
        * You deal continuous AoE fire damage (5-block radius).
        * You move 30% faster.
        * If you kill an enemy during Ember Form, you are restored to 20%
          HP and exit Ember Form alive. Otherwise, you die when it ends.
        * 120-second cooldown once triggered.
    - "Pyroclasm" (Active, 60 mana, 20s CD) -- Launch a slow-moving fireball
      (15-block range). On impact, creates a lava pool (5-block radius) that
      persists for 5 seconds, dealing fire DoT to enemies inside. Damage
      scales with Pyre.
    - "Cauterize" (Active, 40 mana, 15s CD) -- Burn your own wounds shut.
      Spend 10% of your current HP to remove all debuffs and gain a brief
      fire shield (absorbs next hit up to 15% of your max HP).
    - "Inferno Wake" (Passive) -- While in Ember Form, enemies you damage
      are set on fire for 5 seconds. The fire spreads to nearby enemies
      within 2 blocks.
    - ULTIMATE: "Supernova" (Active, 100 mana, requires 80%+ Pyre, 60s CD) --
      Detonate your Pyre Gauge. Massive 12-block radius fire explosion.
      Damage equals (Pyre% * magicDamage * 3). After detonation, Pyre resets
      to 0% and you are healed to 50% HP. The explosion leaves a burning
      field for 8 seconds.

  TRANSCENDED (40-50):
    - "Phoenix Aspect" (Passive) -- Ember Form now lasts 10 seconds and
      restores you to 40% HP on kill (up from 20%). Additionally, while in
      Ember Form, your Magic Damage is doubled.
    - "Heat Death" (Passive) -- At 100% Pyre, enemies within 5 blocks have
      their Fire Resistance negated and take 20% MORE fire damage from all
      sources (not just you).
    - "Smoldering Resolve" (Passive) -- While below 25% HP, you take 25%
      less damage from all sources. (Synergizes with wanting to stay low HP.)
    - PINNACLE: "Immolation" (Active, 250 mana, 180s CD) -- Set yourself on
      fire for 20 seconds. During Immolation, your Pyre is permanently at
      100%, you cannot be healed by external sources, you lose 2% max HP per
      second, but ALL your fire abilities deal 4x damage and have no cooldown
      (only mana cost). If you survive the full 20 seconds, you are healed
      to full HP.

  SKILL TREE BRANCHES:
    A: "Inferno" -- Pure fire damage, more Pyre scaling, bigger AoE
    B: "Phoenix" -- Ember Form enhancements, self-healing, survival
    C: "Wildfire" -- DoT focus, fire spread mechanics, area denial with
       burning fields

------------------------------------------------------------------------
7.4 HOLLOWSEER (Phantom Oracle / Spectral Controller)
------------------------------------------------------------------------

CORE FANTASY: "See beyond the veil. Command echoes of the dead, glimpse the
future, and haunt your enemies with phantoms they cannot escape."

CORE MECHANIC: SPECTRAL ECHOES -- ghostly afterimages that mirror actions.
When you attack, your echo attacks a moment later. When you dodge, your echo
appears where you were. Echoes can be commanded independently, creating a
"shadow clone" style of play where your echo is a semi-autonomous ally.

ROLE: Trickster / Sustained DPS
DIFFICULTY: High (managing yourself and your echo simultaneously)

STAT SCALING:
  Primary: Magic Power, Cooldown Reduction, Speed
  Secondary: Mana, Mana Regen, Critical Chance
  Per-level gains:
    +3 Magic Damage per level, +1 CDR every 2 levels, +3 Mana per level

STRENGTHS:
  - Effectively doubles your presence in combat (you + echo)
  - Echoes are hard to distinguish from the real you (mind games)
  - Excellent at dodging and outmaneuvering
  - Future-sight abilities provide information advantage
  - Very high DPS when both you and your echo are attacking

WEAKNESSES:
  - Echo takes damage like you do (AoE hits both)
  - If the echo dies, you lose significant power until it refreshes
  - Squishy -- low base HP and Armor
  - Mana drain disables your echo (it costs mana to maintain)
  - AoE abilities that can't miss are the hard counter
  - Limited utility in group play compared to other Bindings

EVOLUTION PROGRESSION:

  UNAWAKENED (1-9): Stat buffs. Passive: "Phantom Sense" -- you occasionally
    see ghostly afterimages of players who were recently in your area
    (flavor, shows where players stood 5 seconds ago).

  AWAKENED (10-24):
    - "Summon Echo" (Active, 40 mana, 20s CD) -- Summon your Spectral Echo.
      The Echo looks like a translucent version of you and follows you at a
      3-block offset. It mimics your attacks 0.5 seconds after you make them
      at 40% of your damage. Echo lasts until killed or dismissed. Costs 2
      mana per second to maintain.
    - "Swap" (Active, 15 mana, 6s CD) -- Instantly swap positions with your
      Echo. Both you and the echo gain a 1-second intangibility window during
      the swap.
    - "Phantom Strike" (Active, 30 mana, 8s CD) -- Command your Echo to
      dash through an enemy, dealing magic damage and applying Phantom Mark
      (marked enemies take 10% more damage from you for 5 seconds).
    - "Fading" (Passive) -- When you take damage, there is a 15% chance to
      leave an Echo in your place and teleport 4 blocks backward. The Echo
      persists for 2 seconds and can be attacked (wasting enemy cooldowns).

  ASCENDED (25-39):
    - Echo now deals 60% of your damage and can use abilities independently.
    - "Split" (Active, 60 mana, 25s CD) -- Create a SECOND Echo for 15
      seconds. During Split, you have two Echoes that can each attack
      different targets. You appear as three identical figures to enemies.
    - "Foresight" (Active, 50 mana, 30s CD) -- See 3 seconds into the
      future. For the next 3 seconds, you see ghostly projections of where
      enemies WILL move and attack. Additionally, you dodge the first attack
      that would hit you during Foresight.
    - "Haunt" (Active, 40 mana, 15s CD) -- Your Echo latches onto an enemy
      for 8 seconds. During Haunt, the enemy hears whisper sounds, sees
      flickering particles, and takes magic DoT. If the enemy attacks your
      Echo while it's haunting them, the Echo detonates for burst damage.
    - ULTIMATE: "Phantom Convergence" (Active, 100 mana, 50s CD) -- ALL
      Echoes converge on a single target simultaneously. Each Echo strikes
      for 150% of your Magic Damage. After convergence, Echoes are consumed
      and respawn after 10 seconds.

  TRANSCENDED (40-50):
    - "Phantom Army" (Passive) -- You can maintain up to 3 Echoes permanently.
      Each additional Echo costs +3 mana per second to maintain.
    - "Death Echo" (Passive) -- When an enemy dies near you, their death
      creates a temporary Echo that fights for you for 10 seconds. The death
      Echo uses the defeated enemy's base stats at 30% power.
    - "Future Self" (Active, 80 mana, 90s CD) -- Place a temporal marker. For
      the next 10 seconds, all damage you take and mana you spend is recorded.
      At the end (or when you reactivate), you revert to the state you were
      in when you placed the marker. (Time rewind for yourself only.)
    - PINNACLE: "Schism" (Active, 250 mana, 120s CD) -- Split into 5
      identical copies (you + 4 Echoes). For 15 seconds, ALL copies deal
      100% of your damage (not reduced). Enemies cannot distinguish the real
      you. If the real you is hit, you swap with a random Echo. When Schism
      ends, all Echoes explode for AoE magic damage.

  SKILL TREE BRANCHES:
    A: "Specter" -- Echo combat power (damage, attack speed, abilities)
    B: "Oracle" -- Future-sight abilities (longer Foresight, predictive dodge)
    C: "Phantom" -- Stealth and deception (Echo decoys, invisibility, confusion)

------------------------------------------------------------------------
7.5 DUSKWARDEN (Shadow Sentinel / Darkness Manipulator)
------------------------------------------------------------------------

CORE FANTASY: "Command the shadows themselves. Darken the battlefield, move
unseen, and strike from angles your enemies didn't know existed."

CORE MECHANIC: SHADOW ZONES -- areas of magical darkness that you create and
control. While inside your own Shadow Zones, you gain massive stat boosts,
can see perfectly, and gain access to shadow-step abilities. Enemies inside
your Shadow Zones are blinded, slowed, and vulnerable. You can "meld" with
shadows to become invisible and move through them at enhanced speed.

ROLE: Assassin / Ambush Specialist
DIFFICULTY: Medium (straightforward combat loop but high skill ceiling for
zone placement)

STAT SCALING:
  Primary: Physical Damage, Speed, Critical Chance
  Secondary: Cooldown Reduction, Mana, Magic Damage
  Per-level gains:
    +3 Physical Damage per level, +0.005 speed per level, +0.01 Crit Chance
    per level (up to max from gear/levels)

STRENGTHS:
  - Devastating ambush damage from shadow meld
  - Shadow Zones give you a massive home-field advantage
  - Excellent at picking off isolated targets
  - Very high mobility within shadows
  - Strong synergy with Shadow element enchantments

WEAKNESSES:
  - Light-based abilities and enchantments directly counter you
    (Light > Shadow in elemental cycle, 1.4x damage + disperses shadows)
  - Useless in well-lit, open areas without setup
  - Low sustained damage outside of Shadow Zones
  - Shadow Zones are visible (enemies can just... leave)
  - Squishy -- assassination relies on killing before being hit back
  - Group fights diminish effectiveness (hard to isolate targets)

EVOLUTION PROGRESSION:

  UNAWAKENED (1-9): Stat buffs. Passive: "Night Vision" -- you can see in
    darkness as if it were daylight. (Simple but useful in Minecraft caves.)

  AWAKENED (10-24):
    - "Shadow Pool" (Active, 30 mana, 15s CD) -- Create a circular shadow
      zone at your location (5-block radius, lasts 20 seconds). While inside
      your Shadow Pool, you gain: +20% Physical Damage, +15% Speed, +10%
      Crit Chance. Enemies inside are Blinded (reduced render distance in
      Minecraft, achieved via darkness effect) and Slowed by 15%.
    - "Shadow Step" (Active, 15 mana, 5s CD, only usable in Shadow Zones) --
      Teleport to any point within your current Shadow Zone instantly. Leave
      a shadowy afterimage at your starting position for 2 seconds.
    - "Umbral Blade" (Active, 20 mana, 3s CD) -- Melee-range shadow strike.
      If used from behind an enemy, deals 2.5x damage and applies a Silence
      for 1.5 seconds (prevents ability use). If used from the front, deals
      normal damage.
    - "Shadow Meld" (Active, 30 mana, 12s CD, only usable in Shadow Zones) --
      Become invisible for 5 seconds. Moving does not break invisibility
      while in a Shadow Zone. First attack from meld deals 50% bonus damage.

  ASCENDED (25-39):
    - Shadow Pools become larger (8-block radius) and stronger.
    - "Creeping Dark" (Active, 50 mana, 20s CD) -- Your Shadow Pool begins
      expanding over 5 seconds, growing from 8 to 15-block radius. While
      Creeping Dark is active, enemies in the expanding zone are periodically
      hit by shadow tendrils (magic damage every 2 seconds).
    - "Duskfall" (Active, 40 mana, 10s CD) -- Leap into the air and slam
      down, creating a new Shadow Pool at the landing location and dealing
      AoE physical damage. If you land inside an existing Shadow Pool, the
      two pools merge.
    - "Shadow Link" (Passive) -- If two Shadow Pools overlap, you can
      Shadow Step between them (teleport between pools, not just within one).
    - "Phantom Knife" (Active, 25 mana, 6s CD) -- Throw a shadow dagger
      (10-block range). On hit, deals physical damage and applies "Marked
      for Death" -- the target takes 20% more damage from your next attack.
    - ULTIMATE: "Eclipse" (Active, 120 mana, 60s CD) -- The sky darkens in a
      30-block radius around you for 10 seconds (darkness effect for all
      players in range). ALL terrain in the radius becomes a Shadow Zone for
      you. You gain permanent Shadow Meld and +50% damage for the duration.

  TRANSCENDED (40-50):
    - "Living Shadow" (Passive) -- You passively generate a small Shadow Zone
      (3-block radius) wherever you stand. This mini-zone gives you the base
      Shadow Pool bonuses at all times.
    - "Void Cloak" (Active, 60 mana, 30s CD) -- Wrap yourself in pure shadow.
      For 6 seconds, you are immune to the first 3 instances of damage. Each
      blocked hit creates a shadow explosion at the attacker's location.
    - "Ambush Mastery" (Passive) -- Attacks from Shadow Meld now deal 100%
      bonus damage (up from 50%). Additionally, kills from meld extend its
      duration by 3 seconds.
    - PINNACLE: "Event Horizon" (Active, 250 mana, 150s CD) -- Create a
      massive shadow sphere (20-block radius) that is ABSOLUTE DARKNESS.
      Inside: you have permanent meld, +100% damage, +50% speed. Enemies
      inside cannot see ANYTHING (complete blindness), take shadow DoT, and
      cannot use teleportation/dash abilities. Lasts 12 seconds. Light-based
      abilities can pierce the darkness (intentional counter).

  SKILL TREE BRANCHES:
    A: "Assassin" -- Burst damage from stealth, Umbral Blade upgrades,
       one-shot potential on isolated targets
    B: "Shadow Lord" -- Shadow Zone size and duration, zone stacking,
       persistent zones, Eclipse upgrades
    C: "Nightstalker" -- Mobility, Shadow Step charges, Shadow Meld
       duration, out-of-zone utility

------------------------------------------------------------------------
7.6 TIDECALLER (Ocean Shaper / Fluid Combatant)
------------------------------------------------------------------------

CORE FANTASY: "Command the tides. Crash waves over your enemies, pull them
into currents, and flow around their attacks like water itself."

CORE MECHANIC: A TIDE SYSTEM with two states -- HIGH TIDE and LOW TIDE -- that
cycle every 15 seconds (or can be manually toggled). Each state changes which
abilities are available and which stat bonuses you receive. HIGH TIDE is
offensive (crashing waves, damage), LOW TIDE is defensive/utility (healing
currents, mobility). Mastering the rhythm of tide shifts is the core skill.

ROLE: Adaptive Fighter (switches between offense and defense rhythmically)
DIFFICULTY: Medium (tide rhythm is intuitive but optimizing transitions is deep)

STAT SCALING:
  Primary: Magic Power, Mana, Health
  Secondary: Mana Regen, Armor, Speed
  Per-level gains:
    +3 Magic Damage per level, +4 Mana per level, +3 Health per level

STRENGTHS:
  - Extremely adaptable (offense OR defense at any moment)
  - Strong self-healing during Low Tide
  - Devastating AoE during High Tide
  - Water synergies counter Fire-based enemies
  - Fluid combat style is hard to predict

WEAKNESSES:
  - Cannot access full power at all times (tide-locked abilities)
  - Lightning damage is devastating (Water < Lightning in element cycle)
  - If caught in the wrong tide state, you're at a disadvantage
  - Moderate damage ceiling (jack-of-all-trades, master of none)
  - Tide cycling is on a timer -- enemies can play around it
  - Vulnerable during tide transition (0.5s animation lock)

TIDE STATE EFFECTS:
  HIGH TIDE (Offensive):
    +25% Magic Damage, +15% Attack Speed, -10% damage taken
    Water particles surge outward from you
    Offensive abilities available, defensive abilities locked

  LOW TIDE (Defensive):
    +5% Health Regen per second, +20% Speed, +20% Armor
    Water particles flow inward toward you
    Defensive/utility abilities available, offensive abilities locked

  SOME abilities are TIDE-NEUTRAL (usable in either state).

EVOLUTION PROGRESSION:

  UNAWAKENED (1-9): Stat buffs. Passive: "Water Breathing" -- infinite
    underwater breath and +50% swim speed. (Useful in Minecraft ocean content.)

  AWAKENED (10-24):
    - "Tide Shift" (Active, 15 mana, 2s CD) -- Manually toggle between High
      and Low Tide. Has a 0.5-second transition animation.
    - HIGH TIDE: "Crashing Wave" (Active, 30 mana, 6s CD) -- Send a wave
      forward (8-block range, 3-block width). Enemies hit take magic damage
      and are knocked back 3 blocks. The wave leaves a wet trail that Slows
      enemies for 2 seconds.
    - LOW TIDE: "Healing Current" (Active, 35 mana, 10s CD) -- Create a
      swirling water current around you (4-block radius) for 5 seconds. You
      and allies inside heal 5% max HP per second.
    - NEUTRAL: "Undertow" (Active, 20 mana, 8s CD) -- Pull a target enemy 4
      blocks toward you. If in High Tide, the pull also deals damage. If in
      Low Tide, the pull also slows them.

  ASCENDED (25-39):
    - HIGH TIDE: "Tsunami" (Active, 80 mana, 25s CD) -- Massive wave in a
      line (15-block range, 5-block width). Enemies hit take high magic
      damage, are knocked back 6 blocks, and are Drenched (take 20% more
      magic damage for 5 seconds).
    - LOW TIDE: "Riptide" (Active, 40 mana, 12s CD) -- Dash 10 blocks in
      any direction. Enemies in your path are pushed aside. You leave a
      water trail that heals allies who walk through it.
    - HIGH TIDE: "Whirlpool" (Active, 60 mana, 20s CD) -- Create a whirlpool
      at a target location (8-block range). 5-block radius. Enemies inside
      are pulled toward the center and take continuous magic damage. Lasts
      6 seconds.
    - LOW TIDE: "Waterspout Shield" (Active, 50 mana, 15s CD) -- Surround
      yourself with a spinning water barrier for 6 seconds. Absorbs up to
      (magicDamage * 2) damage. When the shield breaks or expires, it bursts
      outward dealing the absorbed amount as magic damage.
    - NEUTRAL: "Tidal Flow" (Passive) -- Switching tides generates a burst
      effect: High-to-Low creates a small healing pulse. Low-to-High creates
      a small damage pulse. Encourages frequent switching.
    - ULTIMATE (HIGH TIDE ONLY): "Maelstrom" (Active, 120 mana, 60s CD) --
      Summon a massive ocean vortex (12-block radius) for 10 seconds. The
      vortex pulls enemies toward the center, deals continuous damage, and
      floods the area with water blocks (actual water, temporary). You can
      freely move through the water at enhanced speed.

  TRANSCENDED (40-50):
    - "Dual Tide" (Passive) -- You can now benefit from BOTH tide states
      simultaneously for 5 seconds after each manual tide shift. This removes
      the "wrong state" weakness temporarily.
    - "Abyssal Pressure" (HIGH TIDE, Active, 80 mana, 30s CD) -- Crush a
      target enemy with immense water pressure. Deals magic damage and
      reduces their speed by 50% for 4 seconds. If they are already Drenched,
      they are also Silenced.
    - "Spring" (LOW TIDE, Active, 60 mana, 30s CD) -- Create a healing spring
      at a location. The spring heals all allies in a 5-block radius for 3%
      max HP per second for 15 seconds. The spring persists even when you
      switch tides.
    - PINNACLE: "Leviathan's Wake" (NEUTRAL, Active, 250 mana, 150s CD) --
      Call upon the Leviathan. For 20 seconds, you merge with a massive
      spectral sea creature. Size increases by 200%. ALL tide abilities are
      available regardless of current tide state. Abilities cost 50% less
      mana. You deal AoE water damage to all enemies within 8 blocks
      passively. When Leviathan's Wake ends, a final tidal wave crashes
      outward (20-block range) dealing massive damage.

  SKILL TREE BRANCHES:
    A: "Tempest" -- High Tide enhancements, more damage, bigger waves
    B: "Wellspring" -- Low Tide enhancements, more healing, better utility
    C: "Current" -- Tide switching speed, Dual Tide duration, bonus effects
       on tide transitions


================================================================================
SECTION 8: INTER-BINDING INTERACTIONS (Counters, Synergies, Group Roles)
================================================================================

A healthy meta requires that no Binding dominates all scenarios. This section
maps out how Bindings interact in both PvP and PvE group content.

8.1 COUNTER CHART (Row beats Column)
--------------------------------------

                Beast  Spire  Rift   Iron   Thread Ash    Hollow Dusk   Tide
  Beastwright   --     WEAK   EVEN   STRONG EVEN   WEAK   EVEN   STRONG EVEN
  Spireward     STRONG --     WEAK   EVEN   STRONG EVEN   WEAK   STRONG EVEN
  Riftmaw       EVEN   STRONG --     WEAK   EVEN   EVEN   EVEN   EVEN   STRONG
  Ironveil      WEAK   EVEN   STRONG --     WEAK   STRONG EVEN   WEAK   EVEN
  Threadweaver  EVEN   WEAK   EVEN   STRONG --     EVEN   WEAK   EVEN   STRONG
  Ashborn       STRONG EVEN   EVEN   WEAK   EVEN   --     STRONG WEAK   WEAK
  Hollowseer    EVEN   STRONG EVEN   EVEN   STRONG WEAK   --     EVEN   EVEN
  Duskwarden    WEAK   WEAK   EVEN   STRONG EVEN   STRONG EVEN   --     EVEN
  Tidecaller    EVEN   EVEN   WEAK   EVEN   WEAK   STRONG EVEN   EVEN   --

KEY MATCHUP REASONING:
  - Spireward beats Beastwright: AoE zones destroy clustered summons.
  - Riftmaw beats Spireward: Absorbs zone damage and releases it back.
  - Ironveil beats Riftmaw: Riftmaw needs burst; Ironveil's sustained
    tankiness outlasts void storage.
  - Duskwarden beats Ironveil: Stealth attacks bypass Ironveil's slow,
    reactive playstyle.
  - Ashborn beats Beastwright: Summons feed Pyre Gauge (each summon is a
    target that deals damage, raising Ashborn's power).
  - Tidecaller beats Ashborn: Water counters fire elementally, and healing
    currents sustain through Ashborn's damage.
  - Spireward beats Duskwarden: Zones reveal shadows and Light-aligned Spire
    abilities disperse Shadow Pools.
  - Threadweaver beats Ironveil: Links bypass armor (magic damage threads),
    and forced movement counters Ironveil's desire to stand and fight.
  - Hollowseer beats Spireward: Echoes can attack the Spire from multiple
    angles simultaneously while the real Hollowseer stays safe.

8.2 GROUP ROLE COMPOSITION
----------------------------
  Ideal 5-player group composition:
    TANK: Ironveil (frontline, absorbs damage, generates Temper)
    DPS: Ashborn or Hollowseer (sustained or burst damage)
    CONTROLLER: Spireward (zone control, area denial, buffs)
    SUPPORT: Threadweaver (healing threads, damage distribution, utility)
    FLEX: Beastwright / Riftmaw / Tidecaller / Duskwarden (fill gaps)

  Every Binding should be VIABLE solo and in groups, but some shine more in
  group content:
    Group Specialists: Threadweaver (exponentially better with more allies),
      Spireward (zone buffs benefit everyone)
    Solo Specialists: Duskwarden (assassination relies on isolation),
      Ashborn (low-HP playstyle is risky with team expectations)

8.3 ALLY SYNERGIES
--------------------
  Beastwright + Spireward: Summons fight inside Spire zones, gaining zone
    buffs. The Spire protects the Beastwright while summons deal damage.

  Riftmaw + Ironveil: Ironveil tanks for the Riftmaw, allowing them to
    safely absorb damage and charge their Void Meter for a big release.

  Threadweaver + anyone: Threads amplify every other Binding's effectiveness.
    The best support regardless of team composition.

  Ashborn + Tidecaller: Seems contradictory (water vs fire), but in practice,
    Tidecaller's Low Tide healing keeps the Ashborn alive at low HP longer,
    extending their power spike.

  Duskwarden + Hollowseer: Double trickery. Echoes + Shadows create chaos.
    Enemies cannot determine which of the many figures is the real threat.

  Spireward + Tidecaller: Spire zones + Tidal zones = enormous area control.
    The battlefield becomes a maze of buff/debuff zones.


================================================================================
SECTION 9: EVOLUTION REQUIREMENTS BEYOND LEVELS
================================================================================

Reaching the level threshold (10, 25, 40) should NOT automatically grant
an evolution. Players must complete an EVOLUTION QUEST -- a significant,
memorable challenge that tests their mastery of the Binding's core mechanic.

9.1 EVOLUTION QUEST FRAMEWORK
-------------------------------

  AWAKENING QUEST (Level 10):
    Difficulty: Moderate. Should be completable solo.
    Purpose: Prove you understand your Binding's core mechanic.
    Time: 15-30 minutes.

  ASCENSION QUEST (Level 25):
    Difficulty: Hard. Can be done solo or with a partner.
    Purpose: Demonstrate mastery under pressure.
    Time: 30-60 minutes.
    Material cost: Requires gathering specific items tied to your Binding.

  TRANSCENDENCE QUEST (Level 40):
    Difficulty: Very Hard. Recommended group content (3-5 players).
    Purpose: Ultimate test. Boss fight + mechanical challenge.
    Time: 45-90 minutes.
    Material cost: Rare materials + Essence currency investment.
    Requirement: Must have killed specific bosses in the overworld.

9.2 BINDING-SPECIFIC QUEST IDEAS
-----------------------------------

  BEASTWRIGHT:
    Awakening: Travel to three biomes and bond with a creature in each.
      Bond process: weaken the creature to low HP without killing it, then
      use a special Bonding item.
    Ascension: Enter a beast arena and survive 10 waves using ONLY your
      summons (you cannot deal damage directly). Tests summon management.
    Transcendence: Face the "Alpha of Alphas" boss -- a legendary beast that
      can only be defeated by correctly commanding your summons to counter its
      changing attack patterns.

  SPIREWARD:
    Awakening: Defend a location from waves of enemies for 5 minutes using
      only your Spire and basic aura. The Spire must survive.
    Ascension: Navigate a dungeon where you must place Spires to create
      safe zones in environmental hazards (lava, poison gas, darkness).
    Transcendence: Face a "Siege Boss" that specifically tries to destroy
      your Spires. You must maintain zone control while the boss uses anti-
      Spire mechanics (AoE, repositioning, Spire-targeting minions).

  RIFTMAW:
    Awakening: Enter a gauntlet where projectiles are fired at you from all
      directions. Absorb a target amount of damage within the time limit
      and release it at a target dummy.
    Ascension: Complete a portal maze -- use Portal Pairs to navigate a
      labyrinth while absorbing environmental damage to charge keys.
    Transcendence: Face a "Mirror Boss" that reflects your own released
      damage back at you. You must absorb your own reflected damage and
      create a chain of absorb-release cycles while the boss is vulnerable.

  IRONVEIL:
    Awakening: Survive an onslaught for 3 minutes without your HP dropping
      below 20%. Temper management test.
    Ascension: Protect 3 NPC villagers from raiders for 10 waves. You are
      the only defender.
    Transcendence: Face a "Siege Engine" boss that deals escalating damage.
      You must manage Temper perfectly -- spending it on offense to kill
      before you Overheat, or on defense to survive.

  THREADWEAVER:
    Awakening: Thread together 5 scattered NPC allies and bring them all to
      a destination alive. Enemies attack en route.
    Ascension: Participate in a "Trial of Connections" -- puzzles that require
      using different thread types to redirect damage, share buffs, and
      manipulate enemy movement.
    Transcendence: Face a boss that periodically separates your group into
      isolated arenas. You must maintain threads across barriers and
      coordinate team survival remotely.

  ASHBORN:
    Awakening: Survive a fire trial -- cross a field of escalating fire
      hazards. Your Pyre Gauge must be managed to avoid dying while using
      fire abilities to clear obstacles.
    Ascension: Defeat an ice-themed mini-boss while at 25% HP or below for
      at least 60% of the fight. Tests low-HP combat skill.
    Transcendence: Face the "Frost Tyrant" -- a boss immune to fire damage
      UNLESS your Pyre is above 80%. You must stay near death to deal damage,
      while the boss tries to heal you (yes, the boss heals you to weaken
      your Pyre).

  HOLLOWSEER:
    Awakening: Navigate an illusion maze using only your Echo to scout ahead.
    Ascension: Defeat a boss that can only be damaged by your Echoes, not by
      you directly. Tests Echo management.
    Transcendence: Face a "Phantom King" that also uses Echoes. You must
      identify and destroy the real Phantom King among dozens of copies,
      while it tries to destroy the real you among your copies.

  DUSKWARDEN:
    Awakening: Assassinate 5 targets in a guarded compound without being
      detected. Shadow Zones and Shadow Meld are your tools.
    Ascension: Survive a "Lightfall" arena where light beams sweep the
      battlefield, destroying Shadow Zones. You must create and abandon zones
      constantly while dealing damage to targets.
    Transcendence: Face the "Radiant Arbiter" -- a Light-element boss that
      is your natural counter. The arena periodically goes fully dark
      (advantage) then fully bright (disadvantage). Mastering the rhythm wins.

  TIDECALLER:
    Awakening: Navigate a series of water-themed challenges using Tide Shifts
      (High Tide to break through obstacles, Low Tide to heal through hazards).
    Ascension: Defeat a boss while manually managing Tide Shifts -- the boss
      changes weakness based on your tide state (only takes damage during your
      High Tide, only takes debuffs during Low Tide).
    Transcendence: Face the "Leviathan's Maw" -- an ocean boss fight where
      the entire arena floods periodically. You must use tides to keep allies
      alive, deal damage, and manage water levels.


================================================================================
SECTION 10: ELEMENTAL SYSTEM INTEGRATION
================================================================================

Each Binding has a NATURAL ELEMENTAL AFFINITY that affects how their abilities
interact with the 8-element system. This does NOT lock them to one element,
but provides bonuses and flavor.

10.1 BINDING ELEMENTAL AFFINITIES
------------------------------------
  Beastwright:  Nature (creatures, bonds, growth)
  Spireward:    Earth + Lightning hybrid (structures, energy, control)
  Riftmaw:      Shadow (void, darkness, absorption)
  Ironveil:     Earth (metal, durability, terrain)
  Threadweaver: Light (fate, connections, cosmic threads)
  Ashborn:      Fire (obviously)
  Hollowseer:   Shadow + Light hybrid (spectral, between realms)
  Duskwarden:   Shadow (darkness, stealth)
  Tidecaller:   Water (obviously)

10.2 ELEMENTAL ABILITY MODIFIERS
-----------------------------------
  When a Binding uses an ability, the ability's damage type is based on their
  elemental affinity. This means:
    - Ashborn abilities deal Fire damage -> 1.4x vs Nature, 0.6x vs Light
    - Tidecaller abilities deal Water damage -> 1.4x vs Air, 0.6x vs Lightning
    - Duskwarden abilities deal Shadow damage -> 1.4x vs Light, 0.6x vs Air

  Skill tree nodes can allow players to INFUSE their abilities with different
  elements (at a cost). For example:
    - A Beastwright could infuse summons with Fire affinity, making them
      deal Fire damage instead of Nature damage.
    - A Spireward could change their aura rings to Water element, countering
      Air-based enemies instead of the default.

10.3 HYBRID ELEMENT UNLOCKS
------------------------------
  At Ascended evolution or above, players can unlock hybrid elements through
  their skill tree:
    - Ashborn + Shadow skill tree path = Ash hybrid (Fire + Shadow)
    - Tidecaller + Air skill tree path = Ice hybrid (Water + Air)
    - Spireward + Lightning focus = Radiance hybrid (Light + Lightning)
    - Duskwarden + Earth focus = Decay hybrid (Earth + Shadow)

  Hybrid elements unlock special combo abilities that combine both element
  types.


================================================================================
SECTION 11: VISUAL IDENTITY & PARTICLE DESIGN LANGUAGE
================================================================================

Each Binding should be immediately recognizable by its particle effects, sounds,
and color palette. Players should be able to identify an enemy's Binding from
across the battlefield.

11.1 VISUAL SIGNATURE PER BINDING
------------------------------------

  BEASTWRIGHT:
    Colors: Forest green, amber, earthy brown
    Particles: Leaf particles, animal footprint dust clouds, amber sparks
      when commanding
    Sounds: Animal growls, nature ambient sounds, horn calls for commands
    Idle effect: Faint paw-print particles appear around the summoner's feet
    Evolution glow: Green -> Gold-green -> Radiant amber

  SPIREWARD:
    Colors: Deep blue, silver, electric white
    Particles: Crystalline fragments, energy rings emanating from Spire,
      rune circles on the ground marking zone boundaries
    Sounds: Crystal hum (low for outer ring, high for inner), energy crackle,
      deep bass drum for Spire Pulse
    Idle effect: Faint geometric patterns float around the player
    Evolution glow: Blue -> Silver-blue -> Blinding white

  RIFTMAW:
    Colors: Dark purple, void black, violet-white (when charged)
    Particles: Ender particles (vanilla), custom void tears (small black
      rectangles), purple dust spiral around player as Void Meter fills
    Sounds: Enderman teleport sounds, reverse audio effects, bass drops for
      Void Release
    Idle effect: Reality "glitches" -- small visual distortions near player
    Evolution glow: Purple -> Deep violet -> White-hot void cracks

  IRONVEIL:
    Colors: Gunmetal gray, rust orange, molten red (during Overheat)
    Particles: Metal sparks, anvil impact effects, iron filings swirling,
      lava drips during Overheat
    Sounds: Metal clanking, anvil strikes, heavy footstep impacts, forge
      bellows for Overheat
    Idle effect: Metallic sheen on player's armor, sparks when moving
    Evolution glow: Iron gray -> Glowing orange -> Molten white-red

  THREADWEAVER:
    Colors: Gold, silver, iridescent shimmer
    Particles: Thin glowing lines (the threads themselves), stardust at
      thread connection points, weaving animation on cast
    Sounds: String instrument plucks, harp notes, cloth tearing for Sever
    Idle effect: Faint golden threads drift in the air around the player
    Evolution glow: Pale gold -> Brilliant gold -> Prismatic/rainbow

  ASHBORN:
    Colors: Deep red, charcoal black, white-hot (at max Pyre)
    Particles: Ember particles (vanilla), flame particles scaling with Pyre,
      soul fire for Ember Form, lava cracks on ground at high Pyre
    Sounds: Crackling fire, roaring inferno (louder at high Pyre), phoenix
      screech for Ember Form
    Idle effect: Wisps of smoke rise from the player at all times
    Evolution glow: Smoldering red -> Blazing orange -> Supernova white

  HOLLOWSEER:
    Colors: Translucent blue-white, ghostly cyan, phantom purple
    Particles: Ghost particles, translucent afterimages, flickering
      silhouettes, crystal-ball shimmer for Foresight
    Sounds: Whispers, ethereal echoes, glass chime for Swap, phantom
      wail for convergence
    Idle effect: A very faint translucent double appears and disappears
    Evolution glow: Pale blue -> Ethereal cyan -> Blindingly bright phantom

  DUSKWARDEN:
    Colors: Pitch black, dark purple, crimson accents
    Particles: Darkness effect particles, shadow tendrils, smoke, blood-red
      slash effects for attacks
    Sounds: Muffled ambient sounds in Shadow Zones, dagger unsheathing,
      shadow whoosh for Shadow Step
    Idle effect: Player's shadow on the ground is unnaturally large and moves
      independently (vanilla shadow manipulation via dark particles)
    Evolution glow: Dark purple -> Void black -> Consuming darkness
      (area around player appears slightly dimmer)

  TIDECALLER:
    Colors: Ocean blue, seafoam green, deep navy
    Particles: Water drip particles, bubble particles, wave crest effects,
      swirling water currents
    Sounds: Ocean waves (crashing for High Tide, gentle for Low Tide), water
      splash, whale song for Leviathan's Wake
    Idle effect: Small water puddle particles appear at the player's feet
    Evolution glow: Sea blue -> Tidal teal -> Abyssal deep blue


================================================================================
SECTION 12: SKILL TREE DESIGN PHILOSOPHY
================================================================================

Each Binding's skill tree should follow these principles:

12.1 STRUCTURE
---------------
  - 9 columns (matching chest GUI width) x 6 rows
  - Row 1: ROOT NODE (center column, always unlocked) + immediate branches
  - Rows 2-3: Early specialization (BASIC tier tokens)
  - Rows 4-5: Deep specialization (ADVANCED tier tokens)
  - Row 6: Capstone nodes (EXPERT tier tokens, 1 per branch)

  3 branches per Binding, each in its own column group (left, center, right).
  Nodes connect vertically (parent -> child) and occasionally horizontally
  (cross-branch synergy nodes).

12.2 NODE TYPES
-----------------
  STAT NODES: +X to a stat. Simple, always useful. (e.g., "+15 Mana",
    "+5% CDR"). These form the "highway" connecting more interesting nodes.

  ABILITY UPGRADE NODES: Improve an existing ability. (e.g., "Void Absorb
    absorbs 70% instead of 60%", "Shadow Pool radius +2 blocks".)

  NEW ABILITY NODES: Unlock a new ability. Rarer, found at branch junctions.

  PASSIVE NODES: Grant a permanent passive effect. (e.g., "Taking fire
    damage restores 2% mana", "Summons have +10% crit chance".)

  MASTERY NODES: Upgradable nodes (max level 3-5) that scale a specific
    aspect. (e.g., "Pyre Gauge bonus damage: +0.1%/0.2%/0.3%/0.4%/0.5%
    per Pyre%".)

  CAPSTONE NODES: One per branch, row 6, requires EXPERT tokens. These are
    build-defining power spikes that encourage committing to a branch.

12.3 TOKEN ECONOMY
---------------------
  - Players earn 1 Binding Token per Binding level (50 total from levels)
  - Evolution quests grant 3 bonus tokens each (9 total from quests)
  - Special challenges grant 1-2 ADVANCED or EXPERT tier tokens
  - Total budget: ~65-70 tokens, enough to fully fill one branch and
    partially fill a second. Cannot max all three branches -- forces choice.

12.4 EXAMPLE: RIFTMAW SKILL TREE LAYOUT
------------------------------------------

    Col:  1       2       3       4       5       6       7       8       9
  Row 1:                          ROOT
                                  |
  Row 2:          DEVOURER------CORE------DETONATOR-------PHASE WALKER
                    |             |             |              |
  Row 3:  +Void   Absorb%     +Mana     Release%     +Rift Step    Portal
          Cap      Up          +CDR      Up           Charges       Range
           |        |                     |              |            |
  Row 4:  Absorb   Void        Stat     Void Spit     Phase        Portal
          Heal     Hunger+     Nodes    Pierce         Trail        Duration
           |        |                     |              |            |
  Row 5:  No       Auto-       Stat     Critical       Between     Rift
          Decay    Absorb%     Nodes    Mass           Worlds      Network
           |                              |              |
  Row 6:  ENDLESS                      CRITICAL       BETWEEN
          MAW                          MASS           WORLDS
          (Capstone)                   (Capstone)     (Capstone)

  (This is a simplified representation. The actual chest GUI would have icons,
  colors, and connection lines drawn with glass panes.)


================================================================================
SECTION 13: REJECTED CONCEPTS (Archive for Inspiration)
================================================================================

These were proposed during brainstorming but not selected. They are preserved
here because their MECHANICS may be worth incorporating into other Bindings or
as future additions.

13.1 THREADBOUND (original version)
  Core: Visible threads connecting entities. Damage/buffs transfer along threads.
  Why rejected: Evolved into Threadweaver (Section 7.2) with more depth.
  Salvageable: The "pull enemies along connections" mechanic is excellent and
    was kept in Threadweaver.

13.2 GLYPHBOUND (Runic Architect)
  Core: Place glyphs on the ground that combo when near each other.
    Fire + Wind = Explosion. High skill-ceiling trap/combo mage.
  Why not chosen: Overlaps with Spireward's zone control niche. However,
    the COMBO SYSTEM is unique and could be a Spireward skill tree branch
    or a future 10th Binding.
  Salvageable: Glyph combos could be an ENCHANTMENT system feature rather
    than a Binding. Place elemental glyphs as a side mechanic.

13.3 GRAVEBOUND (Death Echo)
  Core: Capture "death echoes" of fallen enemies. Replay echoes as temporary
    spectral allies or use their captured abilities. Power scales with kills.
  Why not chosen: Partially absorbed into Hollowseer's "Death Echo" passive
    at Transcended evolution. The full concept felt too close to Beastwright
    (summoning) but with a darker theme.
  Salvageable: A "kill tracker" mechanic where defeating rare enemies unlocks
    permanent small bonuses could be a universal system, not Binding-specific.

13.4 IRONBOUND (Living Fortress -- original version)
  Core: Absorb damage to grow armor/weapons onto body. Shed iron as projectiles.
  Why not chosen: Evolved into Ironveil (Section 7.1) with the Temper system
    for more depth and a clear risk/reward (Overheat).
  Salvageable: The "shed accumulated iron as projectiles" became Slag Throw.

13.5 DRIFTBOUND (Phase Dancer)
  Core: Drift meter for phasing between dimensions. Partial intangibility,
    enhanced strikes from drift state. Rhythm-based assassin.
  Why not chosen: Overlaps with both Riftmaw (phasing) and Duskwarden
    (assassination). The rhythm aspect was unique but hard to implement in
    Minecraft's tick-based system.
  Salvageable: The "rhythm-based combat" idea could be an interesting mechanic
    for a musical/bardic Binding in the future. The "partial intangibility"
    was incorporated into Hollowseer's Echoes.


================================================================================
SECTION 14: OPEN QUESTIONS & BRAINSTORMING PROMPTS
================================================================================

Use these prompts to guide further brainstorming sessions:

14.1 BINDING DESIGN QUESTIONS
--------------------------------
  1. Should Bindings be permanent or allow respec? If respec, what should it
     cost? (Full reset vs. partial respec of skill tree only?)

  2. Should there be a 10th Binding slot reserved for future content? Or
     should the system launch with exactly 9?

  3. Can a player have different Bindings on different profile slots? (Almost
     certainly yes, but worth confirming.)

  4. Should Binding levels persist through death, or should there be an XP
     loss penalty?

  5. At what profile level should Binding selection become available? Level 1?
     Level 10? After a tutorial quest?

14.2 ABILITY BALANCE QUESTIONS
---------------------------------
  1. What is the target TTK (time-to-kill) in PvP? This determines how much
     burst damage Bindings like Riftmaw and Ashborn can deal.

  2. Should PINNACLE abilities be usable in PvP at all? They are intentionally
     overpowered for PvE -- do they need PvP-specific nerfs?

  3. How should summoned entities (Beastwright kin, Hollowseer echoes) interact
     with other Bindings' AoE? Full damage? Reduced damage?

  4. Should Binding abilities scale with PROFILE level in addition to Binding
     level? (This would reward high-profile-level players regardless of
     Binding level.)

14.3 CONTENT INTEGRATION QUESTIONS
--------------------------------------
  1. How should Bindings interact with the Island system? Can island upgrades
     benefit Binding progression? (e.g., "Beast Pen" island upgrade that
     increases Beastwright roster size.)

  2. Should there be Binding-specific items/equipment? (e.g., a staff that
     only Spirewards can use, or armor that only benefits Ironveil.)

  3. How should Bindings affect gathering skills? Should a Beastwright's
     summons be able to mine/farm/fish?

  4. Should there be Binding-specific cosmetics? (e.g., unique particle trails,
     titles, model attachments based on evolution stage.)

  5. Can Binding quests be repeated for rewards after completion, or are
     they one-time gates?

14.4 FUTURE EXPANSION IDEAS
------------------------------
  1. DUAL BINDINGS: At max level (50), allow players to take a second Binding
     at reduced power (50% effectiveness)? Creates hybrid builds.

  2. BINDING PRESTIGE: After reaching level 50, allow resetting to level 1
     for permanent passive bonuses and a prestige rank.

  3. BINDING RIVALRIES: Lore-based rivalries between Bindings that unlock
     special quest lines and rewards when you defeat your "rival" Binding.

  4. SEASONAL BINDINGS: Limited-time Bindings available during events that
     rotate or become permanent based on popularity.

  5. BINDING ARTIFACTS: Unique legendary items that can only drop for specific
     Bindings. Each artifact has a quest chain to fully unlock its power.

14.5 ADDITIONAL BINDING CONCEPTS TO EXPLORE
----------------------------------------------
  If you need more than 9 Bindings, here are seed ideas:

  - SONGWEAVER (Bardic): Music-based abilities. Play notes/chords for effects.
    Different instruments (flute, drum, lyre) grant different ability kits.
    Rhythm-based combat where timing matters.

  - SANDSHAPER (Desert Architect): Manipulate sand/terrain. Create sand walls,
    quicksand traps, sandstorm AoE. Terrain deformation is the core mechanic.

  - VOIDBORN (Cosmic Entity): Channel star/void energy. Gravity manipulation,
    orbital projectiles that circle you, black hole pulls. Distinct from
    Riftmaw's damage-absorption by focusing on gravity and orbits.

  - BLOODWRIGHT (Hemomancer): Use your own HP as a resource. Blood abilities
    scale with HP spent. The opposite of Ashborn (Ashborn gets stronger at
    low HP passively; Bloodwright actively SPENDS HP for power).

  - CHRONOSEER (Time Mage): Slow/speed zones, rewind short time windows,
    haste/slow buffs. Controversial because time manipulation is hard to
    balance, but incredibly cool if done right.

  - STONEBOUND (Golem Commander): Transform into increasingly powerful golem
    forms. Unlike Ironveil (reactive tanking), Stonebound is about committing
    to a form and playing to its strengths. Each form has different abilities.


================================================================================
                              END OF DOCUMENT
================================================================================

This document is intended to be pasted into a brainstorming session for
expanding and refining the VeilCore Bindings system. All numbers, abilities,
and progression values are DESIGN TARGETS subject to playtesting and balance
iteration. Nothing here is final -- everything is a starting point for
discussion.

Key files in the VeilCore codebase relevant to implementation:
  - PlayerStats.java (stat system and scaling)
  - AbilityManager.java (ability pattern: mana, cooldown, damage)
  - SkillTree.java / SkillTreeNode.java (tree structure)
  - ElementType.java / HybridElement.java (elemental system)
  - PlayerProfile.java (profile storage, binding would be stored here)
  - CustomEntityManager.java (entity spawning for summons)
