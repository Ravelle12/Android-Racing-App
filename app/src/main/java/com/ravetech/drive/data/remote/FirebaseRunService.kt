package com.ravetech.drive.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.ravetech.drive.domain.model.RaceRun
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseRunService @Inject constructor() {

    private val firestore = FirebaseFirestore.getInstance()
    private val runsCollection = firestore.collection("runs")

    suspend fun saveRun(run: RaceRun) {
        val data = mapOf(
            "userId" to run.userId,
            "et" to run.et,
            "trapSpeedKph" to run.trapSpeedKph,
            "split60ft" to run.split60ft,
            "split330ft" to run.split330ft,
            "split660ft" to run.split660ft,
            "split1000ft" to run.split1000ft,
            "time0to60" to run.time0to60,
            "time0to100" to run.time0to100,
            "timestampMs" to run.timestampMs
        )
        runsCollection.document(run.id).set(data).await()
    }

    suspend fun getLeaderboard(): List<RaceRun> {
        val snapshot = runsCollection
            .orderBy("et", Query.Direction.ASCENDING)
            .limit(20)
            .get()
            .await()
        return snapshot.documents.mapNotNull { doc ->
            try {
                RaceRun(
                    id = doc.id,
                    userId = doc.getString("userId") ?: "",
                    et = doc.getDouble("et") ?: return@mapNotNull null,
                    trapSpeedKph = doc.getDouble("trapSpeedKph"),
                    split60ft = doc.getDouble("split60ft"),
                    split330ft = doc.getDouble("split330ft"),
                    split660ft = doc.getDouble("split660ft"),
                    split1000ft = doc.getDouble("split1000ft"),
                    time0to60 = doc.getDouble("time0to60"),
                    time0to100 = doc.getDouble("time0to100"),
                    timestampMs = doc.getLong("timestampMs") ?: 0L
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
