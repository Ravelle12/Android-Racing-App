package com.ravetech.drive.data.remote

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.ravetech.drive.domain.model.OpponentPosition
import com.ravetech.drive.domain.model.RaceRoom
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class FirebaseRaceService @Inject constructor() {

    private val rtdb = FirebaseDatabase.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val roomsCollection = firestore.collection("raceRooms")

    fun createRoom(hostId: String): String {
        val code = (1..4).map { Random.nextInt(0, 36) }
            .joinToString("") { if (it < 10) it.toString() else ('A' + it - 10).toString() }
        val room = mapOf(
            "hostId" to hostId,
            "guestId" to null,
            "status" to "waiting",
            "createdAt" to System.currentTimeMillis()
        )
        roomsCollection.document(code).set(room)
        return code
    }

    suspend fun joinRoom(code: String, guestId: String) {
        roomsCollection.document(code).update("guestId", guestId).await()
    }

    fun pushPosition(roomCode: String, isHost: Boolean, progress: Double, speedKph: Double) {
        val lane = if (isHost) "host" else "guest"
        val ref = rtdb.getReference("liveRace/$roomCode/$lane")
        ref.setValue(
            mapOf(
                "progress" to progress,
                "speedKph" to speedKph,
                "ts" to System.currentTimeMillis()
            )
        )
    }

    fun observeOpponent(roomCode: String, isHost: Boolean): Flow<OpponentPosition> = callbackFlow {
        val lane = if (isHost) "guest" else "host"
        val ref = rtdb.getReference("liveRace/$roomCode/$lane")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                try {
                    val progress = snapshot.child("progress").getValue(Double::class.java) ?: 0.0
                    val speedKph = snapshot.child("speedKph").getValue(Double::class.java) ?: 0.0
                    val ts = snapshot.child("ts").getValue(Long::class.java) ?: System.currentTimeMillis()
                    trySend(OpponentPosition(progress, speedKph, ts))
                } catch (_: Exception) {}
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeRoom(code: String): Flow<RaceRoom?> = callbackFlow {
        val subscription = roomsCollection.document(code)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                try {
                    val room = RaceRoom(
                        code = code,
                        hostId = snapshot.getString("hostId") ?: "",
                        guestId = snapshot.getString("guestId"),
                        status = snapshot.getString("status") ?: "waiting",
                        createdAt = snapshot.getLong("createdAt") ?: 0L
                    )
                    trySend(room)
                } catch (_: Exception) {}
            }
        awaitClose { subscription.remove() }
    }
}
