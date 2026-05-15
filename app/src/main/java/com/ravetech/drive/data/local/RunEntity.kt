package com.ravetech.drive.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "runs")
data class RunEntity(
    @PrimaryKey val id: String,
    val userId: String = "",
    val et: Double,
    val trapSpeedKph: Double? = null,
    val split60ft: Double? = null,
    val split330ft: Double? = null,
    val split660ft: Double? = null,
    val split1000ft: Double? = null,
    val time0to60: Double? = null,
    val time0to100: Double? = null,
    val time0to160: Double? = null,
    val time0to200: Double? = null,
    val timestampMs: Long = System.currentTimeMillis()
)
