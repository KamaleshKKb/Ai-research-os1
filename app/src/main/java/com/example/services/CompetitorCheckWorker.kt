package com.example.services

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.repository.AppRepository
import kotlinx.coroutines.flow.firstOrNull

class CompetitorCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getDatabase(applicationContext)
        val repository = AppRepository(db)

        val activeCompetitorTopics = db.monitoringTopicDao()
            .getActiveTopicsForUser("default_user")
            .filter { it.category.equals("COMPETITOR", ignoreCase = true) }

        for (topic in activeCompetitorTopics) {
            val checkResult = repository.runMonitoringCheck(topic)
            val newChanges = checkResult.detectedChanges.ifEmpty {
                db.changeDao()
                    .getChangesForTopic(topic.id)
                    .firstOrNull()
                    ?.filter { it.readAt == null }
                    .orEmpty()
            }

            if (newChanges.isNotEmpty()) {
                val competitorName = topic.topic.removePrefix("Competitor:").trim().ifBlank { topic.topic }
                val summary = newChanges.first().summary
                NotificationHelper.showCompetitorChangeNotification(
                    context = applicationContext,
                    competitorName = competitorName,
                    changeSummary = summary
                )
            }
        }

        return Result.success()
    }
}
