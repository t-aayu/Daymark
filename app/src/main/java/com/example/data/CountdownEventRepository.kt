package com.example.data

import com.example.data.local.CountdownEventDao
import com.example.data.local.CountdownEventEntity
import kotlinx.coroutines.flow.Flow

class CountdownEventRepository(private val dao: CountdownEventDao) {
    val allEvents: Flow<List<CountdownEventEntity>> = dao.observeAllEvents()

    suspend fun getEventById(id: Long): CountdownEventEntity? = dao.getEventById(id)

    suspend fun saveEvent(event: CountdownEventEntity): Long = dao.upsertEvent(event)

    suspend fun deleteEventById(id: Long) = dao.deleteEventById(id)
}
