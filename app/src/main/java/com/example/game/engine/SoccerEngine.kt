package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.audio.RetroSoundEngine
import com.example.game.model.*
import com.example.game.online.OnlineActionType
import com.example.game.online.OnlineMatch
import com.example.game.online.OnlineMatchMode
import com.example.game.online.toOnlineFallback
import com.example.ui.theme.*
import kotlin.math.*
import kotlin.random.Random

object PitchConfig {
    const val WIDTH = 1600f
    const val HEIGHT = 900f
    const val GOAL_TOP = 345f
    const val GOAL_BOTTOM = 555f
    const val GOAL_CENTER_Y = (GOAL_TOP + GOAL_BOTTOM) / 2f
    const val GOAL_DEPTH = 44f
}

data class InputSnapshot(
    val moveX: Float = 0f,
    val moveY: Float = 0f
)

class SoccerEngine(private val sound: RetroSoundEngine) {

    fun createInitialState(
        striker: StrikerProfile,
        mode: MatchMode,
        equippedSkills: Set<SkillId> = emptySet(),
        difficulty: OpponentDifficulty = OpponentDifficulty.MEDIUM
    ): MatchState {
        val players = spawnFormation(striker, mode)
        return MatchState(
            mode = mode,
            difficulty = difficulty,
            selectedStriker = striker,
            equippedSkills = equippedSkills,
            phase = MatchPhase.KICKOFF,
            timeRemaining = mode.durationSeconds.toFloat(),
            phaseTimer = 1.25f,
            blueScore = 0,
            rivalScore = 0,
            egoGauge = if (mode == MatchMode.VOLLEY_DUEL) 50f else 35f,
            players = players,
            ball = BallEntity(x = PitchConfig.WIDTH / 2f, y = PitchConfig.HEIGHT / 2f),
            cutIn = CutInBanner(
                title = "KICK OFF!",
                subtitle = "${mode.title} • ${difficulty.label}",
                accentColor = striker.auraColor,
                timer = 1.25f,
                maxTimer = 1.25f
            )
        )
    }

    fun createOnlineInitialState(
        hostStriker: StrikerProfile,
        guestStriker: StrikerProfile,
        onlineMode: OnlineMatchMode,
        equippedSkills: Set<SkillId> = emptySet()
    ): MatchState {
        val baseMode = if (onlineMode == OnlineMatchMode.ONLINE_2V2) MatchMode.VOLLEY_DUEL else MatchMode.SELECTION_3V3
        val players = spawnOnlineFormation(hostStriker, guestStriker, onlineMode)
        return MatchState(
            mode = baseMode,
            difficulty = OpponentDifficulty.MEDIUM,
            selectedStriker = hostStriker,
            guestStriker = guestStriker,
            isOnlineMatch = true,
            equippedSkills = equippedSkills,
            phase = MatchPhase.KICKOFF,
            timeRemaining = onlineMode.durationSeconds.toFloat(),
            phaseTimer = 1.25f,
            blueScore = 0,
            rivalScore = 0,
            egoGauge = 35f,
            players = players,
            ball = BallEntity(x = PitchConfig.WIDTH / 2f, y = PitchConfig.HEIGHT / 2f),
            cutIn = CutInBanner(
                title = "ONLINE KICK OFF!",
                subtitle = "${hostStriker.codeName} VS ${guestStriker.codeName}",
                accentColor = hostStriker.auraColor,
                timer = 1.25f,
                maxTimer = 1.25f
            )
        )
    }

    private fun spawnOnlineFormation(
        hostStriker: StrikerProfile,
        guestStriker: StrikerProfile,
        onlineMode: OnlineMatchMode
    ): List<PlayerEntity> {
        val list = mutableListOf<PlayerEntity>()
        // ID 1: Host Striker (BLUE_LOCK, attacks RIGHT)
        list += PlayerEntity(
            id = 1,
            team = TeamSide.BLUE_LOCK,
            role = PlayerRole.USER_STRIKER,
            name = hostStriker.codeName,
            jerseyNumber = hostStriker.jerseyNumber,
            x = 700f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = true,
            isControlled = true,
            hairColor = hostStriker.hairColor,
            hairShade = hostStriker.hairShade,
            jerseyPrimary = hostStriker.jerseyPrimary,
            jerseyAccent = hostStriker.jerseyAccent,
            auraColor = hostStriker.auraColor,
            homeX = 860f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            skinColor = hostStriker.skinColor,
            hairStyle = hostStriker.hairStyle,
            strikerProfile = hostStriker
        )
        // Optional AI teammate for 2v2
        if (onlineMode == OnlineMatchMode.ONLINE_2V2) {
            val ally = StrikerRoster.all.first { it.id != hostStriker.id }
            list += PlayerEntity(
                id = 2,
                team = TeamSide.BLUE_LOCK,
                role = PlayerRole.ALLY_AI,
                name = ally.codeName,
                jerseyNumber = ally.jerseyNumber,
                x = 520f,
                y = 260f,
                facingRight = true,
                hairColor = ally.hairColor,
                hairShade = ally.hairShade,
                jerseyPrimary = ally.jerseyPrimary,
                jerseyAccent = ally.jerseyAccent,
                auraColor = ally.auraColor,
                homeX = 840f,
                homeY = 230f,
                skinColor = ally.skinColor,
                hairStyle = ally.hairStyle,
                strikerProfile = ally
            )
        }
        // Blue Lock Goalkeeper
        list += PlayerEntity(
            id = 3,
            team = TeamSide.BLUE_LOCK,
            role = PlayerRole.GOALKEEPER,
            name = "GAGAMARU",
            jerseyNumber = 99,
            x = 46f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = true,
            hairColor = Color(0xFF2B221D),
            hairShade = Color(0xFF7B6148),
            jerseyPrimary = Color(0xFF0E7C7B),
            jerseyAccent = FlowGold,
            auraColor = EgoCyan,
            homeX = 46f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            hairStyle = HairStyle.KEEPER_BAND
        )
        // ID 4: Guest Striker (RIVAL, attacks LEFT)
        list += PlayerEntity(
            id = 4,
            team = TeamSide.RIVAL,
            role = PlayerRole.RIVAL_USER,
            name = guestStriker.codeName,
            jerseyNumber = guestStriker.jerseyNumber,
            x = 900f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = false,
            isControlled = false,
            hairColor = guestStriker.hairColor,
            hairShade = guestStriker.hairShade,
            jerseyPrimary = Color(0xFF8A1030),
            jerseyAccent = guestStriker.auraColor,
            auraColor = RivalCrimson,
            homeX = 740f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            skinColor = guestStriker.skinColor,
            hairStyle = guestStriker.hairStyle,
            strikerProfile = guestStriker
        )
        // Optional AI Rival teammate for 2v2
        if (onlineMode == OnlineMatchMode.ONLINE_2V2) {
            list += PlayerEntity(
                id = 5,
                team = TeamSide.RIVAL,
                role = PlayerRole.RIVAL_AI,
                name = "NIKO",
                jerseyNumber = 25,
                x = 1080f,
                y = 640f,
                facingRight = false,
                hairColor = Color(0xFF28121E),
                hairShade = Color(0xFF5A2541),
                jerseyPrimary = Color(0xFF8A1030),
                jerseyAccent = PixelWhite,
                auraColor = RivalCrimson,
                homeX = 880f,
                homeY = 650f,
                hairStyle = HairStyle.NAGI_MOP
            )
        }
        // Rival Goalkeeper
        list += PlayerEntity(
            id = 6,
            team = TeamSide.RIVAL,
            role = PlayerRole.GOALKEEPER,
            name = "GK-GEN",
            jerseyNumber = 1,
            x = PitchConfig.WIDTH - 46f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = false,
            hairColor = Color(0xFF3A1A28),
            hairShade = Color(0xFF7B3252),
            jerseyPrimary = Color(0xFF3E1426),
            jerseyAccent = RivalCrimson,
            auraColor = RivalCrimson,
            homeX = PitchConfig.WIDTH - 46f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            hairStyle = HairStyle.KEEPER_BAND
        )
        return list
    }

    private fun spawnFormation(striker: StrikerProfile, mode: MatchMode): List<PlayerEntity> {
        val list = mutableListOf<PlayerEntity>()
        var nextId = 1

        // User Striker (locked as the sole controlled player)
        list += PlayerEntity(
            id = nextId++,
            team = TeamSide.BLUE_LOCK,
            role = PlayerRole.USER_STRIKER,
            name = striker.codeName,
            jerseyNumber = striker.jerseyNumber,
            x = 700f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = true,
            isControlled = true,
            hairColor = striker.hairColor,
            hairShade = striker.hairShade,
            jerseyPrimary = striker.jerseyPrimary,
            jerseyAccent = striker.jerseyAccent,
            auraColor = striker.auraColor,
            homeX = 880f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            skinColor = striker.skinColor,
            hairStyle = striker.hairStyle,
            strikerProfile = striker
        )

        // Ally AI (if 2v2 or 3v3)
        val allyProfiles = StrikerRoster.all.filter { it.id != striker.id }
        if (mode.alliesCount >= 2) {
            val ally1 = allyProfiles[0]
            list += PlayerEntity(
                id = nextId++,
                team = TeamSide.BLUE_LOCK,
                role = PlayerRole.ALLY_AI,
                name = ally1.codeName,
                jerseyNumber = ally1.jerseyNumber,
                x = 510f,
                y = 260f,
                facingRight = true,
                hairColor = ally1.hairColor,
                hairShade = ally1.hairShade,
                jerseyPrimary = ally1.jerseyPrimary,
                jerseyAccent = ally1.jerseyAccent,
                auraColor = ally1.auraColor,
                homeX = 860f,
                homeY = 230f,
                skinColor = ally1.skinColor,
                hairStyle = ally1.hairStyle,
                strikerProfile = ally1
            )
        }
        if (mode.alliesCount >= 3) {
            val ally2 = allyProfiles[1]
            list += PlayerEntity(
                id = nextId++,
                team = TeamSide.BLUE_LOCK,
                role = PlayerRole.ALLY_AI,
                name = ally2.codeName,
                jerseyNumber = ally2.jerseyNumber,
                x = 510f,
                y = 640f,
                facingRight = true,
                hairColor = ally2.hairColor,
                hairShade = ally2.hairShade,
                jerseyPrimary = ally2.jerseyPrimary,
                jerseyAccent = ally2.jerseyAccent,
                auraColor = ally2.auraColor,
                homeX = 790f,
                homeY = 670f,
                skinColor = ally2.skinColor,
                hairStyle = ally2.hairStyle,
                strikerProfile = ally2
            )
        }

        // Blue Lock Goalkeeper
        list += PlayerEntity(
            id = nextId++,
            team = TeamSide.BLUE_LOCK,
            role = PlayerRole.GOALKEEPER,
            name = "GAGAMARU",
            jerseyNumber = 99,
            x = 46f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = true,
            hairColor = Color(0xFF2B221D),
            hairShade = Color(0xFF7B6148),
            jerseyPrimary = Color(0xFF0E7C7B),
            jerseyAccent = FlowGold,
            auraColor = EgoCyan,
            homeX = 46f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            hairStyle = HairStyle.KEEPER_BAND
        )

        // Rival Outfield Players
        val rivalPositions = when (mode.rivalsCount) {
            2 -> listOf(930f to 310f, 1040f to 590f)
            3 -> listOf(910f to 450f, 1080f to 260f, 1080f to 640f)
            else -> listOf(
                910f to 450f,
                1050f to 230f,
                1050f to 670f,
                1220f to 350f,
                1220f to 550f
            )
        }
        val rivalNames = listOf("NIKO", "ARYU", "TOKIMITSU", "REO", "ZANTETSU")
        val rivalHairs = listOf(
            HairStyle.NAGI_MOP,
            HairStyle.CHIGIRI_LONG,
            HairStyle.RIVAL_CUT,
            HairStyle.RIN_SIDE_SWEEP,
            HairStyle.BAROU_SPIKES
        )
        rivalPositions.forEachIndexed { idx, (rx, ry) ->
            list += PlayerEntity(
                id = nextId++,
                team = TeamSide.RIVAL,
                role = PlayerRole.RIVAL_AI,
                name = rivalNames.getOrElse(idx) { "RIVAL" },
                jerseyNumber = 20 + idx,
                x = rx,
                y = ry,
                facingRight = false,
                hairColor = Color(0xFF28121E),
                hairShade = Color(0xFF5A2541),
                jerseyPrimary = Color(0xFF8A1030),
                jerseyAccent = PixelWhite,
                auraColor = RivalCrimson,
                homeX = rx,
                homeY = ry,
                hairStyle = rivalHairs.getOrElse(idx) { HairStyle.RIVAL_CUT }
            )
        }

        // Rival Goalkeeper
        list += PlayerEntity(
            id = nextId,
            team = TeamSide.RIVAL,
            role = PlayerRole.GOALKEEPER,
            name = "GK-GEN",
            jerseyNumber = 1,
            x = PitchConfig.WIDTH - 46f,
            y = PitchConfig.GOAL_CENTER_Y,
            facingRight = false,
            hairColor = Color(0xFF3A1A28),
            hairShade = Color(0xFF7B3252),
            jerseyPrimary = Color(0xFF3E1426),
            jerseyAccent = RivalCrimson,
            auraColor = RivalCrimson,
            homeX = PitchConfig.WIDTH - 46f,
            homeY = PitchConfig.GOAL_CENTER_Y,
            hairStyle = HairStyle.KEEPER_BAND
        )

        return list
    }

    fun step(
        state: MatchState,
        input: InputSnapshot,
        dt: Float,
        guestInput: InputSnapshot = InputSnapshot()
    ): MatchState {
        if (state.phase == MatchPhase.PAUSED || state.phase == MatchPhase.FULL_TIME) {
            return state
        }

        val clampedDt = dt.coerceIn(0f, 0.045f)
        var next = state.copy(
            screenShake = (state.screenShake - clampedDt * 28f).coerceAtLeast(0f),
            netRippleLeft = (state.netRippleLeft - clampedDt * 3.5f).coerceAtLeast(0f),
            netRippleRight = (state.netRippleRight - clampedDt * 3.5f).coerceAtLeast(0f),
            cutIn = state.cutIn?.let { banner ->
                val rem = banner.timer - clampedDt
                if (rem <= 0f) null else banner.copy(timer = rem)
            }
        )

        // Update particles in every active phase
        next = next.copy(particles = updateParticles(next.particles, clampedDt))

        when (next.phase) {
            MatchPhase.KICKOFF -> {
                val rem = next.phaseTimer - clampedDt
                return if (rem <= 0f) {
                    sound.playWhistle()
                    next.copy(phase = MatchPhase.PLAYING, phaseTimer = 0f)
                } else {
                    next.copy(phaseTimer = rem)
                }
            }

            MatchPhase.GOAL_CELEBRATION -> {
                val rem = next.phaseTimer - clampedDt
                val movedBall = updateBallPhysics(next.ball, clampedDt, inGoalCelebration = true)
                return if (rem <= 0f) {
                    // Check win condition
                    val target = next.mode.targetGoals
                    if (target > 0 && (next.blueScore >= target || next.rivalScore >= target)) {
                        sound.playWhistle()
                        next.copy(phase = MatchPhase.FULL_TIME, ball = movedBall)
                    } else {
                        resetPositionsAfterGoal(next)
                    }
                } else {
                    next.copy(phaseTimer = rem, ball = movedBall)
                }
            }

            MatchPhase.PLAYING -> {
                val newTime = (next.timeRemaining - clampedDt).coerceAtLeast(0f)
                if (newTime <= 0f) {
                    sound.playWhistle()
                    return next.copy(
                        timeRemaining = 0f,
                        phase = MatchPhase.FULL_TIME,
                        isChargingShot = false,
                        shotCharge = 0f,
                        cutIn = CutInBanner("FULL TIME!", "MATCH COMPLETE", EgoCyan, 1.5f, 1.5f)
                    )
                }
                next = next.copy(timeRemaining = newTime)
                return stepPlaying(next, input, clampedDt, guestInput)
            }

            else -> return next
        }
    }

    private fun resetPositionsAfterGoal(state: MatchState): MatchState {
        val freshPlayers = if (state.isOnlineMatch && state.guestStriker != null) {
            spawnOnlineFormation(state.selectedStriker, state.guestStriker, state.mode.toOnlineFallback())
        } else {
            spawnFormation(state.selectedStriker, state.mode)
        }
        return state.copy(
            phase = MatchPhase.KICKOFF,
            phaseTimer = 1.0f,
            players = freshPlayers,
            ball = BallEntity(x = PitchConfig.WIDTH / 2f, y = PitchConfig.HEIGHT / 2f),
            isChargingShot = false,
            shotCharge = 0f,
            cutIn = CutInBanner("KICK OFF!", "RESET FORMATION", EgoCyan, 1.0f, 1.0f)
        )
    }

    private fun stepPlaying(
        state: MatchState,
        input: InputSnapshot,
        dt: Float,
        guestInput: InputSnapshot = InputSnapshot()
    ): MatchState {
        var egoGauge = state.egoGauge
        var isFlow = state.isFlowActive
        var flowTimer = state.flowTimer
        val particles = state.particles.toMutableList()
        var stats = state.stats

        if (isFlow) {
            flowTimer -= dt
            if (flowTimer <= 0f) {
                isFlow = false
                flowTimer = 0f
            } else if (Random.nextFloat() < 0.45f) {
                val ctrl = state.players.firstOrNull { it.isControlled }
                if (ctrl != null) {
                    particles += PixelParticle(
                        x = ctrl.x + Random.nextFloat() * 18f - 9f,
                        y = ctrl.y - 6f + Random.nextFloat() * 16f,
                        vx = Random.nextFloat() * 30f - 15f,
                        vy = -35f - Random.nextFloat() * 35f,
                        life = 0.35f,
                        maxLife = 0.35f,
                        size = 5f,
                        color = state.selectedStriker.auraColor,
                        kind = ParticleKind.PUZZLE_SHARD
                    )
                }
            }
        }

        // Shot charging
        val baseChargeRate = if (isFlow) 2.6f else 1.75f
        val chargeRate = if (SkillId.SPATIAL_LOCK in state.equippedSkills) baseChargeRate * 1.25f else baseChargeRate
        val newShotCharge = if (state.isChargingShot) {
            (state.shotCharge + dt * chargeRate).coerceAtMost(1f)
        } else 0f

        var ball = state.ball
        if (ball.pickupCooldown > 0f) {
            ball = ball.copy(pickupCooldown = (ball.pickupCooldown - dt).coerceAtLeast(0f))
        }

        val updatedPlayers = state.players.map { p ->
            var np = p.copy(
                dashTimer = (p.dashTimer - dt).coerceAtLeast(0f),
                dashCooldown = (p.dashCooldown - dt).coerceAtLeast(0f),
                dribbleTimer = (p.dribbleTimer - dt).coerceAtLeast(0f),
                dribbleCooldown = (p.dribbleCooldown - dt).coerceAtLeast(0f),
                dribbleArmorTimer = (p.dribbleArmorTimer - dt).coerceAtLeast(0f),
                stunTimer = (p.stunTimer - dt).coerceAtLeast(0f),
                kickAnimTimer = (p.kickAnimTimer - dt).coerceAtLeast(0f)
            )
            if (np.stunTimer > 0f) {
                return@map np.copy(vx = np.vx * 0.85f, vy = np.vy * 0.85f)
            }

            when {
                np.isControlled -> {
                    np = moveUserPlayer(np, input, state.selectedStriker, state.equippedSkills, isFlow, dt)
                    if ((np.dashTimer > 0f || np.dribbleTimer > 0f) && Random.nextFloat() < 0.55f) {
                        particles += PixelParticle(
                            x = np.x,
                            y = np.y - 10f,
                            vx = 0f,
                            vy = 0f,
                            life = 0.18f,
                            maxLife = 0.18f,
                            size = 10f,
                            color = if (np.dribbleTimer > 0f) FlowGold.copy(alpha = 0.55f) else np.auraColor.copy(alpha = 0.55f),
                            kind = ParticleKind.AFTERIMAGE
                        )
                    }
                }
                np.role == PlayerRole.GOALKEEPER -> {
                    np = moveGoalkeeper(np, ball, state.difficulty, dt)
                }
                np.role == PlayerRole.ALLY_AI -> {
                    np = moveAllyAi(np, ball, state.players, dt)
                }
                np.role == PlayerRole.RIVAL_AI -> {
                    np = moveRivalAi(np, ball, state.players, state.difficulty, dt)
                }
                np.role == PlayerRole.RIVAL_USER -> {
                    np = moveUserPlayer(
                        player = np,
                        input = guestInput,
                        striker = state.guestStriker ?: state.selectedStriker,
                        equippedSkills = emptySet(),
                        isFlow = false,
                        dt = dt
                    )
                }
            }

            // Clamp inside pitch
            val clampedX = np.x.coerceIn(22f, PitchConfig.WIDTH - 22f)
            val clampedY = np.y.coerceIn(26f, PitchConfig.HEIGHT - 26f)
            val speedMag = hypot(np.vx, np.vy)
            val nextAnim = if (speedMag > 20f) np.animPhase + dt * (speedMag / 34f) else 0f
            np.copy(x = clampedX, y = clampedY, animPhase = nextAnim)
        }.toMutableList()

        // AI actions (passes / shots / steals)
        var cutIn = state.cutIn
        var screenShake = state.screenShake

        val ownerIndex = updatedPlayers.indexOfFirst { it.id == ball.ownerId }
        if (ownerIndex >= 0) {
            val owner = updatedPlayers[ownerIndex]
            // Carry ball at feet
            val offsetDist = if (owner.role == PlayerRole.GOALKEEPER) 16f else 18f
            val carryX = owner.x + if (owner.facingRight) offsetDist else -offsetDist
            val carryY = owner.y + 4f
            ball = ball.copy(
                x = carryX.coerceIn(14f, PitchConfig.WIDTH - 14f),
                y = carryY.coerceIn(16f, PitchConfig.HEIGHT - 16f),
                z = 0f,
                vx = owner.vx,
                vy = owner.vy,
                vz = 0f,
                spin = 0f,
                isSuperShot = false,
                isDirectShotEligible = false,
                rotation = ball.rotation + hypot(owner.vx, owner.vy) * dt * 0.05f
            )

            // AI decision when AI holds ball
            if (!owner.isControlled) {
                when (owner.role) {
                    PlayerRole.GOALKEEPER -> {
                        // Keeper immediately clears/passes to an outfield teammate
                        val targetMate = updatedPlayers
                            .filter { it.team == owner.team && it.role != PlayerRole.GOALKEEPER }
                            .minByOrNull { hypot(it.x - owner.x, it.y - owner.y) }
                        val dirX = if (targetMate != null) targetMate.x - ball.x else (if (owner.team == TeamSide.BLUE_LOCK) 1f else -1f)
                        val dirY = if (targetMate != null) targetMate.y - ball.y else 0f
                        val len = hypot(dirX, dirY).coerceAtLeast(1f)
                        val speed = 470f
                        ball = ball.copy(
                            ownerId = null,
                            pickupCooldown = 0.22f,
                            vx = (dirX / len) * speed,
                            vy = (dirY / len) * speed,
                            vz = 75f,
                            isDirectShotEligible = owner.team == TeamSide.BLUE_LOCK,
                            trailColor = owner.auraColor
                        )
                        updatedPlayers[ownerIndex] = owner.copy(kickAnimTimer = 0.22f)
                        sound.playPass()
                    }
                    PlayerRole.ALLY_AI -> {
                        // Ally passes back to user or shoots if wide open near goal
                        val user = updatedPlayers.firstOrNull { it.isControlled }
                        val distToGoal = hypot(PitchConfig.WIDTH - owner.x, PitchConfig.GOAL_CENTER_Y - owner.y)
                        if (distToGoal < 350f && Random.nextFloat() < 0.06f) {
                            val tx = PitchConfig.WIDTH
                            val ty = PitchConfig.GOAL_CENTER_Y + (Random.nextFloat() - 0.5f) * 120f
                            val dx = tx - ball.x
                            val dy = ty - ball.y
                            val len = hypot(dx, dy).coerceAtLeast(1f)
                            ball = ball.copy(
                                ownerId = null,
                                pickupCooldown = 0.22f,
                                vx = (dx / len) * 650f,
                                vy = (dy / len) * 650f,
                                vz = 50f,
                                trailColor = EgoCyan
                            )
                            updatedPlayers[ownerIndex] = owner.copy(kickAnimTimer = 0.25f)
                            sound.playKick()
                        } else if (user != null && Random.nextFloat() < 0.045f) {
                            val dx = (user.x + user.vx * 0.22f) - ball.x
                            val dy = (user.y + user.vy * 0.22f) - ball.y
                            val len = hypot(dx, dy).coerceAtLeast(1f)
                            ball = ball.copy(
                                ownerId = null,
                                pickupCooldown = 0.2f,
                                vx = (dx / len) * 580f,
                                vy = (dy / len) * 580f,
                                vz = 45f,
                                isDirectShotEligible = true,
                                trailColor = EgoCyan
                            )
                            updatedPlayers[ownerIndex] = owner.copy(kickAnimTimer = 0.22f)
                            sound.playPass()
                        }
                    }
                    PlayerRole.RIVAL_AI -> {
                        val diff = state.difficulty
                        val distToBlueGoal = hypot(owner.x - 0f, owner.y - PitchConfig.GOAL_CENTER_Y)
                        val shootRange = if (diff == OpponentDifficulty.HARD) 440f else if (diff == OpponentDifficulty.EASY) 320f else 385f
                        if (distToBlueGoal < shootRange && Random.nextFloat() < 0.055f * diff.reactionMult) {
                            val spread = if (diff == OpponentDifficulty.HARD) 105f else if (diff == OpponentDifficulty.EASY) 165f else 135f
                            val ty = PitchConfig.GOAL_CENTER_Y + (Random.nextFloat() - 0.5f) * spread
                            val dx = -ball.x
                            val dy = ty - ball.y
                            val len = hypot(dx, dy).coerceAtLeast(1f)
                            val shotSpd = 630f * diff.shotPowerMult
                            ball = ball.copy(
                                ownerId = null,
                                pickupCooldown = 0.25f,
                                vx = (dx / len) * shotSpd,
                                vy = (dy / len) * shotSpd,
                                vz = 55f,
                                trailColor = RivalCrimson
                            )
                            updatedPlayers[ownerIndex] = owner.copy(kickAnimTimer = 0.25f)
                            sound.playKick()
                        } else {
                            // Rival passes if closely pressed
                            val closeDefender = updatedPlayers.any {
                                it.team == TeamSide.BLUE_LOCK && hypot(it.x - owner.x, it.y - owner.y) < 58f
                            }
                            if (closeDefender && Random.nextFloat() < 0.07f * diff.reactionMult) {
                                val openMate = updatedPlayers
                                    .filter { it.team == TeamSide.RIVAL && it.id != owner.id && it.role != PlayerRole.GOALKEEPER }
                                    .minByOrNull { it.x }
                                if (openMate != null) {
                                    val dx = openMate.x - ball.x
                                    val dy = openMate.y - ball.y
                                    val len = hypot(dx, dy).coerceAtLeast(1f)
                                    val passSpd = 460f * diff.shotPowerMult
                                    ball = ball.copy(
                                        ownerId = null,
                                        pickupCooldown = 0.22f,
                                        vx = (dx / len) * passSpd,
                                        vy = (dy / len) * passSpd,
                                        trailColor = RivalCrimson
                                    )
                                    updatedPlayers[ownerIndex] = owner.copy(kickAnimTimer = 0.2f)
                                    sound.playPass()
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        } else {
            // Loose ball physics
            ball = updateBallPhysics(ball, dt, inGoalCelebration = false)

            // Trail particles on fast shots
            if (hypot(ball.vx, ball.vy) > 460f && Random.nextFloat() < 0.8f) {
                particles += PixelParticle(
                    x = ball.x + Random.nextFloat() * 8f - 4f,
                    y = ball.y - ball.z * 0.4f + Random.nextFloat() * 8f - 4f,
                    vx = -ball.vx * 0.08f,
                    vy = -ball.vy * 0.08f,
                    life = 0.22f,
                    maxLife = 0.22f,
                    size = if (ball.isSuperShot) 7f else 5f,
                    color = ball.trailColor,
                    kind = if (ball.isSuperShot) ParticleKind.PUZZLE_SHARD else ParticleKind.PIXEL_SPARK
                )
            }

            // Check goal scored!
            val goalScoredBy = checkGoal(ball)
            if (goalScoredBy != null) {
                sound.playGoal()
                val blueScored = goalScoredBy == TeamSide.BLUE_LOCK
                val newBlue = if (blueScored) state.blueScore + 1 else state.blueScore
                val newRival = if (!blueScored) state.rivalScore + 1 else state.rivalScore
                val goalBurstColor = if (blueScored) state.selectedStriker.auraColor else RivalCrimson

                repeat(34) {
                    val angle = Random.nextFloat() * 2f * PI.toFloat()
                    val spd = 80f + Random.nextFloat() * 260f
                    particles += PixelParticle(
                        x = if (blueScored) PitchConfig.WIDTH - 12f else 12f,
                        y = ball.y,
                        vx = cos(angle) * spd,
                        vy = sin(angle) * spd,
                        life = 0.9f + Random.nextFloat() * 0.4f,
                        maxLife = 1.3f,
                        size = 6f + Random.nextFloat() * 4f,
                        color = listOf(goalBurstColor, FlowGold, PixelWhite).random(),
                        kind = ParticleKind.GOAL_CONFETTI
                    )
                }

                val updatedStats = if (blueScored) {
                    stats.copy(egoScore = stats.egoScore + 500)
                } else stats

                return state.copy(
                    phase = MatchPhase.GOAL_CELEBRATION,
                    phaseTimer = 1.75f,
                    blueScore = newBlue,
                    rivalScore = newRival,
                    egoGauge = (egoGauge + if (blueScored) 28f else 18f).coerceAtMost(100f),
                    screenShake = 14f,
                    netRippleRight = if (blueScored) 1f else 0f,
                    netRippleLeft = if (!blueScored) 1f else 0f,
                    players = updatedPlayers,
                    ball = ball.copy(vx = ball.vx * 0.25f, vy = ball.vy * 0.25f),
                    particles = particles,
                    stats = updatedStats,
                    cutIn = CutInBanner(
                        title = if (blueScored) "GOAL!! EGO +500" else "RIVAL GOAL!",
                        subtitle = if (blueScored) "${state.selectedStriker.codeName} SCORES!" else "DEVOUR THEM BACK!",
                        accentColor = goalBurstColor,
                        timer = 1.7f,
                        maxTimer = 1.7f
                    )
                )
            }

            // Goalpost collision
            val postResult = collideWithPosts(ball)
            if (postResult.second) {
                ball = postResult.first
                screenShake = 7f
                sound.playPostHit()
            }

            // Player / Keeper pickup & Barou Predator knockback
            if (ball.pickupCooldown <= 0f && ball.z < 24f) {
                val hasMagnet = SkillId.SHADOW_MAGNET in state.equippedSkills
                for (i in updatedPlayers.indices) {
                    val p = updatedPlayers[i]
                    if (p.stunTimer > 0f) continue
                    val baseReach = when {
                        p.role == PlayerRole.GOALKEEPER -> 32f * state.difficulty.keeperSpeedMult.coerceAtMost(1.1f)
                        p.strikerProfile?.weaponType == WeaponType.ZERO_TRAP_VOLLEY -> 32f
                        else -> 24f
                    }
                    val reach = if (p.isControlled && hasMagnet) baseReach * 1.3f else baseReach
                    val dist = hypot(p.x - ball.x, p.y - ball.y)
                    if (dist <= reach) {
                        val ballSpeed = hypot(ball.vx, ball.vy)
                        // Super shots can blast past non-keeper defenders or stun them
                        if (ball.isSuperShot && p.team != ball.lastTouchTeam && ballSpeed > 520f) {
                            if (p.role != PlayerRole.GOALKEEPER && Random.nextFloat() < 0.72f) {
                                updatedPlayers[i] = p.copy(stunTimer = 0.7f)
                                continue
                            }
                        }
                        // Claim possession (player control stays locked on user's chosen Blue Locker)
                        ball = ball.copy(
                            ownerId = p.id,
                            lastTouchTeam = p.team,
                            lastTouchPlayerId = p.id,
                            isSuperShot = false,
                            spin = 0f,
                            z = 0f,
                            vz = 0f
                        )
                        if (p.role == PlayerRole.GOALKEEPER && ballSpeed > 450f) {
                            sound.playKick()
                            screenShake = 5f
                        }
                        break
                    }
                }
            }
        }

        // Ego gauge passive build when Blue Lock possesses or runs
        val metavisionMult = if (SkillId.METAVISION_SCAN in state.equippedSkills) 1.35f else 1f
        if (ball.ownerId != null) {
            val owner = updatedPlayers.firstOrNull { it.id == ball.ownerId }
            if (owner?.team == TeamSide.BLUE_LOCK && !isFlow) {
                val mult = (if (state.mode == MatchMode.VOLLEY_DUEL) 2f else 1f) * metavisionMult
                egoGauge = (egoGauge + dt * 5.5f * mult).coerceAtMost(100f)
            }
        }

        // Rival steal attempt on contact (blocked by active dash or dribble armor)
        val currentOwnerIdx = updatedPlayers.indexOfFirst { it.id == ball.ownerId }
        if (currentOwnerIdx >= 0) {
            val owner = updatedPlayers[currentOwnerIdx]
            if (owner.team == TeamSide.BLUE_LOCK && owner.dashTimer <= 0f && owner.dribbleArmorTimer <= 0f) {
                val tacklerIdx = updatedPlayers.indexOfFirst {
                    it.team == TeamSide.RIVAL && it.role == PlayerRole.RIVAL_AI && it.stunTimer <= 0f &&
                        hypot(it.x - owner.x, it.y - owner.y) < 23f
                }
                val stealChance = 0.05f * state.difficulty.reactionMult
                if (tacklerIdx >= 0 && Random.nextFloat() < stealChance) {
                    val tackler = updatedPlayers[tacklerIdx]
                    updatedPlayers[currentOwnerIdx] = owner.copy(stunTimer = 0.55f)
                    ball = ball.copy(ownerId = tackler.id, lastTouchTeam = TeamSide.RIVAL, pickupCooldown = 0.15f)
                    sound.playTackle()
                    screenShake = 4f
                }
            }
        }

        return state.copy(
            egoGauge = egoGauge,
            isFlowActive = isFlow,
            flowTimer = flowTimer,
            shotCharge = newShotCharge,
            screenShake = screenShake,
            players = updatedPlayers,
            ball = ball,
            particles = particles,
            cutIn = cutIn,
            stats = stats
        )
    }

    private fun moveUserPlayer(
        player: PlayerEntity,
        input: InputSnapshot,
        striker: StrikerProfile,
        equippedSkills: Set<SkillId>,
        isFlow: Boolean,
        dt: Float
    ): PlayerEntity {
        val baseSpeed = 195f + (player.strikerProfile?.speedStat ?: striker.speedStat) * 9.5f
        val spatialMult = if (SkillId.SPATIAL_LOCK in equippedSkills) 1.14f else 1f
        val flowMult = when {
            isFlow && SkillId.EMPEROR_FLOW in equippedSkills -> 1.36f
            isFlow -> 1.26f
            else -> 1f
        }
        val burstMult = when {
            player.dashTimer > 0f -> 1.85f
            player.dribbleTimer > 0f -> 1.62f
            else -> 1f
        }
        val speed = baseSpeed * spatialMult * flowMult * burstMult

        val mag = hypot(input.moveX, input.moveY)
        val nx = if (mag > 0.08f) (input.moveX / max(1f, mag)) else 0f
        val ny = if (mag > 0.08f) (input.moveY / max(1f, mag)) else 0f

        val vx = nx * speed
        val vy = ny * speed
        val facing = when {
            vx > 8f -> true
            vx < -8f -> false
            else -> player.facingRight
        }
        return player.copy(
            x = player.x + vx * dt,
            y = player.y + vy * dt,
            vx = vx,
            vy = vy,
            facingRight = facing
        )
    }

    private fun moveGoalkeeper(
        keeper: PlayerEntity,
        ball: BallEntity,
        difficulty: OpponentDifficulty,
        dt: Float
    ): PlayerEntity {
        val targetX = if (keeper.team == TeamSide.BLUE_LOCK) 46f else PitchConfig.WIDTH - 46f
        val desiredY = ball.y.coerceIn(PitchConfig.GOAL_TOP + 22f, PitchConfig.GOAL_BOTTOM - 22f)
        val dy = desiredY - keeper.y
        val dx = targetX - keeper.x
        val speedFactor = if (keeper.team == TeamSide.RIVAL) difficulty.keeperSpeedMult else 1f
        val maxSpeed = 195f * speedFactor
        val vy = (dy * 4.8f * speedFactor).coerceIn(-maxSpeed, maxSpeed)
        val vx = (dx * 4.0f).coerceIn(-maxSpeed, maxSpeed)
        return keeper.copy(
            x = keeper.x + vx * dt,
            y = keeper.y + vy * dt,
            vx = vx,
            vy = vy,
            facingRight = keeper.team == TeamSide.BLUE_LOCK
        )
    }

    private fun moveAllyAi(
        ally: PlayerEntity,
        ball: BallEntity,
        allPlayers: List<PlayerEntity>,
        dt: Float
    ): PlayerEntity {
        val owner = allPlayers.firstOrNull { it.id == ball.ownerId }
        val targetX: Float
        val targetY: Float

        when {
            owner?.id == ally.id -> {
                // Dribble toward opponent goal
                targetX = PitchConfig.WIDTH - 280f
                targetY = PitchConfig.GOAL_CENTER_Y + if (ally.homeY < PitchConfig.GOAL_CENTER_Y) -95f else 95f
            }
            owner?.team == TeamSide.BLUE_LOCK -> {
                // Make forward support run
                targetX = (owner.x + 240f).coerceIn(320f, PitchConfig.WIDTH - 190f)
                targetY = ally.homeY
            }
            else -> {
                // Press ball if closer than home, else hold formation
                val distBall = hypot(ball.x - ally.x, ball.y - ally.y)
                if (distBall < 320f) {
                    targetX = ball.x
                    targetY = ball.y
                } else {
                    targetX = (ball.x - 160f).coerceIn(220f, PitchConfig.WIDTH - 340f)
                    targetY = ally.homeY
                }
            }
        }

        val dx = targetX - ally.x
        val dy = targetY - ally.y
        val dist = hypot(dx, dy)
        val speed = if (dist > 14f) 215f else 0f
        val vx = if (dist > 1f) (dx / dist) * speed else 0f
        val vy = if (dist > 1f) (dy / dist) * speed else 0f
        return ally.copy(
            x = ally.x + vx * dt,
            y = ally.y + vy * dt,
            vx = vx,
            vy = vy,
            facingRight = if (abs(vx) > 8f) vx > 0 else (ball.x >= ally.x)
        )
    }

    private fun moveRivalAi(
        rival: PlayerEntity,
        ball: BallEntity,
        allPlayers: List<PlayerEntity>,
        difficulty: OpponentDifficulty,
        dt: Float
    ): PlayerEntity {
        val owner = allPlayers.firstOrNull { it.id == ball.ownerId }
        val targetX: Float
        val targetY: Float

        val chasers = allPlayers
            .filter { it.team == TeamSide.RIVAL && it.role == PlayerRole.RIVAL_AI && it.stunTimer <= 0f }
            .sortedBy { hypot(it.x - ball.x, it.y - ball.y) }
        val maxChasers = if (difficulty == OpponentDifficulty.HARD) 2 else 1
        val isChaser = chasers.take(maxChasers).any { it.id == rival.id }

        when {
            owner?.id == rival.id -> {
                targetX = 180f
                targetY = PitchConfig.GOAL_CENTER_Y + sin(rival.x * 0.015f) * 90f
            }
            isChaser -> {
                targetX = ball.x
                targetY = ball.y
            }
            else -> {
                // Shadow space between ball and rival goal
                targetX = ((rival.homeX * 0.55f) + (ball.x + 190f) * 0.45f).coerceIn(260f, PitchConfig.WIDTH - 150f)
                targetY = rival.homeY
            }
        }

        val dx = targetX - rival.x
        val dy = targetY - rival.y
        val dist = hypot(dx, dy)
        val baseSpeed = if (owner?.id == rival.id) 205f else if (isChaser) 212f else 175f
        val speed = baseSpeed * difficulty.speedMult
        val vx = if (dist > 10f) (dx / dist) * speed else 0f
        val vy = if (dist > 10f) (dy / dist) * speed else 0f

        return rival.copy(
            x = rival.x + vx * dt,
            y = rival.y + vy * dt,
            vx = vx,
            vy = vy,
            facingRight = if (abs(vx) > 8f) vx > 0 else (ball.x >= rival.x)
        )
    }

    private fun updateBallPhysics(ball: BallEntity, dt: Float, inGoalCelebration: Boolean): BallEntity {
        var x = ball.x + ball.vx * dt
        var y = ball.y + ball.vy * dt
        var z = (ball.z + ball.vz * dt).coerceAtLeast(0f)
        var vz = if (z > 0f || ball.vz > 0f) ball.vz - 360f * dt else 0f
        if (z <= 0f && vz < 0f) {
            z = 0f
            vz = if (abs(vz) > 45f) -vz * 0.42f else 0f
        }

        // Apply Trivela curve spin perpendicular to motion
        var vx = ball.vx
        var vy = ball.vy
        if (abs(ball.spin) > 1f) {
            val spd = hypot(vx, vy)
            if (spd > 60f) {
                val perpX = -vy / spd
                val perpY = vx / spd
                vx += perpX * ball.spin * dt
                vy += perpY * ball.spin * dt
            }
        }

        // Turf friction
        val drag = if (z > 2f) 0.992f else 0.976f
        val frameDrag = drag.pow(dt * 60f)
        vx *= frameDrag
        vy *= frameDrag

        // Wall bounds (excluding goal mouths)
        if (!inGoalCelebration) {
            if (y < 18f) {
                y = 18f; vy = abs(vy) * 0.72f
            } else if (y > PitchConfig.HEIGHT - 18f) {
                y = PitchConfig.HEIGHT - 18f; vy = -abs(vy) * 0.72f
            }
            val inGoalMouthY = y in (PitchConfig.GOAL_TOP + 6f)..(PitchConfig.GOAL_BOTTOM - 6f)
            if (!inGoalMouthY) {
                if (x < 18f) {
                    x = 18f; vx = abs(vx) * 0.72f
                } else if (x > PitchConfig.WIDTH - 18f) {
                    x = PitchConfig.WIDTH - 18f; vx = -abs(vx) * 0.72f
                }
            }
        }

        val rot = ball.rotation + hypot(vx, vy) * dt * 0.045f
        return ball.copy(x = x, y = y, z = z, vx = vx, vy = vy, vz = vz, rotation = rot)
    }

    private fun checkGoal(ball: BallEntity): TeamSide? {
        if (ball.y !in PitchConfig.GOAL_TOP..PitchConfig.GOAL_BOTTOM) return null
        if (ball.x >= PitchConfig.WIDTH + 4f) return TeamSide.BLUE_LOCK
        if (ball.x <= -4f) return TeamSide.RIVAL
        return null
    }

    private fun collideWithPosts(ball: BallEntity): Pair<BallEntity, Boolean> {
        val posts = listOf(
            0f to PitchConfig.GOAL_TOP,
            0f to PitchConfig.GOAL_BOTTOM,
            PitchConfig.WIDTH to PitchConfig.GOAL_TOP,
            PitchConfig.WIDTH to PitchConfig.GOAL_BOTTOM
        )
        for ((px, py) in posts) {
            val dx = ball.x - px
            val dy = ball.y - py
            val dist = hypot(dx, dy)
            if (dist < 14f && dist > 0.01f) {
                val nx = dx / dist
                val ny = dy / dist
                val dot = ball.vx * nx + ball.vy * ny
                if (dot < 0f) {
                    val rvx = (ball.vx - 2f * dot * nx) * 0.8f
                    val rvy = (ball.vy - 2f * dot * ny) * 0.8f
                    return ball.copy(
                        x = px + nx * 15f,
                        y = py + ny * 15f,
                        vx = rvx,
                        vy = rvy
                    ) to true
                }
            }
        }
        return ball to false
    }

    private fun updateParticles(list: List<PixelParticle>, dt: Float): List<PixelParticle> {
        if (list.isEmpty()) return list
        val out = ArrayList<PixelParticle>(list.size)
        for (p in list) {
            val rem = p.life - dt
            if (rem > 0f) {
                out.add(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        life = rem
                    )
                )
            }
        }
        return out
    }

    // --- User Actions ---

    fun startShotCharge(state: MatchState): MatchState {
        if (state.phase != MatchPhase.PLAYING) return state
        return state.copy(isChargingShot = true)
    }

    fun releaseShot(state: MatchState, input: InputSnapshot): MatchState {
        if (state.phase != MatchPhase.PLAYING) {
            return state.copy(isChargingShot = false, shotCharge = 0f)
        }
        val ctrl = state.players.firstOrNull { it.isControlled } ?: return state
        val ball = state.ball
        val hasBall = ball.ownerId == ctrl.id
        val distToBall = hypot(ctrl.x - ball.x, ctrl.y - ball.y)
        val volleyReach = when {
            SkillId.METAVISION_SCAN in state.equippedSkills && SkillId.ZERO_TRAP_VOLLEY in state.equippedSkills -> 82f
            SkillId.METAVISION_SCAN in state.equippedSkills || SkillId.ZERO_TRAP_VOLLEY in state.equippedSkills -> 70f
            else -> 54f
        }
        val canDirectVolley = !hasBall && ball.ownerId == null && distToBall < volleyReach

        if (!hasBall && !canDirectVolley) {
            return state.copy(isChargingShot = false, shotCharge = 0f)
        }

        val striker = ctrl.strikerProfile ?: state.selectedStriker
        val charge = state.shotCharge.coerceIn(0.25f, 1f)
        val isDirect = canDirectVolley || ball.isDirectShotEligible
        val isAwakened = state.isFlowActive

        // Target goal center adjusted by player's Y stick
        val targetX = PitchConfig.WIDTH + 10f
        val aimOffsetY = input.moveY * 92f
        val targetY = (PitchConfig.GOAL_CENTER_Y + aimOffsetY).coerceIn(
            PitchConfig.GOAL_TOP + 12f,
            PitchConfig.GOAL_BOTTOM - 12f
        )

        val dx = targetX - ball.x
        val dy = targetY - ball.y
        val len = hypot(dx, dy).coerceAtLeast(1f)

        val knuckleEquipped = SkillId.KNUCKLE_DRIVE in state.equippedSkills
        val goldenCurlEquipped = SkillId.GOLDEN_ZONE_CURL in state.equippedSkills
        val cannonEquipped = SkillId.DIRECT_CANNON in state.equippedSkills
        val volleySkillEquipped = SkillId.ZERO_TRAP_VOLLEY in state.equippedSkills

        val powerMult = (if (knuckleEquipped) 1.18f else 1f) *
            (if (cannonEquipped && charge > 0.6f) 1.24f else 1f)
        var speed = (530f + charge * 260f + striker.shotStat * 14f) * powerMult
        var spin = when {
            goldenCurlEquipped -> if (ball.y < PitchConfig.GOAL_CENTER_Y) 280f else -280f
            knuckleEquipped -> if (Random.nextBoolean()) 210f else -210f
            else -> 0f
        }
        var isSuper = isAwakened || charge > 0.82f || knuckleEquipped || cannonEquipped
        var banner: CutInBanner? = state.cutIn

        if (isDirect) {
            speed *= when (striker.weaponType) {
                WeaponType.DIRECT_SHOT -> 1.28f
                WeaponType.ZERO_TRAP_VOLLEY -> 1.24f
                else -> 1.15f
            }
            if (volleySkillEquipped) {
                speed *= 1.22f
            }
            isSuper = true
            sound.playDirectShot()
            banner = CutInBanner(
                title = if (striker.weaponType == WeaponType.ZERO_TRAP_VOLLEY || volleySkillEquipped) "BLACK HOLE VOLLEY!" else "DIRECT SHOT!",
                subtitle = if (striker.id == StrikerId.YOICHI) "SPATIAL VISION VOLLEY" else "ZERO-TRAP STRIKE",
                accentColor = if (striker.weaponType == WeaponType.ZERO_TRAP_VOLLEY) striker.auraColor else DirectLime,
                timer = 1.05f,
                maxTimer = 1.05f
            )
        } else if (isAwakened || charge > 0.78f) {
            when (striker.weaponType) {
                WeaponType.TRIVELA_CURVE -> {
                    spin = if (ball.y < PitchConfig.GOAL_CENTER_Y) 390f else -390f
                    banner = CutInBanner("TRIVELA CURVE!", "PUPPETEER SPIN", TealCurve, 1.0f, 1.0f)
                }
                WeaponType.PREDATOR_STRIKE -> {
                    speed *= 1.24f
                    banner = CutInBanner("PREDATOR STRIKE!", "KING'S CANNON", RivalCrimson, 1.0f, 1.0f)
                }
                WeaponType.ELASTICO_BLITZ -> {
                    speed *= 1.12f
                    spin = -input.moveY * 220f
                }
                WeaponType.DIRECT_SHOT -> {
                    speed *= 1.16f
                }
                WeaponType.ZERO_TRAP_VOLLEY -> {
                    speed *= 1.18f
                    banner = CutInBanner("ZERO-TRAP SHOT!", "GENIUS FINISH", striker.auraColor, 1.0f, 1.0f)
                }
                WeaponType.PANTHER_SPEED -> {
                    speed *= 1.16f
                    spin = if (ball.y < PitchConfig.GOAL_CENTER_Y) 310f else -310f
                    banner = CutInBanner("44° GOLDEN ZONE!", "RED PANTHER CURL", striker.auraColor, 1.0f, 1.0f)
                }
                WeaponType.DRAGON_DRIVE -> {
                    speed *= 1.28f
                    banner = CutInBanner("DRAGON DRIVE!", "EXTREME EXPLOSION", striker.auraColor, 1.05f, 1.05f)
                }
                WeaponType.WILDCARD_CANNON -> {
                    speed *= 1.26f
                    spin = if (Random.nextBoolean()) 230f else -230f
                    banner = CutInBanner("HERO CANNON!", "LEFTY KNUCKLE", striker.auraColor, 1.0f, 1.0f)
                }
            }
            sound.playPowerShot()
        } else {
            sound.playKick()
        }

        val updatedPlayers = state.players.map {
            if (it.id == ctrl.id) it.copy(kickAnimTimer = 0.28f, facingRight = true) else it
        }

        val burst = state.particles.toMutableList()
        repeat(if (isSuper) 18 else 8) {
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val s = 60f + Random.nextFloat() * 140f
            burst += PixelParticle(
                x = ball.x,
                y = ball.y,
                vx = cos(a) * s,
                vy = sin(a) * s,
                life = 0.32f,
                maxLife = 0.32f,
                size = if (isSuper) 6f else 4f,
                color = if (isDirect) DirectLime else striker.auraColor,
                kind = ParticleKind.PUZZLE_SHARD
            )
        }

        val metavisionMult = if (SkillId.METAVISION_SCAN in state.equippedSkills) 1.35f else 1f
        val mult = (if (state.mode == MatchMode.VOLLEY_DUEL) 1.8f else 1f) * metavisionMult
        val egoGain = (if (isDirect) 22f else 12f) * mult
        val nextStats = state.stats.copy(
            shotsTaken = state.stats.shotsTaken + 1,
            directShots = state.stats.directShots + if (isDirect) 1 else 0,
            egoScore = state.stats.egoScore + if (isDirect) 150 else 50
        )

        return state.copy(
            isChargingShot = false,
            shotCharge = 0f,
            egoGauge = if (state.isFlowActive) state.egoGauge else (state.egoGauge + egoGain).coerceAtMost(100f),
            screenShake = if (isSuper) 8f else 3f,
            players = updatedPlayers,
            ball = ball.copy(
                ownerId = null,
                pickupCooldown = 0.22f,
                vx = (dx / len) * speed,
                vy = (dy / len) * speed,
                vz = 65f + charge * 45f,
                spin = spin,
                lastTouchTeam = TeamSide.BLUE_LOCK,
                lastTouchPlayerId = ctrl.id,
                isSuperShot = isSuper,
                isDirectShotEligible = false,
                trailColor = if (isDirect) DirectLime else striker.auraColor
            ),
            particles = burst,
            cutIn = banner,
            stats = nextStats
        )
    }

    fun triggerPassOrSwitch(state: MatchState, input: InputSnapshot): MatchState {
        if (state.phase != MatchPhase.PLAYING) return state
        val ctrl = state.players.firstOrNull { it.isControlled } ?: return state
        val ball = state.ball
        val allies = state.players.filter {
            it.team == TeamSide.BLUE_LOCK && it.role != PlayerRole.GOALKEEPER && it.id != ctrl.id
        }

        if (ball.ownerId == ctrl.id) {
            if (allies.isEmpty()) {
                // Solo mode flick forward!
                val fx = if (abs(input.moveX) > 0.1f) input.moveX else 1f
                val fy = input.moveY
                val len = hypot(fx, fy).coerceAtLeast(1f)
                sound.playPass()
                return state.copy(
                    ball = ball.copy(
                        ownerId = null,
                        pickupCooldown = 0.16f,
                        vx = (fx / len) * 390f,
                        vy = (fy / len) * 390f,
                        vz = 35f,
                        isDirectShotEligible = true,
                        trailColor = ctrl.auraColor
                    )
                )
            }

            // Pick best ally toward stick or most forward
            val target = allies.maxByOrNull { ally ->
                val dx = ally.x - ctrl.x
                val dy = ally.y - ctrl.y
                val len = hypot(dx, dy).coerceAtLeast(1f)
                val align = if (hypot(input.moveX, input.moveY) > 0.15f) {
                    (dx / len) * input.moveX + (dy / len) * input.moveY
                } else {
                    dx / len
                }
                align * 2f + (ally.x / PitchConfig.WIDTH)
            } ?: return state

            val dx = (target.x + target.vx * 0.18f) - ball.x
            val dy = (target.y + target.vy * 0.18f) - ball.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val passSpeed = 600f

            // Never switch players: keep control locked to user's chosen Blue Locker
            val updated = state.players.map {
                if (it.id == ctrl.id) it.copy(kickAnimTimer = 0.2f) else it
            }
            sound.playPass()
            val mult = if (state.mode == MatchMode.VOLLEY_DUEL) 2f else 1f
            return state.copy(
                egoGauge = if (state.isFlowActive) state.egoGauge else (state.egoGauge + 8f * mult).coerceAtMost(100f),
                players = updated,
                ball = ball.copy(
                    ownerId = null,
                    pickupCooldown = 0.18f,
                    vx = (dx / len) * passSpeed,
                    vy = (dy / len) * passSpeed,
                    vz = 40f,
                    lastTouchTeam = TeamSide.BLUE_LOCK,
                    lastTouchPlayerId = ctrl.id,
                    isDirectShotEligible = true,
                    trailColor = EgoCyan
                ),
                stats = state.stats.copy(
                    passesCompleted = state.stats.passesCompleted + 1,
                    egoScore = state.stats.egoScore + 35
                )
            )
        } else {
            // If an AI teammate holds the ball, call for an instant pass back to the user (never switch control)
            val allyOwner = state.players.firstOrNull {
                it.id == ball.ownerId && it.team == TeamSide.BLUE_LOCK && it.id != ctrl.id
            } ?: return state

            val dx = (ctrl.x + ctrl.vx * 0.2f) - ball.x
            val dy = (ctrl.y + ctrl.vy * 0.2f) - ball.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            sound.playPass()
            return state.copy(
                players = state.players.map {
                    if (it.id == allyOwner.id) it.copy(kickAnimTimer = 0.22f) else it
                },
                ball = ball.copy(
                    ownerId = null,
                    pickupCooldown = 0.18f,
                    vx = (dx / len) * 600f,
                    vy = (dy / len) * 600f,
                    vz = 42f,
                    lastTouchTeam = TeamSide.BLUE_LOCK,
                    lastTouchPlayerId = allyOwner.id,
                    isDirectShotEligible = true,
                    trailColor = EgoCyan
                )
            )
        }
    }

    fun triggerDribble(state: MatchState, input: InputSnapshot): MatchState {
        if (state.phase != MatchPhase.PLAYING) return state
        val ctrl = state.players.firstOrNull { it.isControlled } ?: return state
        if (ctrl.dribbleCooldown > 0f || ctrl.stunTimer > 0f) return state

        val striker = ctrl.strikerProfile ?: state.selectedStriker
        val hasElastico = SkillId.ELASTICO_FEINT in state.equippedSkills
        val hasRoulette = SkillId.ROULETTE_360 in state.equippedSkills
        val hasPhantom = SkillId.PHANTOM_STEP in state.equippedSkills
        val hasMetavision = SkillId.METAVISION_SCAN in state.equippedSkills

        val stunRadius = if (hasElastico) 84f else 58f
        val armorDur = if (hasRoulette) 0.65f else 0.35f
        val baseCd = if (state.isFlowActive) 0.55f else 0.78f
        val cooldown = if (hasPhantom) baseCd * 0.75f else baseCd

        // Crisp feint shift along movement vector (or forward-diagonal cut)
        val dirX = if (abs(input.moveX) > 0.1f) input.moveX else (if (ctrl.facingRight) 1f else -1f)
        val dirY = if (abs(input.moveY) > 0.1f) input.moveY else (if (ctrl.y > PitchConfig.GOAL_CENTER_Y) -0.55f else 0.55f)
        val len = hypot(dirX, dirY).coerceAtLeast(1f)
        val jukeDist = (if (hasElastico) 36f else 26f) * (if (hasPhantom) 1.32f else 1f)
        val newX = (ctrl.x + (dirX / len) * jukeDist).coerceIn(24f, PitchConfig.WIDTH - 24f)
        val newY = (ctrl.y + (dirY / len) * jukeDist).coerceIn(26f, PitchConfig.HEIGHT - 26f)

        val updatedPlayers = state.players.toMutableList()
        var stunnedCount = 0
        for (i in updatedPlayers.indices) {
            val p = updatedPlayers[i]
            if (p.team == TeamSide.RIVAL && p.role == PlayerRole.RIVAL_AI &&
                hypot(p.x - ctrl.x, p.y - ctrl.y) <= stunRadius
            ) {
                updatedPlayers[i] = p.copy(stunTimer = if (hasElastico) 0.95f else 0.65f)
                stunnedCount++
            }
        }

        // Roulette 360 scoops loose balls within 44f mid-spin
        var nextBall = state.ball
        if (hasRoulette && nextBall.ownerId == null && hypot(nextBall.x - newX, nextBall.y - newY) < 46f) {
            nextBall = nextBall.copy(
                ownerId = ctrl.id,
                lastTouchTeam = TeamSide.BLUE_LOCK,
                lastTouchPlayerId = ctrl.id,
                pickupCooldown = 0.1f
            )
        }

        val ctrlIdx = updatedPlayers.indexOfFirst { it.id == ctrl.id }
        if (ctrlIdx >= 0) {
            updatedPlayers[ctrlIdx] = updatedPlayers[ctrlIdx].copy(
                x = newX,
                y = newY,
                dribbleTimer = 0.28f,
                dribbleCooldown = cooldown,
                dribbleArmorTimer = armorDur,
                facingRight = dirX >= 0f
            )
        }

        val burst = state.particles.toMutableList()
        val particleColor = if (hasElastico) FlowGold else if (hasRoulette) EgoCyan else striker.auraColor
        repeat(12) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 70f + Random.nextFloat() * 110f
            burst += PixelParticle(
                x = ctrl.x,
                y = ctrl.y - 6f,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd,
                life = 0.30f,
                maxLife = 0.30f,
                size = 5.5f,
                color = particleColor,
                kind = ParticleKind.PUZZLE_SHARD
            )
        }

        sound.playDribble()
        val egoGain = (10f + stunnedCount * 6f) * (if (hasMetavision) 1.35f else 1f)
        val cutInBanner = when {
            stunnedCount > 0 && hasElastico -> CutInBanner("ELASTICO FEINT!", "ANKLE BREAKER x$stunnedCount", FlowGold, 0.9f, 0.9f)
            stunnedCount > 0 && hasRoulette -> CutInBanner("ROULETTE 360!", "SPIN EVASION!", EgoCyan, 0.9f, 0.9f)
            stunnedCount > 0 -> CutInBanner("EGO DRIBBLE!", "PAST THE DEFENDER!", striker.auraColor, 0.85f, 0.85f)
            else -> state.cutIn
        }

        return state.copy(
            egoGauge = if (state.isFlowActive) state.egoGauge else (state.egoGauge + egoGain).coerceAtMost(100f),
            screenShake = if (stunnedCount > 0) 4f else state.screenShake,
            players = updatedPlayers,
            ball = nextBall,
            particles = burst,
            cutIn = cutInBanner,
            stats = state.stats.copy(
                dribblesCompleted = state.stats.dribblesCompleted + 1,
                egoScore = state.stats.egoScore + 60 + stunnedCount * 40
            )
        )
    }

    fun triggerDashOrTackle(state: MatchState, input: InputSnapshot): MatchState {
        if (state.phase != MatchPhase.PLAYING) return state
        val ctrl = state.players.firstOrNull { it.isControlled } ?: return state
        if (ctrl.dashCooldown > 0f || ctrl.stunTimer > 0f) return state

        val striker = ctrl.strikerProfile ?: state.selectedStriker
        val isMonster = striker.weaponType == WeaponType.ELASTICO_BLITZ
        val hasPredatorDash = SkillId.PREDATOR_DASH in state.equippedSkills
        val hasMagnet = SkillId.SHADOW_MAGNET in state.equippedSkills
        val dashDuration = if (isMonster) 0.34f else 0.24f
        val baseCd = if (state.isFlowActive) 0.52f else 0.95f
        val cooldown = if (hasPredatorDash) baseCd * 0.70f else baseCd

        val ball = state.ball
        val updatedPlayers = state.players.toMutableList()
        var nextBall = ball
        var nextStats = state.stats
        var egoGain = 0f
        var shake = state.screenShake
        val burst = state.particles.toMutableList()

        // Check if stealing from rival ball carrier!
        val rivalOwnerIdx = updatedPlayers.indexOfFirst {
            it.id == ball.ownerId && it.team == TeamSide.RIVAL
        }
        val stealRange = (if (isMonster) 64f else 52f) *
            (if (hasPredatorDash) 1.2f else 1f) *
            (if (hasMagnet) 1.3f else 1f)
        if (rivalOwnerIdx >= 0) {
            val rival = updatedPlayers[rivalOwnerIdx]
            if (hypot(rival.x - ctrl.x, rival.y - ctrl.y) <= stealRange) {
                updatedPlayers[rivalOwnerIdx] = rival.copy(stunTimer = 0.85f)
                nextBall = ball.copy(
                    ownerId = ctrl.id,
                    lastTouchTeam = TeamSide.BLUE_LOCK,
                    lastTouchPlayerId = ctrl.id,
                    pickupCooldown = 0.12f
                )
                nextStats = nextStats.copy(
                    tacklesWon = nextStats.tacklesWon + 1,
                    egoScore = nextStats.egoScore + 80
                )
                egoGain = 15f
                shake = 5f
                sound.playTackle()
            } else {
                sound.playDash()
            }
        } else {
            sound.playDash()
        }

        // Monster Dribble stuns any nearby rivals during dash!
        if (isMonster) {
            for (i in updatedPlayers.indices) {
                val p = updatedPlayers[i]
                if (p.team == TeamSide.RIVAL && p.role == PlayerRole.RIVAL_AI &&
                    hypot(p.x - ctrl.x, p.y - ctrl.y) < 62f
                ) {
                    updatedPlayers[i] = p.copy(stunTimer = 0.8f)
                }
            }
        }

        val ctrlIdx = updatedPlayers.indexOfFirst { it.id == ctrl.id }
        if (ctrlIdx >= 0) {
            val facing = if (abs(input.moveX) > 0.1f) input.moveX > 0 else ctrl.facingRight
            updatedPlayers[ctrlIdx] = updatedPlayers[ctrlIdx].copy(
                dashTimer = dashDuration,
                dashCooldown = cooldown,
                facingRight = facing
            )
        }

        repeat(8) {
            burst += PixelParticle(
                x = ctrl.x,
                y = ctrl.y,
                vx = (Random.nextFloat() - 0.5f) * 90f,
                vy = (Random.nextFloat() - 0.5f) * 90f,
                life = 0.25f,
                maxLife = 0.25f,
                size = 5f,
                color = striker.auraColor,
                kind = ParticleKind.DUST
            )
        }

        return state.copy(
            egoGauge = if (state.isFlowActive) state.egoGauge else (state.egoGauge + egoGain).coerceAtMost(100f),
            screenShake = shake,
            players = updatedPlayers,
            ball = nextBall,
            particles = burst,
            stats = nextStats
        )
    }

    fun triggerFlow(state: MatchState): MatchState {
        if (state.phase != MatchPhase.PLAYING || state.isFlowActive || state.egoGauge < 99.5f) {
            return state
        }
        sound.playFlowAwaken()
        val striker = state.selectedStriker
        val flowDuration = if (SkillId.EMPEROR_FLOW in state.equippedSkills) 11.0f else 8.0f
        val ctrl = state.players.firstOrNull { it.isControlled }
        val burst = state.particles.toMutableList()
        if (ctrl != null) {
            repeat(26) {
                val angle = Random.nextFloat() * 2f * PI.toFloat()
                val spd = 90f + Random.nextFloat() * 190f
                burst += PixelParticle(
                    x = ctrl.x,
                    y = ctrl.y - 8f,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    life = 0.55f,
                    maxLife = 0.55f,
                    size = 7f,
                    color = striker.auraColor,
                    kind = ParticleKind.PUZZLE_SHARD
                )
            }
        }
        return state.copy(
            egoGauge = 0f,
            isFlowActive = true,
            flowTimer = flowDuration,
            screenShake = 10f,
            particles = burst,
            stats = state.stats.copy(
                flowActivations = state.stats.flowActivations + 1,
                egoScore = state.stats.egoScore + 200
            ),
            cutIn = CutInBanner(
                title = "FLOW AWAKENED!",
                subtitle = "${striker.codeName}: ${striker.weaponName}",
                accentColor = striker.auraColor,
                timer = 1.4f,
                maxTimer = 1.4f
            )
        )
    }

    // --- Online Guest Actions (Executed authoritatively on Host) ---

    fun applyGuestAction(
        state: MatchState,
        action: OnlineActionType,
        guestInput: InputSnapshot
    ): MatchState {
        if (state.phase != MatchPhase.PLAYING) return state
        val guest = state.players.firstOrNull { it.role == PlayerRole.RIVAL_USER } ?: return state
        val ball = state.ball

        return when (action) {
            OnlineActionType.NONE, OnlineActionType.SHOOT_PRESS -> state

            OnlineActionType.SHOOT_RELEASE -> {
                val hasBall = ball.ownerId == guest.id
                val distToBall = hypot(guest.x - ball.x, guest.y - ball.y)
                val canVolley = !hasBall && ball.ownerId == null && distToBall < 60f
                if (!hasBall && !canVolley) return state

                val striker = guest.strikerProfile ?: StrikerRoster.byId(StrikerId.RIN)
                val targetX = -10f
                val aimOffsetY = guestInput.moveY * 92f
                val targetY = (PitchConfig.GOAL_CENTER_Y + aimOffsetY).coerceIn(
                    PitchConfig.GOAL_TOP + 12f,
                    PitchConfig.GOAL_BOTTOM - 12f
                )
                val dx = targetX - ball.x
                val dy = targetY - ball.y
                val len = hypot(dx, dy).coerceAtLeast(1f)
                val speed = (610f + striker.shotStat * 15f) * (if (canVolley) 1.18f else 1f)
                val spin = if (striker.weaponType == WeaponType.TRIVELA_CURVE) {
                    if (ball.y < PitchConfig.GOAL_CENTER_Y) -320f else 320f
                } else 0f

                sound.playPowerShot()
                val updatedPlayers = state.players.map {
                    if (it.id == guest.id) it.copy(kickAnimTimer = 0.28f, facingRight = false) else it
                }
                state.copy(
                    screenShake = if (canVolley) 7f else 3f,
                    players = updatedPlayers,
                    ball = ball.copy(
                        ownerId = null,
                        pickupCooldown = 0.22f,
                        vx = (dx / len) * speed,
                        vy = (dy / len) * speed,
                        vz = 75f,
                        spin = spin,
                        lastTouchTeam = TeamSide.RIVAL,
                        lastTouchPlayerId = guest.id,
                        isSuperShot = canVolley,
                        isDirectShotEligible = false,
                        trailColor = RivalCrimson
                    ),
                    cutIn = if (canVolley) {
                        CutInBanner("RIVAL VOLLEY!", "${guest.name} STRIKES!", RivalCrimson, 0.95f, 0.95f)
                    } else state.cutIn
                )
            }

            OnlineActionType.DRIBBLE -> {
                if (guest.dribbleCooldown > 0f || guest.stunTimer > 0f) return state
                val dirX = if (abs(guestInput.moveX) > 0.1f) guestInput.moveX else if (guest.facingRight) 1f else -1f
                val dirY = if (abs(guestInput.moveY) > 0.1f) guestInput.moveY else if (guest.y > PitchConfig.GOAL_CENTER_Y) -0.5f else 0.5f
                val len = hypot(dirX, dirY).coerceAtLeast(1f)
                val newX = (guest.x + (dirX / len) * 28f).coerceIn(24f, PitchConfig.WIDTH - 24f)
                val newY = (guest.y + (dirY / len) * 28f).coerceIn(26f, PitchConfig.HEIGHT - 26f)

                val updated = state.players.map { p ->
                    when {
                        p.id == guest.id -> p.copy(
                            x = newX,
                            y = newY,
                            dribbleTimer = 0.28f,
                            dribbleCooldown = 0.78f,
                            dribbleArmorTimer = 0.4f,
                            facingRight = dirX >= 0f
                        )
                        p.team == TeamSide.BLUE_LOCK && p.role != PlayerRole.GOALKEEPER &&
                            hypot(p.x - guest.x, p.y - guest.y) <= 62f -> p.copy(stunTimer = 0.65f)
                        else -> p
                    }
                }
                sound.playDribble()
                state.copy(players = updated)
            }

            OnlineActionType.DASH -> {
                if (guest.dashCooldown > 0f || guest.stunTimer > 0f) return state
                var nextBall = ball
                val updated = state.players.toMutableList()
                val blueOwnerIdx = updated.indexOfFirst { it.id == ball.ownerId && it.team == TeamSide.BLUE_LOCK }
                if (blueOwnerIdx >= 0) {
                    val carrier = updated[blueOwnerIdx]
                    if (hypot(carrier.x - guest.x, carrier.y - guest.y) <= 56f) {
                        updated[blueOwnerIdx] = carrier.copy(stunTimer = 0.75f)
                        nextBall = ball.copy(
                            ownerId = guest.id,
                            lastTouchTeam = TeamSide.RIVAL,
                            lastTouchPlayerId = guest.id,
                            pickupCooldown = 0.12f
                        )
                        sound.playTackle()
                    } else {
                        sound.playDash()
                    }
                } else {
                    sound.playDash()
                }
                val gIdx = updated.indexOfFirst { it.id == guest.id }
                if (gIdx >= 0) {
                    val facing = if (abs(guestInput.moveX) > 0.1f) guestInput.moveX > 0 else guest.facingRight
                    updated[gIdx] = updated[gIdx].copy(dashTimer = 0.26f, dashCooldown = 0.9f, facingRight = facing)
                }
                state.copy(players = updated, ball = nextBall)
            }

            OnlineActionType.PASS -> {
                val rivalMates = state.players.filter {
                    it.team == TeamSide.RIVAL && it.role != PlayerRole.GOALKEEPER && it.id != guest.id
                }
                if (ball.ownerId == guest.id) {
                    val target = rivalMates.firstOrNull()
                    val dx = if (target != null) (target.x - ball.x) else (if (abs(guestInput.moveX) > 0.1f) guestInput.moveX else -1f)
                    val dy = if (target != null) (target.y - ball.y) else guestInput.moveY
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val spd = if (target != null) 580f else 390f
                    sound.playPass()
                    state.copy(
                        ball = ball.copy(
                            ownerId = null,
                            pickupCooldown = 0.18f,
                            vx = (dx / len) * spd,
                            vy = (dy / len) * spd,
                            vz = 38f,
                            lastTouchTeam = TeamSide.RIVAL,
                            lastTouchPlayerId = guest.id,
                            trailColor = RivalCrimson
                        )
                    )
                } else {
                    val mateOwner = state.players.firstOrNull {
                        it.id == ball.ownerId && it.team == TeamSide.RIVAL && it.id != guest.id
                    } ?: return state
                    val dx = guest.x - ball.x
                    val dy = guest.y - ball.y
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    sound.playPass()
                    state.copy(
                        ball = ball.copy(
                            ownerId = null,
                            pickupCooldown = 0.18f,
                            vx = (dx / len) * 580f,
                            vy = (dy / len) * 580f,
                            vz = 40f,
                            lastTouchTeam = TeamSide.RIVAL,
                            lastTouchPlayerId = mateOwner.id,
                            trailColor = RivalCrimson
                        )
                    )
                }
            }

            OnlineActionType.FLOW -> {
                sound.playFlowAwaken()
                val updated = state.players.map {
                    if (it.id == guest.id) it.copy(dashTimer = 0.65f) else it
                }
                state.copy(
                    players = updated,
                    cutIn = CutInBanner("RIVAL FLOW!", "${guest.name} SURGES!", RivalCrimson, 1.0f, 1.0f)
                )
            }
        }
    }

    fun buildGuestRenderState(
        online: OnlineMatch,
        guestEquippedSkills: Set<SkillId>,
        guestChargingShot: Boolean,
        guestShotCharge: Float
    ): MatchState {
        val hostStriker = StrikerRoster.byId(online.parsedHostStriker())
        val guestStriker = StrikerRoster.byId(online.parsedGuestStriker())
        val onlineMode = online.parsedMode()
        val baseMode = if (onlineMode == OnlineMatchMode.ONLINE_2V2) MatchMode.VOLLEY_DUEL else MatchMode.SELECTION_3V3

        val ballX = online.ballX.toFloat()
        val ballY = online.ballY.toFloat()
        val keeperBlueY = ballY.coerceIn(PitchConfig.GOAL_TOP + 22f, PitchConfig.GOAL_BOTTOM - 22f)
        val keeperRivalY = ballY.coerceIn(PitchConfig.GOAL_TOP + 22f, PitchConfig.GOAL_BOTTOM - 22f)
        val ownerSide = online.parsedBallOwnerSide()
        val ownerId = when (ownerSide) {
            TeamSide.BLUE_LOCK -> 1
            TeamSide.RIVAL -> 4
            null -> null
        }

        val players = mutableListOf(
            PlayerEntity(
                id = 1,
                team = TeamSide.BLUE_LOCK,
                role = PlayerRole.USER_STRIKER,
                name = online.hostName,
                jerseyNumber = hostStriker.jerseyNumber,
                x = online.hostX.toFloat(),
                y = online.hostY.toFloat(),
                vx = online.hostVx.toFloat(),
                vy = online.hostVy.toFloat(),
                facingRight = online.hostFacingRight,
                isControlled = false,
                hairColor = hostStriker.hairColor,
                hairShade = hostStriker.hairShade,
                jerseyPrimary = hostStriker.jerseyPrimary,
                jerseyAccent = hostStriker.jerseyAccent,
                auraColor = hostStriker.auraColor,
                homeX = 860f,
                homeY = PitchConfig.GOAL_CENTER_Y,
                skinColor = hostStriker.skinColor,
                hairStyle = hostStriker.hairStyle,
                strikerProfile = hostStriker
            ),
            PlayerEntity(
                id = 3,
                team = TeamSide.BLUE_LOCK,
                role = PlayerRole.GOALKEEPER,
                name = "GAGAMARU",
                jerseyNumber = 99,
                x = 46f,
                y = keeperBlueY,
                facingRight = true,
                hairColor = Color(0xFF2B221D),
                hairShade = Color(0xFF7B6148),
                jerseyPrimary = Color(0xFF0E7C7B),
                jerseyAccent = FlowGold,
                auraColor = EgoCyan,
                homeX = 46f,
                homeY = PitchConfig.GOAL_CENTER_Y,
                hairStyle = HairStyle.KEEPER_BAND
            ),
            PlayerEntity(
                id = 4,
                team = TeamSide.RIVAL,
                role = PlayerRole.RIVAL_USER,
                name = online.guestName ?: guestStriker.codeName,
                jerseyNumber = guestStriker.jerseyNumber,
                x = online.guestX.toFloat(),
                y = online.guestY.toFloat(),
                vx = online.guestVx.toFloat(),
                vy = online.guestVy.toFloat(),
                facingRight = online.guestFacingRight,
                isControlled = true,
                hairColor = guestStriker.hairColor,
                hairShade = guestStriker.hairShade,
                jerseyPrimary = Color(0xFF8A1030),
                jerseyAccent = guestStriker.auraColor,
                auraColor = RivalCrimson,
                homeX = 740f,
                homeY = PitchConfig.GOAL_CENTER_Y,
                skinColor = guestStriker.skinColor,
                hairStyle = guestStriker.hairStyle,
                strikerProfile = guestStriker
            ),
            PlayerEntity(
                id = 6,
                team = TeamSide.RIVAL,
                role = PlayerRole.GOALKEEPER,
                name = "GK-GEN",
                jerseyNumber = 1,
                x = PitchConfig.WIDTH - 46f,
                y = keeperRivalY,
                facingRight = false,
                hairColor = Color(0xFF3A1A28),
                hairShade = Color(0xFF7B3252),
                jerseyPrimary = Color(0xFF3E1426),
                jerseyAccent = RivalCrimson,
                auraColor = RivalCrimson,
                homeX = PitchConfig.WIDTH - 46f,
                homeY = PitchConfig.GOAL_CENTER_Y,
                hairStyle = HairStyle.KEEPER_BAND
            )
        )

        if (onlineMode == OnlineMatchMode.ONLINE_2V2) {
            val ally = StrikerRoster.all.first { it.id != hostStriker.id }
            players += PlayerEntity(
                id = 2,
                team = TeamSide.BLUE_LOCK,
                role = PlayerRole.ALLY_AI,
                name = ally.codeName,
                jerseyNumber = ally.jerseyNumber,
                x = (ballX - 180f).coerceIn(240f, PitchConfig.WIDTH - 340f),
                y = 260f,
                facingRight = true,
                hairColor = ally.hairColor,
                hairShade = ally.hairShade,
                jerseyPrimary = ally.jerseyPrimary,
                jerseyAccent = ally.jerseyAccent,
                auraColor = ally.auraColor,
                homeX = 840f,
                homeY = 230f,
                skinColor = ally.skinColor,
                hairStyle = ally.hairStyle,
                strikerProfile = ally
            )
            players += PlayerEntity(
                id = 5,
                team = TeamSide.RIVAL,
                role = PlayerRole.RIVAL_AI,
                name = "NIKO",
                jerseyNumber = 25,
                x = (ballX + 180f).coerceIn(320f, PitchConfig.WIDTH - 240f),
                y = 640f,
                facingRight = false,
                hairColor = Color(0xFF28121E),
                hairShade = Color(0xFF5A2541),
                jerseyPrimary = Color(0xFF8A1030),
                jerseyAccent = PixelWhite,
                auraColor = RivalCrimson,
                homeX = 880f,
                homeY = 650f,
                hairStyle = HairStyle.NAGI_MOP
            )
        }

        val cutInBanner = online.cutInTitle?.takeIf { it.isNotBlank() }?.let { title ->
            CutInBanner(
                title = title,
                subtitle = "ONLINE PVP",
                accentColor = if ("RIVAL" in title) RivalCrimson else EgoCyan,
                timer = 0.8f,
                maxTimer = 0.8f
            )
        }

        return MatchState(
            mode = baseMode,
            difficulty = OpponentDifficulty.MEDIUM,
            selectedStriker = guestStriker,
            guestStriker = hostStriker,
            isOnlineMatch = true,
            equippedSkills = guestEquippedSkills,
            phase = online.parsedPhase(),
            timeRemaining = online.timeRemaining.toFloat(),
            blueScore = online.blueScore,
            rivalScore = online.rivalScore,
            egoGauge = 45f,
            isChargingShot = guestChargingShot,
            shotCharge = guestShotCharge,
            players = players,
            ball = BallEntity(
                x = ballX,
                y = ballY,
                z = online.ballZ.toFloat(),
                vx = online.ballVx.toFloat(),
                vy = online.ballVy.toFloat(),
                ownerId = ownerId,
                lastTouchTeam = ownerSide,
                trailColor = if (ownerSide == TeamSide.RIVAL) RivalCrimson else EgoCyan
            ),
            cutIn = cutInBanner
        )
    }
}
