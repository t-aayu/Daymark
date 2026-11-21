package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.CountDirection
import com.example.model.WallpaperConfig

@Entity(tableName = "countdown_events")
data class CountdownEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val phrasePrefix: String,
    val countDirectionName: String,
    val countFromEpochDay: Long,
    val targetEpochDay: Long,
    val showDateSubtitle: Boolean = true,
    val showProgressBar: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun countDirection(): CountDirection =
        runCatching { CountDirection.valueOf(countDirectionName) }
            .getOrDefault(CountDirection.COUNTDOWN_TO)

    companion object {
        fun fromConfig(config: WallpaperConfig, existingId: Long = 0L): CountdownEventEntity =
            CountdownEventEntity(
                id = existingId,
                title = config.eventTitle.trim().ifEmpty { "My Event" },
                phrasePrefix = config.phrasePrefix.trim(),
                countDirectionName = config.countDirection.name,
                countFromEpochDay = config.countFromEpochDay,
                targetEpochDay = config.targetEpochDay,
                showDateSubtitle = config.showDateSubtitle,
                showProgressBar = config.showProgressBar,
                updatedAtMs = System.currentTimeMillis()
            )
    }
}
