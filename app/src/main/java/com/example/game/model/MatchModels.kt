package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class MatchMode(
    val title: String,
    val tag: String,
    val subtitle: String,
    val durationSeconds: Int,
    val targetGoals: Int, // 0 = play full timer
    val alliesCount: Int, // total on pitch including user (excluding GK)
    val rivalsCount: Int  // outfield rivals (excluding GK)
) {
    SELECTION_3V3(
        title = "2ND SELECTION 3V3",
        tag = "TEAM EGO",
        subtitle = "3v3 Egoist Clash. First to 3 goals or 90s win!",
        durationSeconds = 90,
        targetGoals = 3,
        alliesCount = 3,
        rivalsCount = 3
    ),
    GAUNTLET_1V11(
        title = "1V11 BLITZ TRIAL",
        tag = "SOLO EGO",
        subtitle = "No allies. Break through rival waves in 60s!",
        durationSeconds = 60,
        targetGoals = 0,
        alliesCount = 1,
        rivalsCount = 5
    ),
    VOLLEY_DUEL(
        title = "DIRECT VOLLEY 2V2",
        tag = "FLOW X2",
        subtitle = "2v2 Hyper Tempo. Rapid passes & 2x Flow charge!",
        durationSeconds = 60,
        targetGoals = 0,
        alliesCount = 2,
        rivalsCount = 2
    )
}

enum class OpponentDifficulty(
    val label: String,
    val tag: String,
    val speedMult: Float,
    val reactionMult: Float,
    val shotPowerMult: Float,
    val keeperSpeedMult: Float,
    val rewardMult: Float,
    val accentColor: Color
) {
    EASY(
        label = "EASY",
        tag = "ROOKIE",
        speedMult = 0.78f,
        reactionMult = 0.55f,
        shotPowerMult = 0.85f,
        keeperSpeedMult = 0.75f,
        rewardMult = 0.85f,
        accentColor = Color(0xFF8CFF00)
    ),
    MEDIUM(
        label = "MEDIUM",
        tag = "PRO",
        speedMult = 1.0f,
        reactionMult = 1.0f,
        shotPowerMult = 1.0f,
        keeperSpeedMult = 1.0f,
        rewardMult = 1.0f,
        accentColor = Color(0xFF00E5FF)
    ),
    HARD(
        label = "HARD",
        tag = "WORLD CLASS",
        speedMult = 1.18f,
        reactionMult = 1.48f,
        shotPowerMult = 1.16f,
        keeperSpeedMult = 1.24f,
        rewardMult = 1.4f,
        accentColor = Color(0xFFFF2A5F)
    )
}

enum class TeamSide {
    BLUE_LOCK,
    RIVAL
}

enum class PlayerRole {
    USER_STRIKER,
    ALLY_AI,
    RIVAL_AI,
    RIVAL_USER,
    GOALKEEPER
}

enum class MatchPhase {
    KICKOFF,
    PLAYING,
    GOAL_CELEBRATION,
    PAUSED,
    FULL_TIME
}

data class Vec2(val x: Float = 0f, val y: Float = 0f)

data class PlayerEntity(
    val id: Int,
    val team: TeamSide,
    val role: PlayerRole,
    val name: String,
    val jerseyNumber: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facingRight: Boolean = true,
    val animPhase: Float = 0f,
    val dashTimer: Float = 0f,
    val dashCooldown: Float = 0f,
    val dribbleTimer: Float = 0f,
    val dribbleCooldown: Float = 0f,
    val dribbleArmorTimer: Float = 0f,
    val stunTimer: Float = 0f,
    val kickAnimTimer: Float = 0f,
    val isControlled: Boolean = false,
    val hairColor: Color,
    val hairShade: Color,
    val jerseyPrimary: Color,
    val jerseyAccent: Color,
    val auraColor: Color,
    val homeX: Float,
    val homeY: Float,
    val skinColor: Color = Color(0xFFF6C7A3),
    val hairStyle: HairStyle = HairStyle.RIVAL_CUT,
    val strikerProfile: StrikerProfile? = null
)

data class BallEntity(
    val x: Float,
    val y: Float,
    val z: Float = 0f, // height for loft/volley visuals
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    val spin: Float = 0f, // curve acceleration perpendicular to velocity
    val ownerId: Int? = null,
    val lastTouchTeam: TeamSide? = null,
    val lastTouchPlayerId: Int? = null,
    val pickupCooldown: Float = 0f,
    val isSuperShot: Boolean = false,
    val isDirectShotEligible: Boolean = false,
    val trailColor: Color = Color(0xFF00E5FF),
    val rotation: Float = 0f
)

enum class ParticleKind {
    PIXEL_SPARK,
    PUZZLE_SHARD,
    DUST,
    AFTERIMAGE,
    GOAL_CONFETTI
}

data class PixelParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val kind: ParticleKind = ParticleKind.PIXEL_SPARK
)

data class CutInBanner(
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val timer: Float,
    val maxTimer: Float
)

data class MatchStats(
    val shotsTaken: Int = 0,
    val directShots: Int = 0,
    val dribblesCompleted: Int = 0,
    val passesCompleted: Int = 0,
    val tacklesWon: Int = 0,
    val flowActivations: Int = 0,
    val egoScore: Int = 0
)

data class MatchState(
    val mode: MatchMode = MatchMode.SELECTION_3V3,
    val difficulty: OpponentDifficulty = OpponentDifficulty.MEDIUM,
    val selectedStriker: StrikerProfile = StrikerRoster.all.first(),
    val guestStriker: StrikerProfile? = null,
    val isOnlineMatch: Boolean = false,
    val equippedSkills: Set<SkillId> = emptySet(),
    val phase: MatchPhase = MatchPhase.KICKOFF,
    val timeRemaining: Float = 90f,
    val phaseTimer: Float = 1.4f,
    val blueScore: Int = 0,
    val rivalScore: Int = 0,
    val egoGauge: Float = 35f, // 0..100
    val isFlowActive: Boolean = false,
    val flowTimer: Float = 0f,
    val shotCharge: Float = 0f, // 0..1
    val isChargingShot: Boolean = false,
    val screenShake: Float = 0f,
    val netRippleLeft: Float = 0f,
    val netRippleRight: Float = 0f,
    val players: List<PlayerEntity> = emptyList(),
    val ball: BallEntity = BallEntity(x = 800f, y = 450f),
    val particles: List<PixelParticle> = emptyList(),
    val cutIn: CutInBanner? = null,
    val stats: MatchStats = MatchStats()
)
