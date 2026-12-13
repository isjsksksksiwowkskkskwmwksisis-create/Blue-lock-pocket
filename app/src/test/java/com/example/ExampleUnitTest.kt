package com.example

import com.example.game.audio.RetroSoundEngine
import com.example.game.engine.InputSnapshot
import com.example.game.engine.PitchConfig
import com.example.game.engine.SoccerEngine
import com.example.game.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun soccerEngine_kickoffAndDirectShot() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)
        val yoichi = StrikerRoster.all.first()
        var state = engine.createInitialState(yoichi, MatchMode.SELECTION_3V3)
        assertEquals(MatchPhase.KICKOFF, state.phase)

        repeat(40) {
            state = engine.step(state, InputSnapshot(1f, 0f), 0.04f)
        }
        assertEquals(MatchPhase.PLAYING, state.phase)

        val ctrl = state.players.first { it.isControlled }
        state = state.copy(
            ball = state.ball.copy(x = ctrl.x + 24f, y = ctrl.y, ownerId = null)
        )
        state = engine.releaseShot(state, InputSnapshot(1f, 0f))
        assertTrue(state.ball.vx > 400f)
        assertEquals(1, state.stats.directShots)
        assertEquals("DIRECT SHOT!", state.cutIn?.title)
    }

    @Test
    fun soccerEngine_dribbleFeintStunsNearbyRivalAndRespectsElasticoSkill() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)
        var state = engine.createInitialState(
            striker = StrikerRoster.all.first(),
            mode = MatchMode.SELECTION_3V3,
            equippedSkills = setOf(SkillId.ELASTICO_FEINT)
        ).copy(phase = MatchPhase.PLAYING)

        val ctrl = state.players.first { it.isControlled }
        // Place rival 70f away (inside Elastico 84f radius, outside base 58f)
        val updatedPlayers = state.players.map {
            if (it.team == TeamSide.RIVAL && it.role == PlayerRole.RIVAL_AI) {
                it.copy(x = ctrl.x + 70f, y = ctrl.y)
            } else it
        }
        state = state.copy(players = updatedPlayers)
        state = engine.triggerDribble(state, InputSnapshot(1f, 0f))

        assertEquals(1, state.stats.dribblesCompleted)
        assertEquals("ELASTICO FEINT!", state.cutIn?.title)
        assertTrue(state.players.any { it.team == TeamSide.RIVAL && it.stunTimer > 0f })
    }

    @Test
    fun soccerEngine_flowAwakensAtFullGaugeAndExtendsWithEmperorFlow() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)
        var state = engine.createInitialState(
            striker = StrikerRoster.all[1],
            mode = MatchMode.VOLLEY_DUEL,
            equippedSkills = setOf(SkillId.EMPEROR_FLOW)
        ).copy(phase = MatchPhase.PLAYING, egoGauge = 100f)

        state = engine.triggerFlow(state)
        assertTrue(state.isFlowActive)
        assertEquals(11.0f, state.flowTimer)
        assertEquals(0f, state.egoGauge)
        assertEquals("FLOW AWAKENED!", state.cutIn?.title)
    }

    @Test
    fun soccerEngine_goalScoresForBlueLockAndRewardsCoins() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)
        var state = engine.createInitialState(StrikerRoster.all[0], MatchMode.SELECTION_3V3)
            .copy(phase = MatchPhase.PLAYING)
        state = state.copy(
            ball = state.ball.copy(
                x = PitchConfig.WIDTH + 8f,
                y = PitchConfig.GOAL_CENTER_Y,
                ownerId = null,
                vx = 300f
            )
        )
        state = engine.step(state, InputSnapshot(), 0.016f)
        assertEquals(1, state.blueScore)
        assertEquals(MatchPhase.GOAL_CELEBRATION, state.phase)
        assertTrue(SkillCatalog.calculateMatchReward(state) >= 335)
    }

    @Test
    fun rosterAndPitch_supportEightBlueLockersAndLargerMap() {
        assertEquals(8, StrikerRoster.all.size)
        assertEquals(8, StrikerRoster.all.map { it.id }.toSet().size)
        assertEquals(1600f, PitchConfig.WIDTH)
        assertEquals(900f, PitchConfig.HEIGHT)
    }

    @Test
    fun soccerEngine_neverSwitchesControlledPlayerOnPassOrCall() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)
        val nagi = StrikerRoster.byId(StrikerId.NAGI)
        val initial = engine.createInitialState(nagi, MatchMode.SELECTION_3V3)
            .copy(phase = MatchPhase.PLAYING)

        val user = initial.players.first { it.role == PlayerRole.USER_STRIKER }
        val ally = initial.players.first { it.role == PlayerRole.ALLY_AI }
        assertTrue(user.isControlled)

        // User passes to ally: user must remain the sole controlled player
        val withUserBall = initial.copy(ball = initial.ball.copy(ownerId = user.id))
        val afterPass = engine.triggerPassOrSwitch(withUserBall, InputSnapshot(1f, 0f))
        assertEquals(user.id, afterPass.players.single { it.isControlled }.id)
        assertEquals(null, afterPass.ball.ownerId)
        assertEquals(1, afterPass.stats.passesCompleted)

        // Ally holds ball and user presses CALL: ally passes to user, control stays locked to user
        val withAllyBall = afterPass.copy(ball = afterPass.ball.copy(ownerId = ally.id, x = ally.x, y = ally.y))
        val afterCall = engine.triggerPassOrSwitch(withAllyBall, InputSnapshot())
        assertEquals(user.id, afterCall.players.single { it.isControlled }.id)
        assertEquals(null, afterCall.ball.ownerId)
        assertTrue(afterCall.ball.isDirectShotEligible)

        // Rival holds ball and user presses button: never switches to another teammate
        val rival = initial.players.first { it.role == PlayerRole.RIVAL_AI }
        val withRivalBall = afterCall.copy(ball = afterCall.ball.copy(ownerId = rival.id))
        val afterNoOp = engine.triggerPassOrSwitch(withRivalBall, InputSnapshot())
        assertEquals(user.id, afterNoOp.players.single { it.isControlled }.id)
    }

    @Test
    fun shopAndStrikers_haveTwelveSkillsAndDistinctHairstyles() {
        assertEquals(12, SkillCatalog.all.size)
        assertEquals(4, SkillCatalog.all.count { it.category == SkillCategory.DRIBBLE })
        assertEquals(4, SkillCatalog.all.count { it.category == SkillCategory.SHOOT })
        assertEquals(4, SkillCatalog.all.count { it.category == SkillCategory.FLOW })
        assertEquals(8, StrikerRoster.all.map { it.hairStyle }.toSet().size)
    }

    @Test
    fun difficultyAndNewSkills_scaleRivalSpeedAndShotSpin() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)

        val easy = engine.createInitialState(
            StrikerRoster.all[0],
            MatchMode.SELECTION_3V3,
            difficulty = OpponentDifficulty.EASY
        ).copy(phase = MatchPhase.PLAYING)
        val hard = engine.createInitialState(
            StrikerRoster.all[0],
            MatchMode.SELECTION_3V3,
            equippedSkills = setOf(SkillId.GOLDEN_ZONE_CURL, SkillId.PHANTOM_STEP),
            difficulty = OpponentDifficulty.HARD
        ).copy(phase = MatchPhase.PLAYING)

        val steppedEasy = engine.step(easy, InputSnapshot(), 0.03f)
        val steppedHard = engine.step(hard, InputSnapshot(), 0.03f)
        val easyRivalSpeed = kotlin.math.hypot(
            steppedEasy.players.first { it.role == PlayerRole.RIVAL_AI }.vx,
            steppedEasy.players.first { it.role == PlayerRole.RIVAL_AI }.vy
        )
        val hardRivalSpeed = kotlin.math.hypot(
            steppedHard.players.first { it.role == PlayerRole.RIVAL_AI }.vx,
            steppedHard.players.first { it.role == PlayerRole.RIVAL_AI }.vy
        )
        assertTrue(hardRivalSpeed > easyRivalSpeed)

        // Golden Zone Curl applies spin on shot
        val ctrl = hard.players.first { it.isControlled }
        val shootingState = hard.copy(
            ball = hard.ball.copy(ownerId = ctrl.id, x = ctrl.x + 18f, y = 200f),
            shotCharge = 0.7f
        )
        val shot = engine.releaseShot(shootingState, InputSnapshot(1f, 0f))
        assertEquals(280f, shot.ball.spin)

        // Hard difficulty rewards more Ego Coins than Easy
        val easyWin = easy.copy(blueScore = 3, rivalScore = 1)
        val hardWin = hard.copy(blueScore = 3, rivalScore = 1)
        assertTrue(SkillCatalog.calculateMatchReward(hardWin) > SkillCatalog.calculateMatchReward(easyWin))
    }

    @Test
    fun soccerEngine_onlinePvpDrivesGuestAndBuildsGuestRenderState() {
        val sound = RetroSoundEngine().apply { isMuted = true }
        val engine = SoccerEngine(sound)
        val hostStriker = StrikerRoster.byId(StrikerId.YOICHI)
        val guestStriker = StrikerRoster.byId(StrikerId.RIN)

        var state = engine.createOnlineInitialState(
            hostStriker = hostStriker,
            guestStriker = guestStriker,
            onlineMode = com.example.game.online.OnlineMatchMode.ONLINE_1V1
        ).copy(phase = MatchPhase.PLAYING)

        val beforeGuestX = state.players.first { it.role == PlayerRole.RIVAL_USER }.x
        state = engine.step(state, InputSnapshot(1f, 0f), 0.04f, guestInput = InputSnapshot(-1f, 0f))
        val guest = state.players.first { it.role == PlayerRole.RIVAL_USER }
        assertTrue(guest.x < beforeGuestX)

        // Guest shoots toward left goal (x < 0)
        val guestWithBall = state.copy(ball = state.ball.copy(ownerId = guest.id, x = guest.x - 16f, y = guest.y))
        val afterGuestShot = engine.applyGuestAction(
            guestWithBall,
            com.example.game.online.OnlineActionType.SHOOT_RELEASE,
            InputSnapshot(-1f, 0f)
        )
        assertTrue(afterGuestShot.ball.vx < -400f)

        // Guest client render state marks Guest's RIVAL_USER as controlled for camera tracking
        val remote = com.example.game.online.OnlineMatch(
            hostUid = "h1",
            hostName = "ISAGI",
            hostStrikerId = StrikerId.YOICHI.name,
            guestUid = "g1",
            guestName = "RIN",
            guestStrikerId = StrikerId.RIN.name,
            roomCode = "EGO777",
            mode = com.example.game.online.OnlineMatchMode.ONLINE_2V2.name,
            status = "playing"
        )
        val guestView = engine.buildGuestRenderState(remote, emptySet(), false, 0f)
        assertEquals(TeamSide.RIVAL, guestView.players.single { it.isControlled }.team)
        assertEquals(6, guestView.players.size)
    }
}
