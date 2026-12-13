package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class SkillCategory(val label: String) {
    DRIBBLE("DRIBBLE"),
    SHOOT("SHOOT"),
    FLOW("FLOW")
}

enum class SkillId {
    ELASTICO_FEINT,
    ROULETTE_360,
    PHANTOM_STEP,
    SHADOW_MAGNET,
    KNUCKLE_DRIVE,
    GOLDEN_ZONE_CURL,
    ZERO_TRAP_VOLLEY,
    DIRECT_CANNON,
    METAVISION_SCAN,
    PREDATOR_DASH,
    SPATIAL_LOCK,
    EMPEROR_FLOW
}

data class ShopSkill(
    val id: SkillId,
    val name: String,
    val category: SkillCategory,
    val price: Int,
    val shortTag: String,
    val description: String,
    val accentColor: Color
)

data class PlayerInventory(
    val egoCoins: Int = 300,
    val ownedSkillIds: Set<SkillId> = emptySet(),
    val equippedSkillIds: Set<SkillId> = emptySet()
)

object SkillCatalog {
    const val MAX_EQUIPPED = 3

    val all: List<ShopSkill> = listOf(
        // DRIBBLE (4)
        ShopSkill(
            id = SkillId.ELASTICO_FEINT,
            name = "ELASTICO FEINT",
            category = SkillCategory.DRIBBLE,
            price = 250,
            shortTag = "STUN +45%",
            description = "Upgrades your Dribble button with a wide lightning step-over that stuns nearby rivals.",
            accentColor = FlowGold
        ),
        ShopSkill(
            id = SkillId.PHANTOM_STEP,
            name = "PHANTOM STEP",
            category = SkillCategory.DRIBBLE,
            price = 320,
            shortTag = "DRIB CD -25%",
            description = "Cuts Dribble cooldown by 25% and increases feint cut distance past defenders.",
            accentColor = TealCurve
        ),
        ShopSkill(
            id = SkillId.SHADOW_MAGNET,
            name = "SHADOW MAGNET",
            category = SkillCategory.DRIBBLE,
            price = 380,
            shortTag = "STEAL +30%",
            description = "Expands loose-ball control & steal lunge reach by 30% for relentless pressing.",
            accentColor = Color(0xFFC792EA)
        ),
        ShopSkill(
            id = SkillId.ROULETTE_360,
            name = "ROULETTE 360",
            category = SkillCategory.DRIBBLE,
            price = 450,
            shortTag = "ARMOR + SCOOP",
            description = "Grants 0.65s tackle immunity on Dribble and scoops nearby loose balls mid-spin.",
            accentColor = EgoCyan
        ),

        // SHOOT (4)
        ShopSkill(
            id = SkillId.GOLDEN_ZONE_CURL,
            name = "44° GOLDEN CURL",
            category = SkillCategory.SHOOT,
            price = 420,
            shortTag = "CURL +280",
            description = "Adds razor-sharp far-post curve spin to every shot around keepers.",
            accentColor = Color(0xFFFF5370)
        ),
        ShopSkill(
            id = SkillId.KNUCKLE_DRIVE,
            name = "KNUCKLE DRIVE",
            category = SkillCategory.SHOOT,
            price = 500,
            shortTag = "SHOT +18%",
            description = "Adds +18% shot velocity and unpredictable late knuckle swerve on every strike.",
            accentColor = RivalCrimson
        ),
        ShopSkill(
            id = SkillId.ZERO_TRAP_VOLLEY,
            name = "BLACK HOLE VOLLEY",
            category = SkillCategory.SHOOT,
            price = 580,
            shortTag = "VOLLEY +22%",
            description = "Supercharges Direct Shot volleys by +22% speed with wider one-touch reach.",
            accentColor = DirectLime
        ),
        ShopSkill(
            id = SkillId.DIRECT_CANNON,
            name = "HERO CANNON",
            category = SkillCategory.SHOOT,
            price = 650,
            shortTag = "POWER +24%",
            description = "Unleashes a +24% velocity blast on charged shots that knocks aside defenders.",
            accentColor = Color(0xFFFF8C00)
        ),

        // FLOW (4)
        ShopSkill(
            id = SkillId.METAVISION_SCAN,
            name = "METAVISION SCAN",
            category = SkillCategory.FLOW,
            price = 350,
            shortTag = "VOLLEY + FLOW",
            description = "Widens Direct Shot volley reach and boosts Ego Gauge charge speed by 35%.",
            accentColor = DirectLime
        ),
        ShopSkill(
            id = SkillId.PREDATOR_DASH,
            name = "PREDATOR DASH",
            category = SkillCategory.FLOW,
            price = 400,
            shortTag = "DASH CD -30%",
            description = "Cuts Dash cooldown by 30% and extends Steal tackle lunge reach.",
            accentColor = TealCurve
        ),
        ShopSkill(
            id = SkillId.SPATIAL_LOCK,
            name = "SPATIAL LOCK",
            category = SkillCategory.FLOW,
            price = 620,
            shortTag = "SPD +14% CHARGE",
            description = "Boosts sprint speed by +14% and charges your Shot Gauge 25% faster.",
            accentColor = EgoCyan
        ),
        ShopSkill(
            id = SkillId.EMPEROR_FLOW,
            name = "EMPEROR FLOW",
            category = SkillCategory.FLOW,
            price = 700,
            shortTag = "FLOW 11S",
            description = "Extends Flow Awakening to 11 seconds with an extra +10% sprint speed surge.",
            accentColor = FlowGold
        )
    )

    fun byId(id: SkillId): ShopSkill = all.first { it.id == id }

    fun calculateMatchReward(state: MatchState): Int {
        val base = 60
        val winBonus = if (state.blueScore > state.rivalScore) 200 else 0
        val goalBonus = state.blueScore * 75
        val directBonus = state.stats.directShots * 40
        val dribbleBonus = state.stats.dribblesCompleted * 15
        val stealBonus = state.stats.tacklesWon * 20
        val raw = base + winBonus + goalBonus + directBonus + dribbleBonus + stealBonus
        return (raw * state.difficulty.rewardMult).toInt()
    }
}
