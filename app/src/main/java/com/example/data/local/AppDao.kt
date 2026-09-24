package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE isArchived = 0 ORDER BY updatedAt DESC")
    fun getAllActiveProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)
}

@Dao
interface ResearchReportDao {
    @Query("SELECT * FROM research_reports ORDER BY createdAt DESC")
    fun getAllReports(): Flow<List<ResearchReportEntity>>

    @Query("SELECT * FROM research_reports WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getReportsForProject(projectId: String): Flow<List<ResearchReportEntity>>

    @Query("SELECT * FROM research_reports WHERE id = :id")
    suspend fun getReportById(id: String): ResearchReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ResearchReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanSteps(steps: List<ResearchPlanStepEntity>)

    @Query("SELECT * FROM research_plan_steps WHERE reportId = :reportId ORDER BY stepOrder ASC")
    fun getPlanStepsForReport(reportId: String): Flow<List<ResearchPlanStepEntity>>
}

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY retrievalDate DESC")
    fun getAllSources(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE projectId = :projectId ORDER BY retrievalDate DESC")
    fun getSourcesForProject(projectId: String): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE reportId = :reportId")
    fun getSourcesForReport(reportId: String): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSources(sources: List<SourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceEntity)
}

@Dao
interface ClaimDao {
    @Query("SELECT * FROM claims ORDER BY lastVerifiedDate DESC")
    fun getAllClaims(): Flow<List<ClaimEntity>>

    @Query("SELECT * FROM claims WHERE projectId = :projectId ORDER BY lastVerifiedDate DESC")
    fun getClaimsForProject(projectId: String): Flow<List<ClaimEntity>>

    @Query("SELECT * FROM claims WHERE reportId = :reportId")
    fun getClaimsForReport(reportId: String): Flow<List<ClaimEntity>>

    @Query("SELECT * FROM claims WHERE id = :id")
    suspend fun getClaimById(id: String): ClaimEntity?

    @Query("UPDATE claims SET verificationStatus = :status, confidenceScore = :confidence, contradictingSourcesCount = :contrCount WHERE id = :id")
    suspend fun updateClaimStatus(id: String, status: String, confidence: Float, contrCount: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaims(claims: List<ClaimEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaimCrossRefs(crossRefs: List<ClaimEvidenceCrossRef>)

    @Query("SELECT * FROM claim_evidence_cross_refs WHERE claimId = :claimId")
    suspend fun getCrossRefsForClaim(claimId: String): List<ClaimEvidenceCrossRef>
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories WHERE status != 'deleted' ORDER BY updatedAt DESC")
    fun getAllMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE userId = :userId AND status != 'deleted' ORDER BY updatedAt DESC")
    fun getAllMemoriesForUser(userId: String = "default_user"): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE projectId = :projectId AND status != 'deleted' ORDER BY updatedAt DESC")
    fun getMemoriesForProject(projectId: String): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE (projectId = :projectId OR projectId = 'global' OR type = 'PREFERENCE') AND status = 'active' AND isInvalidated = 0 ORDER BY importance DESC, updatedAt DESC")
    suspend fun getActiveMemoriesForProjectOnce(projectId: String): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE (projectId = :projectId OR projectId = 'global' OR type = 'PREFERENCE') AND userId = :userId AND status = 'active' AND isInvalidated = 0 ORDER BY importance DESC, updatedAt DESC")
    suspend fun getActiveMemoriesForProjectAndUser(projectId: String, userId: String = "default_user"): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE type = :type AND status != 'deleted' ORDER BY importance DESC")
    fun getMemoriesByType(type: String): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE id = :id")
    suspend fun getMemoryById(id: String): MemoryEntity?

    @Query("SELECT * FROM memories WHERE status != 'deleted' AND (content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%') ORDER BY updatedAt DESC")
    fun searchMemories(query: String): Flow<List<MemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemories(memories: List<MemoryEntity>)

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Query("UPDATE memories SET status = :status, isInvalidated = :invalidated, updatedAt = :timestamp WHERE id = :id")
    suspend fun setMemoryStatus(id: String, status: String, invalidated: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE memories SET isInvalidated = :invalidated, status = CASE WHEN :invalidated = 1 THEN 'invalidated' ELSE 'active' END, updatedAt = :timestamp WHERE id = :id")
    suspend fun setMemoryInvalidated(id: String, invalidated: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE memories SET status = 'outdated', updatedAt = :timestamp WHERE id = :id")
    suspend fun markMemoryOutdated(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: String)

    @Query("UPDATE memories SET status = 'deleted', updatedAt = :timestamp WHERE id = :id")
    suspend fun softDeleteMemory(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM memories WHERE projectId = :projectId")
    suspend fun clearProjectMemories(projectId: String)

    @Query("DELETE FROM memories WHERE userId = :userId")
    suspend fun clearUserMemories(userId: String)
}

@Dao
interface DecisionDao {
    @Query("SELECT * FROM decisions ORDER BY createdAt DESC")
    fun getAllDecisions(): Flow<List<DecisionEntity>>

    @Query("SELECT * FROM decisions WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getDecisionsForProject(projectId: String): Flow<List<DecisionEntity>>

    @Query("SELECT * FROM decisions WHERE id = :id")
    suspend fun getDecisionById(id: String): DecisionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecision(decision: DecisionEntity)

    @Update
    suspend fun updateDecision(decision: DecisionEntity)

    @Query("UPDATE decisions SET status = :status WHERE id = :id")
    suspend fun updateDecisionStatus(id: String, status: String)

    @Query("UPDATE decisions SET status = :status, history = :history, impactedByChangeId = :changeId WHERE id = :id")
    suspend fun recordDecisionImpact(id: String, status: String, history: String, changeId: String?)
}

@Dao
interface MonitoringTopicDao {
    @Query("SELECT * FROM monitoring_topics WHERE userId = :userId ORDER BY updatedAt DESC")
    fun getAllTopicsForUser(userId: String = "default_user"): Flow<List<MonitoringTopicEntity>>

    @Query("SELECT * FROM monitoring_topics WHERE projectId = :projectId AND userId = :userId ORDER BY updatedAt DESC")
    fun getTopicsForProject(projectId: String, userId: String = "default_user"): Flow<List<MonitoringTopicEntity>>

    @Query("SELECT * FROM monitoring_topics WHERE id = :id")
    suspend fun getTopicById(id: String): MonitoringTopicEntity?

    @Query("SELECT * FROM monitoring_topics WHERE userId = :userId AND status = 'active'")
    suspend fun getActiveTopicsForUser(userId: String = "default_user"): List<MonitoringTopicEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: MonitoringTopicEntity)

    @Update
    suspend fun updateTopic(topic: MonitoringTopicEntity)

    @Query("DELETE FROM monitoring_topics WHERE id = :id")
    suspend fun deleteTopic(id: String)

    @Query("UPDATE monitoring_topics SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTopicStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE monitoring_topics SET status = 'paused', updatedAt = :updatedAt WHERE userId = :userId AND status = 'active'")
    suspend fun pauseAllForUser(userId: String = "default_user", updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE monitoring_topics SET status = 'active', updatedAt = :updatedAt WHERE userId = :userId AND status = 'paused'")
    suspend fun resumeAllForUser(userId: String = "default_user", updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface MonitoringRunDao {
    @Query("SELECT * FROM monitoring_runs ORDER BY startedAt DESC")
    fun getAllRuns(): Flow<List<MonitoringRunEntity>>

    @Query("SELECT * FROM monitoring_runs WHERE monitoringTopicId = :topicId ORDER BY startedAt DESC")
    fun getRunsForTopic(topicId: String): Flow<List<MonitoringRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(run: MonitoringRunEntity)

    @Update
    suspend fun updateRun(run: MonitoringRunEntity)
}

@Dao
interface ChangeDao {
    @Query("SELECT * FROM changes ORDER BY detectedAt DESC")
    fun getAllChanges(): Flow<List<ChangeEntity>>

    @Query("SELECT * FROM changes WHERE monitoringTopicId = :topicId ORDER BY detectedAt DESC")
    fun getChangesForTopic(topicId: String): Flow<List<ChangeEntity>>

    @Query("SELECT * FROM changes WHERE detectedAt >= :sinceTimestamp ORDER BY detectedAt DESC")
    fun getChangesSince(sinceTimestamp: Long): Flow<List<ChangeEntity>>

    @Query("SELECT * FROM changes WHERE readAt IS NULL ORDER BY detectedAt DESC")
    fun getUnreadChanges(): Flow<List<ChangeEntity>>

    @Query("SELECT * FROM changes WHERE id = :id")
    suspend fun getChangeById(id: String): ChangeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChange(change: ChangeEntity)

    @Update
    suspend fun updateChange(change: ChangeEntity)

    @Query("UPDATE changes SET readAt = :readAt WHERE id = :id")
    suspend fun markChangeRead(id: String, readAt: Long = System.currentTimeMillis())
}

@Dao
interface InAppNotificationDao {
    @Query("SELECT * FROM in_app_notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun getAllNotificationsForUser(userId: String = "default_user"): Flow<List<InAppNotificationEntity>>

    @Query("SELECT * FROM in_app_notifications WHERE userId = :userId AND readAt IS NULL ORDER BY createdAt DESC")
    fun getUnreadNotificationsForUser(userId: String = "default_user"): Flow<List<InAppNotificationEntity>>

    @Query("SELECT COUNT(*) FROM in_app_notifications WHERE userId = :userId AND readAt IS NULL")
    fun getUnreadCount(userId: String = "default_user"): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: InAppNotificationEntity)

    @Query("UPDATE in_app_notifications SET readAt = :readAt WHERE id = :id")
    suspend fun markRead(id: String, readAt: Long = System.currentTimeMillis())

    @Query("UPDATE in_app_notifications SET actionsTakenAt = :actionTime, readAt = :actionTime WHERE id = :id")
    suspend fun markActionTaken(id: String, actionTime: Long = System.currentTimeMillis())

    @Query("DELETE FROM in_app_notifications WHERE id = :id")
    suspend fun deleteNotification(id: String)

    @Query("DELETE FROM in_app_notifications WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String = "default_user")
}

@Dao
interface MonitoringDao {
    @Query("SELECT * FROM monitoring_items ORDER BY lastChecked DESC")
    fun getAllMonitoringItems(): Flow<List<MonitoringItemEntity>>

    @Query("SELECT * FROM monitoring_items WHERE projectId = :projectId ORDER BY lastChecked DESC")
    fun getMonitoringForProject(projectId: String): Flow<List<MonitoringItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonitoringItem(item: MonitoringItemEntity)

    @Update
    suspend fun updateMonitoringItem(item: MonitoringItemEntity)

    @Query("DELETE FROM monitoring_items WHERE id = :id")
    suspend fun deleteMonitoringItem(id: String)
}

@Dao
interface ActionAuditDao {
    @Query("SELECT * FROM action_audits ORDER BY requestedAt DESC")
    fun getAllAudits(): Flow<List<ActionAuditEntity>>

    @Query("SELECT * FROM action_audits WHERE projectId = :projectId ORDER BY requestedAt DESC")
    fun getAuditsForProject(projectId: String): Flow<List<ActionAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(audit: ActionAuditEntity)

    @Query("UPDATE action_audits SET status = :status, executedAt = :executedAt WHERE id = :id")
    suspend fun updateAuditStatus(id: String, status: String, executedAt: Long?)
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE id = 'default_user' LIMIT 1")
    fun getUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = 'default_user' LIMIT 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserProfile(profile: UserProfileEntity)
}
