package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "traffic_samples",
    indices = [Index(value = ["timestampMillis"])]
)
data class TrafficSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val combinedBps: Long,
    val downloadBps: Long,
    val uploadBps: Long,
    val wifiRxBps: Long,
    val wifiTxBps: Long,
    val mobileRxBps: Long,
    val mobileTxBps: Long,
    val activeInterface: String,
    val deltaBytes: Long
)
