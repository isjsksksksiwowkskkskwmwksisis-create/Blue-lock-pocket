package com.example.game.online

import androidx.annotation.Keep
import com.example.game.model.MatchMode
import com.example.game.model.MatchPhase
import com.example.game.model.StrikerId
import com.example.game.model.TeamSide
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

@Keep
@IgnoreExtraProperties
data class UserStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "STRIKER",
    val wins: Int = 0,
    val losses: Int = 0,
    val goalsScored: Int = 0,
    val matchesPlayed: Int = 0,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
)

enum class OnlineMatchMode(
    val title: String,
    val tag: String,
    val subtitle: String,
    val alliesCount: Int,
    val rivalsCount: Int,
    val durationSeconds: Int,
    val targetGoals: Int
) {
    ONLINE_1V1(
        title = "ONLINE 1V1 DUEL",
        tag = "PVP 1V1",
        subtitle = "Pure 1v1 striker clash + keepers. First to 3 goals or 90s!",
        alliesCount = 1,
        rivalsCount = 1,
        durationSeconds = 90,
        targetGoals = 3
    ),
    ONLINE_2V2(
        title = "ONLINE 2V2 BLITZ",
        tag = "PVP 2V2",
        subtitle = "2v2 online showdown with AI wingers & keepers!",
        alliesCount = 2,
        rivalsCount = 2,
        durationSeconds = 90,
        targetGoals = 3
    )
}

enum class OnlineActionType {
    NONE,
    SHOOT_PRESS,
    SHOOT_RELEASE,
    DRIBBLE,
    PASS,
    DASH,
    FLOW
}

@Keep
@IgnoreExtraProperties
data class OnlineMatch(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "HOST",
    val hostStrikerId: String = StrikerId.YOICHI.name,
    val guestUid: String? = null,
    val guestName: String? = null,
    val guestStrikerId: String? = null,
    val roomCode: String = "",
    val mode: String = OnlineMatchMode.ONLINE_1V1.name,
    val status: String = "waiting",
    val memberUids: List<String> = emptyList(),
    val blueScore: Int = 0,
    val rivalScore: Int = 0,
    val timeRemaining: Double = 90.0,
    val phase: String = MatchPhase.KICKOFF.name,
    val hostX: Double = 700.0,
    val hostY: Double = 450.0,
    val hostVx: Double = 0.0,
    val hostVy: Double = 0.0,
    val hostFacingRight: Boolean = true,
    val guestX: Double = 900.0,
    val guestY: Double = 450.0,
    val guestVx: Double = 0.0,
    val guestVy: Double = 0.0,
    val guestFacingRight: Boolean = false,
    val guestActionSeq: Long = 0L,
    val guestActionType: String = OnlineActionType.NONE.name,
    val guestInputX: Double = 0.0,
    val guestInputY: Double = 0.0,
    val ballX: Double = 800.0,
    val ballY: Double = 450.0,
    val ballZ: Double = 0.0,
    val ballVx: Double = 0.0,
    val ballVy: Double = 0.0,
    val ballOwnerSide: String = "NONE",
    val cutInTitle: String? = null,
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    fun parsedMode(): OnlineMatchMode =
        OnlineMatchMode.entries.firstOrNull { it.name == mode } ?: OnlineMatchMode.ONLINE_1V1

    fun parsedHostStriker(): StrikerId =
        StrikerId.entries.firstOrNull { it.name == hostStrikerId } ?: StrikerId.YOICHI

    fun parsedGuestStriker(): StrikerId =
        StrikerId.entries.firstOrNull { it.name == guestStrikerId } ?: StrikerId.RIN

    fun parsedPhase(): MatchPhase =
        MatchPhase.entries.firstOrNull { it.name == phase } ?: MatchPhase.PLAYING

    fun parsedGuestAction(): OnlineActionType =
        OnlineActionType.entries.firstOrNull { it.name == guestActionType } ?: OnlineActionType.NONE

    fun parsedBallOwnerSide(): TeamSide? =
        when (ballOwnerSide) {
            TeamSide.BLUE_LOCK.name -> TeamSide.BLUE_LOCK
            TeamSide.RIVAL.name -> TeamSide.RIVAL
            else -> null
        }
}

sealed interface OnlineUiState<out T> {
    data object Loading : OnlineUiState<Nothing>
    data class Success<T>(val data: T) : OnlineUiState<T>
    data class Error(val message: String) : OnlineUiState<Nothing>
}

fun MatchMode.toOnlineFallback(): OnlineMatchMode =
    if (alliesCount >= 2) OnlineMatchMode.ONLINE_2V2 else OnlineMatchMode.ONLINE_1V1
