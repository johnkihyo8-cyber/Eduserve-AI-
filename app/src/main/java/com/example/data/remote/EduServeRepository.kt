package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.OWNER_EMAIL
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.AdminFinanceConfig
import com.example.data.AnnouncementItem
import com.example.data.AuditLogEntry
import com.example.data.ContentRequest
import com.example.data.ContentSubmission
import com.example.data.ExamAttempt
import com.example.data.ExamItem
import com.example.data.FeedbackItem
import com.example.data.ImprovementIdea
import com.example.data.LearningProgress
import com.example.data.LibraryItem
import com.example.data.NotificationItem
import com.example.data.PaymentRecord
import com.example.data.PublicAppConfig
import com.example.data.TopicGap
import com.example.data.TutorMessage
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class EduServeRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    fun currentUserId(): String? = auth.currentUser?.uid

    fun isVerifiedOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(fsError ?: error, op, path)
            }
            throw error
        }

    // --- USER PROFILE ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(uid, OperationType.GET, "users/$uid")

    suspend fun ensureUserProfile(
        uid: String,
        fullName: String,
        email: String?,
        schoolName: String,
        formLevel: String,
        language: String,
        requestedRole: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeRole = when {
                isVerifiedOwner() -> "OWNER"
                requestedRole == "TEACHER" -> "TEACHER"
                else -> "STUDENT"
            }
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to fullName.trim().ifBlank { "Student" }.take(120),
                    "email" to email?.take(160),
                    "schoolName" to schoolName.trim().take(160),
                    "formLevel" to formLevel,
                    "language" to language,
                    "role" to safeRole,
                    "teacherVerified" to false,
                    "subscriptionTier" to "FREE",
                    "subscriptionExpiresAtMs" to 0L,
                    "notifNewContent" to true,
                    "notifExams" to true,
                    "notifUpdates" to true,
                    "notifAccount" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val existingRole = snap.getString("role") ?: "STUDENT"
                val updateMap = mutableMapOf<String, Any>(
                    "fullName" to fullName.trim().ifBlank { "Student" }.take(120),
                    "schoolName" to schoolName.trim().take(160),
                    "formLevel" to formLevel,
                    "language" to language,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isVerifiedOwner() && existingRole != "OWNER") {
                    updateMap["role"] = "OWNER"
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        fullName: String,
        schoolName: String,
        formLevel: String,
        language: String,
        teacherQualification: String? = null,
        teacherSpecialty: String? = null,
        notifNewContent: Boolean? = null,
        notifExams: Boolean? = null,
        notifUpdates: Boolean? = null,
        notifAccount: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any?>(
                "fullName" to fullName.trim().ifBlank { "Student" }.take(120),
                "schoolName" to schoolName.trim().take(160),
                "formLevel" to formLevel,
                "language" to language,
                "teacherQualification" to teacherQualification?.take(200),
                "teacherSubjectSpecialty" to teacherSpecialty?.take(120),
                "notifNewContent" to notifNewContent,
                "notifExams" to notifExams,
                "notifUpdates" to notifUpdates,
                "notifAccount" to notifAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PUBLIC LIBRARY ---
    fun observePublishedLibrary(): Flow<List<LibraryItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("library_items")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "library_items")
        )
    }

    suspend fun publishLibraryItem(item: LibraryItem): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = if (item.id.isNotBlank()) {
            db.collection("library_items").document(item.id)
        } else {
            db.collection("library_items").document()
        }
        return try {
            val payload = mapOf(
                "title" to item.title.trim().take(200),
                "description" to item.description.trim().take(1000),
                "subject" to item.subject.trim().take(80),
                "topic" to item.topic.trim().take(120),
                "formLevel" to item.formLevel.trim().take(40),
                "language" to item.language,
                "contentType" to item.contentType,
                "accessTier" to item.accessTier,
                "bodyContent" to item.bodyContent.trim().take(12000),
                "mediaUrl" to item.mediaUrl.trim().take(600),
                "sourceAttribution" to item.sourceAttribution.trim().take(300),
                "authorId" to uid,
                "authorName" to item.authorName.ifBlank { "EduServe Editorial" }.take(120),
                "status" to "PUBLISHED",
                "offlineAllowed" to item.offlineAllowed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            logAudit("PUBLISH_LIBRARY", "${item.subject}: ${item.title} (${item.accessTier})")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryItem(itemId: String): Result<Unit> {
        val path = "library_items/$itemId"
        return try {
            db.collection("library_items").document(itemId).delete().await()
            logAudit("DELETE_LIBRARY", itemId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ENTRANCE DOOR / CONTENT SUBMISSIONS ---
    fun observeMySubmissions(): Flow<List<ContentSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("content_submissions")
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "content_submissions")
        )
    }

    fun observeAllSubmissionsForOwner(): Flow<List<ContentSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("content_submissions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "content_submissions")
        )
    }

    suspend fun createSubmission(sub: ContentSubmission): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("content_submissions").document()
        return try {
            val safeOrigin = if (isVerifiedOwner()) sub.origin else "TEACHER"
            val safeStatus = if (isVerifiedOwner()) sub.status else if (sub.status == "DRAFT") "DRAFT" else "PENDING"
            val payload = mapOf(
                "title" to sub.title.trim().take(200),
                "description" to sub.description.trim().take(1000),
                "subject" to sub.subject.trim().take(80),
                "topic" to sub.topic.trim().take(120),
                "formLevel" to sub.formLevel.trim().take(40),
                "language" to sub.language,
                "contentType" to sub.contentType,
                "requestedTier" to sub.requestedTier,
                "approvedTier" to sub.approvedTier,
                "origin" to safeOrigin,
                "authorId" to uid,
                "authorName" to sub.authorName.ifBlank { "Contributor" }.take(120),
                "bodyContent" to sub.bodyContent.trim().take(12000),
                "mediaUrl" to sub.mediaUrl.trim().take(600),
                "sourceAttribution" to sub.sourceAttribution.trim().take(300),
                "copyrightConfirmed" to sub.copyrightConfirmed,
                "status" to safeStatus,
                "aiReviewSummary" to sub.aiReviewSummary.take(2000),
                "reviewerNote" to sub.reviewerNote.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubmission(
        submission: ContentSubmission,
        newStatus: String,
        approvedTier: String,
        reviewerNote: String,
        aiReviewSummary: String = submission.aiReviewSummary
    ): Result<Unit> {
        val path = "content_submissions/${submission.id}"
        return try {
            db.collection("content_submissions").document(submission.id).update(
                mapOf(
                    "status" to newStatus,
                    "approvedTier" to approvedTier,
                    "reviewerNote" to reviewerNote.take(1000),
                    "aiReviewSummary" to aiReviewSummary.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (newStatus == "PUBLISHED" && (approvedTier == "FREE" || approvedTier == "PREMIUM")) {
                publishLibraryItem(
                    LibraryItem(
                        title = submission.title,
                        description = submission.description,
                        subject = submission.subject,
                        topic = submission.topic,
                        formLevel = submission.formLevel,
                        language = submission.language,
                        contentType = submission.contentType,
                        accessTier = approvedTier,
                        bodyContent = submission.bodyContent,
                        mediaUrl = submission.mediaUrl,
                        sourceAttribution = submission.sourceAttribution,
                        authorId = submission.authorId,
                        authorName = submission.authorName,
                        offlineAllowed = true
                    )
                )
                // Notify the author
                createNotificationForUser(
                    targetUid = submission.authorId,
                    title = "Content Published: ${submission.title}",
                    body = "Your submission passed Entrance Door and is live as $approvedTier.",
                    category = "CONTENT"
                )
            }
            logAudit("ENTRANCE_DOOR_$newStatus", "${submission.title} -> $approvedTier")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- AI UCHAMBUZI: CONTENT REQUESTS & TOPIC GAPS ---
    fun observeMyContentRequests(): Flow<List<ContentRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("content_requests")
                .whereEqualTo("requesterId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ContentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "content_requests")
        )
    }

    fun observeTopicGaps(): Flow<List<TopicGap>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("topic_gaps")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TopicGap::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.requestCount }
                }
                .logAndRethrow(uid, OperationType.LIST, "topic_gaps")
        )
    }

    suspend fun submitMissingContentRequest(
        subject: String,
        topic: String,
        formLevel: String,
        language: String,
        questionContext: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val cleanSubject = subject.trim().ifBlank { "General" }.take(80)
        val cleanTopic = topic.trim().ifBlank { "Requested Topic" }.take(160)
        val gapId = "${cleanSubject}_${cleanTopic}_${formLevel}_${language}"
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(100)
            .ifBlank { "general_gap" }

        return try {
            val reqRef = db.collection("content_requests").document()
            reqRef.set(
                mapOf(
                    "requesterId" to uid,
                    "subject" to cleanSubject,
                    "topic" to cleanTopic,
                    "formLevel" to formLevel.take(40),
                    "language" to if (language == "EN") "EN" else "SW",
                    "questionContext" to questionContext.take(1000),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val gapRef = db.collection("topic_gaps").document(gapId)
            val gapSnap = gapRef.get().await()
            if (!gapSnap.exists()) {
                gapRef.set(
                    mapOf(
                        "subject" to cleanSubject,
                        "topic" to cleanTopic,
                        "formLevel" to formLevel.take(40),
                        "language" to if (language == "EN") "EN" else "SW",
                        "requestCount" to 1L,
                        "urgency" to "LOW",
                        "status" to "OPEN",
                        "visibility" to "PUBLIC",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val count = (gapSnap.getLong("requestCount") ?: 0L) + 1L
                val urgency = when {
                    count >= 5 -> "HIGH"
                    count >= 2 -> "MEDIUM"
                    else -> "LOW"
                }
                gapRef.update(
                    mapOf(
                        "requestCount" to count,
                        "urgency" to urgency,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "content_requests")
            Result.failure(e)
        }
    }

    suspend fun updateTopicGapStatus(gapId: String, status: String): Result<Unit> {
        return try {
            db.collection("topic_gaps").document(gapId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "topic_gaps/$gapId")
            Result.failure(e)
        }
    }

    // --- EXAMS & ATTEMPTS ---
    fun observePublishedExams(): Flow<List<ExamItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("exams")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "exams")
        )
    }

    suspend fun publishExam(exam: ExamItem): Result<String> {
        val docRef = if (exam.id.isNotBlank()) db.collection("exams").document(exam.id) else db.collection("exams").document()
        return try {
            docRef.set(
                mapOf(
                    "title" to exam.title.trim().take(200),
                    "subject" to exam.subject.trim().take(80),
                    "formLevel" to exam.formLevel.trim().take(40),
                    "language" to exam.language,
                    "durationMinutes" to exam.durationMinutes.coerceIn(1, 300),
                    "accessTier" to exam.accessTier,
                    "status" to "PUBLISHED",
                    "questionsJson" to exam.questionsJson.take(30000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeExamAttempts(uid: String): Flow<List<ExamAttempt>> =
        db.collection("users").document(uid).collection("exam_attempts")
            .snapshots()
            .map { snap ->
                snap.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(uid, OperationType.LIST, "users/$uid/exam_attempts")

    suspend fun saveExamAttempt(attempt: ExamAttempt): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("users").document(uid).collection("exam_attempts").document()
        return try {
            docRef.set(
                mapOf(
                    "examId" to attempt.examId.take(128),
                    "examTitle" to attempt.examTitle.take(200),
                    "subject" to attempt.subject.take(80),
                    "score" to attempt.score.coerceAtLeast(0),
                    "totalQuestions" to attempt.totalQuestions.coerceAtLeast(1),
                    "weakTopics" to attempt.weakTopics.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PROGRESS ---
    fun observeProgress(uid: String): Flow<List<LearningProgress>> =
        db.collection("users").document(uid).collection("progress")
            .snapshots()
            .map { snap ->
                snap.toObjects(LearningProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logAndRethrow(uid, OperationType.LIST, "users/$uid/progress")

    suspend fun markLessonProgress(item: LibraryItem, completed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeId = item.id.ifBlank { "lesson_${item.title.hashCode()}" }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        val docRef = db.collection("users").document(uid).collection("progress").document(safeId)
        return try {
            docRef.set(
                mapOf(
                    "itemId" to safeId,
                    "title" to item.title.take(200),
                    "subject" to item.subject.take(80),
                    "topic" to item.topic.take(120),
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- AI TUTOR MESSAGES ---
    fun observeTutorMessages(uid: String): Flow<List<TutorMessage>> =
        db.collection("users").document(uid).collection("tutor_messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(TutorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(uid, OperationType.LIST, "users/$uid/tutor_messages")

    suspend fun saveTutorMessage(
        sender: String,
        text: String,
        subject: String = "",
        topic: String = "",
        sourceType: String = "USER",
        missingContentSuggested: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("users").document(uid).collection("tutor_messages").document()
        return try {
            docRef.set(
                mapOf(
                    "sender" to sender,
                    "text" to text.take(12000),
                    "subject" to subject.take(80),
                    "topic" to topic.take(120),
                    "sourceType" to sourceType,
                    "missingContentSuggested" to missingContentSuggested,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ANNOUNCEMENTS ---
    fun observeAnnouncements(): Flow<List<AnnouncementItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnnouncementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "announcements")
        )
    }

    suspend fun publishAnnouncement(item: AnnouncementItem): Result<Unit> {
        val docRef = if (item.id.isNotBlank()) db.collection("announcements").document(item.id) else db.collection("announcements").document()
        return try {
            docRef.set(
                mapOf(
                    "title" to item.title.trim().take(200),
                    "summary" to item.summary.trim().take(2000),
                    "category" to item.category,
                    "sourceLabel" to item.sourceLabel.trim().take(160),
                    "externalUrl" to item.externalUrl.trim().take(600),
                    "targetAudience" to item.targetAudience.take(80),
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("ANNOUNCEMENT", item.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(uid, OperationType.LIST, "users/$uid/notifications")

    suspend fun createNotificationForUser(targetUid: String, title: String, body: String, category: String): Result<Unit> {
        val docRef = db.collection("users").document(targetUid).collection("notifications").document()
        return try {
            docRef.set(
                mapOf(
                    "title" to title.take(160),
                    "body" to body.take(1000),
                    "category" to category.take(60),
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationSeen(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update("seen", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications/$notifId")
            Result.failure(e)
        }
    }

    // --- FEEDBACK ---
    fun observeMyFeedback(): Flow<List<FeedbackItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("feedback")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedbackItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "feedback")
        )
    }

    fun observeAllFeedbackForOwner(): Flow<List<FeedbackItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("feedback")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedbackItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "feedback")
        )
    }

    suspend fun submitFeedback(userRole: String, category: String, subject: String, message: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("feedback").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userRole" to userRole,
                    "category" to category,
                    "subject" to subject.trim().take(160),
                    "message" to message.trim().take(2000),
                    "status" to "PENDING",
                    "ownerReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun respondToFeedback(item: FeedbackItem, status: String, reply: String): Result<Unit> {
        return try {
            db.collection("feedback").document(item.id).update(
                mapOf(
                    "status" to status,
                    "ownerReply" to reply.trim().take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationForUser(
                targetUid = item.userId,
                title = "Feedback Update: ${item.subject}",
                body = "Status: $status. ${reply.take(240)}",
                category = "FEEDBACK"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "feedback/${item.id}")
            Result.failure(e)
        }
    }

    // --- PAYMENTS (SANDBOX PENDING SERVER VERIFICATION) ---
    fun observeMyPayments(): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payment_records")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "payment_records")
        )
    }

    fun observeAllPaymentsForOwner(): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payment_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "payment_records")
        )
    }

    suspend fun createSandboxPaymentReference(
        amountTzs: Long,
        durationDays: Long,
        gateway: String,
        phoneHint: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val refCode = "EDU-${System.currentTimeMillis().toString().takeLast(8)}"
        val docRef = db.collection("payment_records").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "referenceCode" to refCode,
                    "amountTzs" to amountTzs.coerceAtLeast(0),
                    "durationDays" to durationDays.coerceIn(1, 366),
                    "gateway" to if (gateway == "PESAPAL_SANDBOX") "PESAPAL_SANDBOX" else "SELCOM_SANDBOX",
                    "phoneHint" to phoneHint.trim().take(40),
                    "status" to "PENDING_VERIFICATION",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- OWNER CONFIG, FINANCE, LAB, AUDIT ---
    fun observePublicConfig(): Flow<PublicAppConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_config").document("platform")
                .snapshots()
                .map { snap ->
                    snap.toObject(PublicAppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PublicAppConfig()
                }
                .logAndRethrow(uid, OperationType.GET, "app_config/platform")
        )
    }

    suspend fun updatePublicConfig(config: PublicAppConfig): Result<Unit> {
        return try {
            db.collection("app_config").document("platform").set(
                mapOf(
                    "premiumPriceTzs" to config.premiumPriceTzs.coerceIn(0, 1_000_000),
                    "premiumDurationDays" to config.premiumDurationDays.coerceIn(1, 366),
                    "aiSpecialEnabled" to config.aiSpecialEnabled,
                    "currentVersion" to config.currentVersion.trim().ifBlank { "1.0.0" }.take(40),
                    "releaseNotes" to config.releaseNotes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("UPDATE_CONFIG", "Price=${config.premiumPriceTzs} TSh, AI_Special=${config.aiSpecialEnabled}, v=${config.currentVersion}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/platform")
            Result.failure(e)
        }
    }

    fun observeAdminFinanceConfig(): Flow<AdminFinanceConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admin_settings").document("finance")
                .snapshots()
                .map { snap ->
                    snap.toObject(AdminFinanceConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AdminFinanceConfig()
                }
                .logAndRethrow(uid, OperationType.GET, "admin_settings/finance")
        )
    }

    suspend fun saveAdminFinanceConfig(config: AdminFinanceConfig): Result<Unit> {
        if (config.primaryPercent + config.secondaryPercent != 100L) {
            return Result.failure(IllegalArgumentException("Allocation percentages must total 100%."))
        }
        return try {
            db.collection("admin_settings").document("finance").set(
                mapOf(
                    "primaryAccountLabel" to config.primaryAccountLabel.trim().take(120),
                    "secondaryAccountLabel" to config.secondaryAccountLabel.trim().take(120),
                    "primaryPercent" to config.primaryPercent,
                    "secondaryPercent" to config.secondaryPercent,
                    "gatewayMode" to config.gatewayMode.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("UPDATE_PAYOUT_CONFIG", "Split ${config.primaryPercent}% / ${config.secondaryPercent}%")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_settings/finance")
            Result.failure(e)
        }
    }

    fun observeImprovementIdeas(): Flow<List<ImprovementIdea>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("improvement_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ImprovementIdea::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "improvement_requests")
        )
    }

    suspend fun saveImprovementIdea(idea: ImprovementIdea): Result<Unit> {
        val docRef = if (idea.id.isNotBlank()) db.collection("improvement_requests").document(idea.id) else db.collection("improvement_requests").document()
        return try {
            docRef.set(
                mapOf(
                    "prompt" to idea.prompt.trim().take(2000),
                    "aiPlanSummary" to idea.aiPlanSummary.take(6000),
                    "targetVersion" to idea.targetVersion.take(40),
                    "status" to idea.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("INNOVATION_LAB", "${idea.status}: ${idea.prompt.take(60)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateImprovementIdeaStatus(id: String, status: String, planSummary: String? = null): Result<Unit> {
        return try {
            val updates = mutableMapOf<String, Any?>(
                "status" to status,
                "aiPlanSummary" to planSummary?.take(6000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("improvement_requests").document(id).update(updates).await()
            logAudit("INNOVATION_LAB_STATUS", "$id -> $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "improvement_requests/$id")
            Result.failure(e)
        }
    }

    fun observeAllUsersForOwner(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "users")
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "audit_logs")
        )
    }

    suspend fun logAudit(action: String, detail: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (!isVerifiedOwner()) return Result.success(Unit)
        val docRef = db.collection("audit_logs").document()
        return try {
            docRef.set(
                mapOf(
                    "actorUid" to uid,
                    "action" to action.take(100),
                    "detail" to detail.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
