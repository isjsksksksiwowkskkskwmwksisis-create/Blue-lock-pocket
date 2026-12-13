package com.example.game.online

import android.content.Context
import com.example.R
import com.example.game.model.MatchPhase
import com.example.game.model.MatchState
import com.example.game.model.PlayerRole
import com.example.game.model.StrikerId
import com.example.game.model.TeamSide
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class OnlineMatchRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private val usersCol get() = db.collection("users")
    private val matchesCol get() = db.collection("online_matches")

    fun sanitizeDisplayName(rawName: String?): String {
        val cleaned = rawName
            ?.substringBefore("@")
            ?.replace(Regex("[^A-Za-z0-9 _-]"), "")
            ?.trim()
            ?.take(24)
        return if (cleaned.isNullOrEmpty()) "STRIKER" else cleaned.uppercase()
    }

    fun observeUserStats(uid: String): Flow<OnlineUiState<UserStats>> {
        return usersCol.document(uid)
            .snapshots(MetadataChanges.INCLUDE)
            .map<DocumentSnapshot, OnlineUiState<UserStats>> { snap ->
                val stats = if (snap.exists()) {
                    snap.toObject(UserStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: UserStats(userId = uid)
                } else {
                    UserStats(userId = uid)
                }
                OnlineUiState.Success(stats)
            }
            .catch { error ->
                if (error is CancellationException && error.unwrapFirestoreException() == null) {
                    throw error
                }
                val fsErr = error.unwrapFirestoreException()
                val ex = if (error is Exception) error else Exception(error)
                handleFirestoreError(ex, OperationType.GET, "users/$uid")
                emit(OnlineUiState.Error(fsErr?.localizedMessage ?: error.localizedMessage ?: "Failed to load stats."))
            }
    }

    suspend fun ensureUserStats(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = usersCol.document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to sanitizeDisplayName(user.displayName),
                    "wins" to 0,
                    "losses" to 0,
                    "goalsScored" to 0,
                    "matchesPlayed" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordOnlineMatchResult(
        uid: String,
        displayName: String,
        won: Boolean,
        goalsFor: Int
    ): Result<Unit> {
        val path = "users/$uid"
        val cleanName = sanitizeDisplayName(displayName)
        val safeGoals = goalsFor.coerceIn(0, 99)
        return try {
            val docRef = usersCol.document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "wins" to if (won) 1 else 0,
                            "losses" to if (won) 0 else 1,
                            "goalsScored" to safeGoals,
                            "matchesPlayed" to 1,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val oldWins = (snap.get("wins") as? Number)?.toInt() ?: 0
                    val oldLosses = (snap.get("losses") as? Number)?.toInt() ?: 0
                    val oldGoals = (snap.get("goalsScored") as? Number)?.toInt() ?: 0
                    val oldPlayed = (snap.get("matchesPlayed") as? Number)?.toInt() ?: 0
                    tx.update(
                        docRef,
                        mapOf(
                            "displayName" to cleanName,
                            "wins" to (oldWins + if (won) 1 else 0).coerceAtMost(100000),
                            "losses" to (oldLosses + if (won) 0 else 1).coerceAtMost(100000),
                            "goalsScored" to (oldGoals + safeGoals).coerceAtMost(1000000),
                            "matchesPlayed" to (oldPlayed + 1).coerceAtMost(200000),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeOpenRooms(): Flow<OnlineUiState<List<OnlineMatch>>> {
        return matchesCol
            .whereEqualTo("status", "waiting")
            .snapshots(MetadataChanges.INCLUDE)
            .map<com.google.firebase.firestore.QuerySnapshot, OnlineUiState<List<OnlineMatch>>> { snap ->
                val rooms = snap.documents.mapNotNull { doc ->
                    doc.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.time ?: 0L }
                OnlineUiState.Success(rooms)
            }
            .catch { error ->
                if (error is CancellationException && error.unwrapFirestoreException() == null) {
                    throw error
                }
                val fsErr = error.unwrapFirestoreException()
                val ex = if (error is Exception) error else Exception(error)
                handleFirestoreError(ex, OperationType.LIST, "online_matches")
                emit(OnlineUiState.Error(fsErr?.localizedMessage ?: error.localizedMessage ?: "Failed to load open rooms."))
            }
    }

    fun observeMatch(matchId: String): Flow<OnlineUiState<OnlineMatch?>> {
        return matchesCol.document(matchId)
            .snapshots(MetadataChanges.INCLUDE)
            .map<DocumentSnapshot, OnlineUiState<OnlineMatch?>> { snap ->
                val match = if (snap.exists()) {
                    snap.toObject(OnlineMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
                OnlineUiState.Success(match)
            }
            .catch { error ->
                if (error is CancellationException && error.unwrapFirestoreException() == null) {
                    throw error
                }
                val fsErr = error.unwrapFirestoreException()
                val ex = if (error is Exception) error else Exception(error)
                handleFirestoreError(ex, OperationType.GET, "online_matches/$matchId")
                emit(OnlineUiState.Error(fsErr?.localizedMessage ?: error.localizedMessage ?: "Match connection lost."))
            }
    }

    suspend fun createRoom(
        hostUid: String,
        hostName: String,
        strikerId: StrikerId,
        mode: OnlineMatchMode
    ): Result<String> {
        val roomCode = generateRoomCode()
        val path = "online_matches/$roomCode"
        val cleanHostName = sanitizeDisplayName(hostName)
        return try {
            val payload = mapOf(
                "hostUid" to hostUid,
                "hostName" to cleanHostName,
                "hostStrikerId" to strikerId.name,
                "roomCode" to roomCode,
                "mode" to mode.name,
                "status" to "waiting",
                "memberUids" to listOf(hostUid),
                "blueScore" to 0,
                "rivalScore" to 0,
                "timeRemaining" to mode.durationSeconds.toDouble(),
                "phase" to MatchPhase.KICKOFF.name,
                "hostX" to 700.0,
                "hostY" to 450.0,
                "hostVx" to 0.0,
                "hostVy" to 0.0,
                "hostFacingRight" to true,
                "guestX" to 900.0,
                "guestY" to 450.0,
                "guestVx" to 0.0,
                "guestVy" to 0.0,
                "guestFacingRight" to false,
                "guestActionSeq" to 0L,
                "guestActionType" to OnlineActionType.NONE.name,
                "guestInputX" to 0.0,
                "guestInputY" to 0.0,
                "ballX" to 800.0,
                "ballY" to 450.0,
                "ballZ" to 0.0,
                "ballVx" to 0.0,
                "ballVy" to 0.0,
                "ballOwnerSide" to "NONE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            matchesCol.document(roomCode).set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        roomCodeInput: String,
        guestUid: String,
        guestName: String,
        strikerId: StrikerId
    ): Result<String> {
        val roomCode = roomCodeInput.trim().uppercase()
        if (!roomCode.matches(Regex("^[A-Z0-9_-]{4,16}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 4-16 character room code."))
        }
        val path = "online_matches/$roomCode"
        val cleanGuestName = sanitizeDisplayName(guestName)
        return try {
            val docRef = matchesCol.document(roomCode)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Room $roomCode not found.")
                }
                val status = snap.getString("status") ?: ""
                val hostUid = snap.getString("hostUid") ?: ""
                val existingGuest = snap.getString("guestUid")
                if (status != "waiting" || existingGuest != null) {
                    throw IllegalStateException("Room $roomCode is already full or finished.")
                }
                if (hostUid == guestUid) {
                    throw IllegalStateException("You cannot join your own room.")
                }
                tx.update(
                    docRef,
                    mapOf(
                        "guestUid" to guestUid,
                        "guestName" to cleanGuestName,
                        "guestStrikerId" to strikerId.name,
                        "memberUids" to listOf(hostUid, guestUid),
                        "status" to "playing",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHostState(
        matchId: String,
        state: MatchState,
        isFinished: Boolean,
        winnerUid: String?
    ): Result<Unit> {
        val path = "online_matches/$matchId"
        return try {
            val hostPlayer = state.players.firstOrNull { it.role == PlayerRole.USER_STRIKER }
            val guestPlayer = state.players.firstOrNull { it.role == PlayerRole.RIVAL_USER }
                ?: state.players.firstOrNull { it.team == TeamSide.RIVAL && it.role != PlayerRole.GOALKEEPER }
            val ballOwner = state.players.firstOrNull { it.id == state.ball.ownerId }
            val ballOwnerSide = ballOwner?.team?.name ?: "NONE"

            val payload = mapOf(
                "status" to if (isFinished) "finished" else "playing",
                "blueScore" to state.blueScore.coerceIn(0, 99),
                "rivalScore" to state.rivalScore.coerceIn(0, 99),
                "timeRemaining" to state.timeRemaining.toDouble().coerceIn(0.0, 300.0),
                "phase" to state.phase.name,
                "hostX" to (hostPlayer?.x ?: 700f).toDouble().coerceIn(-100.0, 1700.0),
                "hostY" to (hostPlayer?.y ?: 450f).toDouble().coerceIn(-100.0, 1000.0),
                "hostVx" to (hostPlayer?.vx ?: 0f).toDouble().coerceIn(-1200.0, 1200.0),
                "hostVy" to (hostPlayer?.vy ?: 0f).toDouble().coerceIn(-1200.0, 1200.0),
                "hostFacingRight" to (hostPlayer?.facingRight ?: true),
                "guestX" to (guestPlayer?.x ?: 900f).toDouble().coerceIn(-100.0, 1700.0),
                "guestY" to (guestPlayer?.y ?: 450f).toDouble().coerceIn(-100.0, 1000.0),
                "guestVx" to (guestPlayer?.vx ?: 0f).toDouble().coerceIn(-1200.0, 1200.0),
                "guestVy" to (guestPlayer?.vy ?: 0f).toDouble().coerceIn(-1200.0, 1200.0),
                "guestFacingRight" to (guestPlayer?.facingRight ?: false),
                "ballX" to state.ball.x.toDouble().coerceIn(-150.0, 1750.0),
                "ballY" to state.ball.y.toDouble().coerceIn(-100.0, 1000.0),
                "ballZ" to state.ball.z.toDouble().coerceIn(0.0, 500.0),
                "ballVx" to state.ball.vx.toDouble().coerceIn(-2200.0, 2200.0),
                "ballVy" to state.ball.vy.toDouble().coerceIn(-2200.0, 2200.0),
                "ballOwnerSide" to ballOwnerSide,
                "cutInTitle" to state.cutIn?.title?.take(64),
                "winnerUid" to winnerUid?.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            matchesCol.document(matchId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGuestInput(
        matchId: String,
        moveX: Float,
        moveY: Float,
        actionSeq: Long,
        actionType: OnlineActionType
    ): Result<Unit> {
        val path = "online_matches/$matchId"
        return try {
            val payload = mapOf(
                "guestInputX" to moveX.toDouble().coerceIn(-1.0, 1.0),
                "guestInputY" to moveY.toDouble().coerceIn(-1.0, 1.0),
                "guestActionSeq" to actionSeq.coerceAtLeast(0L),
                "guestActionType" to actionType.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            matchesCol.document(matchId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun forfeitAsGuest(matchId: String, hostUid: String): Result<Unit> {
        val path = "online_matches/$matchId"
        return try {
            matchesCol.document(matchId).update(
                mapOf(
                    "status" to "finished",
                    "winnerUid" to hostUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingRoom(matchId: String): Result<Unit> {
        val path = "online_matches/$matchId"
        return try {
            matchesCol.document(matchId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
    }
}
