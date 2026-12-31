package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.NetworkMonitor
import com.example.core.TANZANIA_SUBJECTS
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
import com.example.data.StarterCurriculum
import com.example.data.TopicGap
import com.example.data.TutorMessage
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.local.EduServeOfflineDatabase
import com.example.data.local.OfflineExamEntity
import com.example.data.local.OfflineResourceEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.PreferencesRepository
import com.example.data.remote.EduServeAiService
import com.example.data.remote.EduServeRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

enum class PortalMode { STUDENT, TEACHER, OWNER }

class EduServeViewModel(
    private val uid: String,
    private val repo: EduServeRepository,
    private val ai: EduServeAiService,
    private val offlineDb: EduServeOfflineDatabase,
    private val prefs: PreferencesRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val offlineDao = offlineDb.offlineDao()
    val isVerifiedOwner: Boolean = repo.isVerifiedOwner()

    private fun <T> Flow<T>.safeState(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.e("EduServeVM", "Stream error in $label", fsError ?: error)
            _bannerMessage.value = (fsError ?: error).localizedMessage ?: "Failed to load $label"
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    // System / Preferences
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isCurrentlyOnline())

    val language: StateFlow<AppLanguage> = prefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.SW)

    val darkModeOverride: StateFlow<Boolean?> = prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _portalMode = MutableStateFlow(if (isVerifiedOwner) PortalMode.STUDENT else PortalMode.STUDENT)
    val portalMode: StateFlow<PortalMode> = _portalMode.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Profile & Public Streams
    val userProfile: StateFlow<UserProfile?> = repo.observeUserProfile(uid)
        .safeState(null, "profile")

    val publicConfig: StateFlow<PublicAppConfig> = repo.observePublicConfig()
        .safeState(PublicAppConfig(), "config")

    val libraryItems: StateFlow<List<LibraryItem>> = repo.observePublishedLibrary()
        .safeState(emptyList(), "library")

    val exams: StateFlow<List<ExamItem>> = repo.observePublishedExams()
        .safeState(emptyList(), "exams")

    val announcements: StateFlow<List<AnnouncementItem>> = repo.observeAnnouncements()
        .safeState(emptyList(), "announcements")

    val topicGaps: StateFlow<List<TopicGap>> = repo.observeTopicGaps()
        .safeState(emptyList(), "topic gaps")

    // User-scoped streams
    val tutorMessages: StateFlow<List<TutorMessage>> = repo.observeTutorMessages(uid)
        .safeState(emptyList(), "tutor messages")

    val examAttempts: StateFlow<List<ExamAttempt>> = repo.observeExamAttempts(uid)
        .safeState(emptyList(), "exam attempts")

    val learningProgress: StateFlow<List<LearningProgress>> = repo.observeProgress(uid)
        .safeState(emptyList(), "progress")

    val notifications: StateFlow<List<NotificationItem>> = repo.observeNotifications(uid)
        .safeState(emptyList(), "notifications")

    val myContentRequests: StateFlow<List<ContentRequest>> = repo.observeMyContentRequests()
        .safeState(emptyList(), "content requests")

    val mySubmissions: StateFlow<List<ContentSubmission>> = repo.observeMySubmissions()
        .safeState(emptyList(), "my submissions")

    val myFeedback: StateFlow<List<FeedbackItem>> = repo.observeMyFeedback()
        .safeState(emptyList(), "my feedback")

    val myPayments: StateFlow<List<PaymentRecord>> = repo.observeMyPayments()
        .safeState(emptyList(), "my payments")

    // Offline Room streams
    val offlineResources: StateFlow<List<OfflineResourceEntity>> = offlineDao.observeResources()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineExams: StateFlow<List<OfflineExamEntity>> = offlineDao.observeExams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingSyncItems: StateFlow<List<PendingSyncEntity>> = offlineDao.observePendingSync()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Owner-only streams (instantiated ONLY when verified Owner!)
    val allSubmissions: StateFlow<List<ContentSubmission>> =
        if (isVerifiedOwner) repo.observeAllSubmissionsForOwner().safeState(emptyList(), "all submissions")
        else MutableStateFlow(emptyList())

    val allFeedback: StateFlow<List<FeedbackItem>> =
        if (isVerifiedOwner) repo.observeAllFeedbackForOwner().safeState(emptyList(), "all feedback")
        else MutableStateFlow(emptyList())

    val allPayments: StateFlow<List<PaymentRecord>> =
        if (isVerifiedOwner) repo.observeAllPaymentsForOwner().safeState(emptyList(), "all payments")
        else MutableStateFlow(emptyList())

    val allUsers: StateFlow<List<UserProfile>> =
        if (isVerifiedOwner) repo.observeAllUsersForOwner().safeState(emptyList(), "all users")
        else MutableStateFlow(emptyList())

    val adminFinanceConfig: StateFlow<AdminFinanceConfig> =
        if (isVerifiedOwner) repo.observeAdminFinanceConfig().safeState(AdminFinanceConfig(), "finance config")
        else MutableStateFlow(AdminFinanceConfig())

    val improvementIdeas: StateFlow<List<ImprovementIdea>> =
        if (isVerifiedOwner) repo.observeImprovementIdeas().safeState(emptyList(), "innovation lab")
        else MutableStateFlow(emptyList())

    val auditLogs: StateFlow<List<AuditLogEntry>> =
        if (isVerifiedOwner) repo.observeAuditLogs().safeState(emptyList(), "audit logs")
        else MutableStateFlow(emptyList())

    // AI States
    private val _tutorAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val tutorAiState: StateFlow<AiStreamState> = _tutorAiState.asStateFlow()

    private val _learningPathState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val learningPathState: StateFlow<AiStreamState> = _learningPathState.asStateFlow()

    private val _uchambuziState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val uchambuziState: StateFlow<AiStreamState> = _uchambuziState.asStateFlow()

    private val _innovationPlanState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val innovationPlanState: StateFlow<AiStreamState> = _innovationPlanState.asStateFlow()

    private val _lastMissingTopicSuggestion = MutableStateFlow<Pair<String, String>?>(null)
    val lastMissingTopicSuggestion: StateFlow<Pair<String, String>?> = _lastMissingTopicSuggestion.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                repo.ensureUserProfile(
                    uid = user.uid,
                    fullName = user.displayName ?: "EduServe Learner",
                    email = user.email,
                    schoolName = "",
                    formLevel = if (isVerifiedOwner) "Teacher/Admin" else "Form 4",
                    language = "SW",
                    requestedRole = if (isVerifiedOwner) "OWNER" else "STUDENT"
                )
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showMessage(msg: String) {
        _bannerMessage.value = msg
    }

    fun setPortalMode(mode: PortalMode) {
        val role = UserRole.safeParse(userProfile.value?.role)
        when (mode) {
            PortalMode.STUDENT -> _portalMode.value = mode
            PortalMode.TEACHER -> if (role == UserRole.TEACHER || isVerifiedOwner) {
                _portalMode.value = mode
            } else {
                showMessage("Switch to Teacher profile in Account to access Teacher Portal.")
            }
            PortalMode.OWNER -> if (isVerifiedOwner) {
                _portalMode.value = mode
            } else {
                showMessage("Owner Portal is restricted to verified administrators.")
            }
        }
    }

    fun toggleLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(lang)
            userProfile.value?.let { p ->
                repo.updateProfilePreferences(
                    fullName = p.fullName,
                    schoolName = p.schoolName.orEmpty(),
                    formLevel = p.formLevel,
                    language = lang.code
                )
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun saveProfile(
        fullName: String,
        schoolName: String,
        formLevel: String,
        lang: AppLanguage,
        teacherQual: String? = null,
        teacherSpecialty: String? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            prefs.setLanguage(lang)
            val res = repo.updateProfilePreferences(
                fullName = fullName,
                schoolName = schoolName,
                formLevel = formLevel,
                language = lang.code,
                teacherQualification = teacherQual,
                teacherSpecialty = teacherSpecialty
            )
            _isBusy.value = false
            _bannerMessage.value = if (res.isSuccess) "Profile updated." else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun updateNotificationPrefs(newContent: Boolean, examsPref: Boolean, updates: Boolean, account: Boolean) {
        val p = userProfile.value ?: return
        viewModelScope.launch {
            val res = repo.updateProfilePreferences(
                fullName = p.fullName,
                schoolName = p.schoolName.orEmpty(),
                formLevel = p.formLevel,
                language = p.language,
                notifNewContent = newContent,
                notifExams = examsPref,
                notifUpdates = updates,
                notifAccount = account
            )
            if (res.isSuccess) showMessage("Notification preferences saved.")
        }
    }

    // --- AI TUTOR ---
    fun askAiTutor(question: String, selectedSubject: String) {
        val cleanQ = question.trim()
        if (cleanQ.isBlank()) return
        if (!isOnline.value) {
            _tutorAiState.value = AiStreamState.Error(
                if (language.value == AppLanguage.SW) "AI Tutor inahitaji internet. Tumia Offline Centre kusoma notes zilizopakuliwa."
                else "AI Tutor requires an active internet connection. Use Offline Centre for downloaded notes."
            )
            return
        }

        val qLower = cleanQ.lowercase()
        val matched = libraryItems.value.filter { item ->
            qLower.contains(item.topic.lowercase()) ||
                qLower.contains(item.subject.lowercase()) ||
                item.title.lowercase().split(" ").any { w -> w.length > 4 && qLower.contains(w) }
        }
        val detectedSubject = selectedSubject.takeIf { it != "All" && it.isNotBlank() }
            ?: TANZANIA_SUBJECTS.firstOrNull { qLower.contains(it.lowercase()) }
            ?: matched.firstOrNull()?.subject
            ?: "General"

        viewModelScope.launch {
            _tutorAiState.value = AiStreamState.Loading
            val hasLibraryMatch = matched.isNotEmpty()
            repo.saveTutorMessage("USER", cleanQ, detectedSubject, cleanQ.take(60), "USER", false)
            try {
                val reply = ai.streamTutorReply(
                    question = cleanQ,
                    formLevel = userProfile.value?.formLevel ?: "Form 4",
                    language = language.value,
                    history = tutorMessages.value,
                    matchedLibraryItems = matched,
                    onChunk = { partial -> _tutorAiState.value = AiStreamState.Streaming(partial) }
                )
                if (reply.isBlank()) {
                    _tutorAiState.value = AiStreamState.Error("Empty AI response. Please try again.")
                    return@launch
                }
                repo.saveTutorMessage(
                    sender = "AI",
                    text = reply,
                    subject = detectedSubject,
                    topic = cleanQ.take(60),
                    sourceType = if (hasLibraryMatch) "VERIFIED_LIBRARY" else "AI_EXPLANATION",
                    missingContentSuggested = !hasLibraryMatch
                )
                if (!hasLibraryMatch) {
                    _lastMissingTopicSuggestion.value = detectedSubject to cleanQ.take(100)
                } else {
                    _lastMissingTopicSuggestion.value = null
                }
                _tutorAiState.value = AiStreamState.Success(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e("EduServeVM", "AI Tutor timeout", e)
                _tutorAiState.value = AiStreamState.Error("AI Tutor timed out. Check connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EduServeVM", "AI Tutor error", e)
                _tutorAiState.value = AiStreamState.Error(e.localizedMessage ?: "AI Tutor request failed.")
            }
        }
    }

    fun requestMissingContent(subject: String, topic: String, contextNote: String) {
        val form = userProfile.value?.formLevel ?: "Form 4"
        val langCode = language.value.code
        viewModelScope.launch {
            if (isOnline.value) {
                val res = repo.submitMissingContentRequest(subject, topic, form, langCode, contextNote)
                if (res.isSuccess) {
                    _lastMissingTopicSuggestion.value = null
                    showMessage(
                        if (language.value == AppLanguage.SW) "Ombi limetumwa kwa AI Uchambuzi na Owner!"
                        else "Request sent to AI Uchambuzi & Owner!"
                    )
                } else {
                    showMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to submit request.")
                }
            } else {
                val payload = JSONObject().apply {
                    put("subject", subject)
                    put("topic", topic)
                    put("formLevel", form)
                    put("language", langCode)
                    put("questionContext", contextNote)
                }.toString()
                offlineDao.enqueueSync(PendingSyncEntity(actionType = "CONTENT_REQUEST", payloadJson = payload))
                showMessage("Saved offline — will sync to AI Uchambuzi when online.")
            }
        }
    }

    // --- LIBRARY & OFFLINE ---
    fun downloadForOffline(item: LibraryItem) {
        viewModelScope.launch {
            offlineDao.saveResource(
                OfflineResourceEntity(
                    id = item.id.ifBlank { item.title.hashCode().toString() },
                    title = item.title,
                    subject = item.subject,
                    topic = item.topic,
                    formLevel = item.formLevel,
                    language = item.language,
                    contentType = item.contentType,
                    accessTier = item.accessTier,
                    bodyContent = item.bodyContent,
                    authorName = item.authorName
                )
            )
            showMessage(
                if (language.value == AppLanguage.SW) "Imehifadhiwa kwenye Offline Centre."
                else "Saved to Offline Centre."
            )
        }
    }

    fun removeOfflineResource(id: String) {
        viewModelScope.launch { offlineDao.deleteResource(id) }
    }

    fun cacheExamOffline(exam: ExamItem) {
        viewModelScope.launch {
            offlineDao.saveExam(
                OfflineExamEntity(
                    id = exam.id,
                    title = exam.title,
                    subject = exam.subject,
                    formLevel = exam.formLevel,
                    language = exam.language,
                    durationMinutes = exam.durationMinutes,
                    accessTier = exam.accessTier,
                    questionsJson = exam.questionsJson
                )
            )
            showMessage("Exam cached for offline practice.")
        }
    }

    fun markLessonComplete(item: LibraryItem, completed: Boolean) {
        viewModelScope.launch {
            if (isOnline.value) {
                repo.markLessonProgress(item, completed)
            } else {
                val payload = JSONObject().apply {
                    put("itemId", item.id)
                    put("title", item.title)
                    put("subject", item.subject)
                    put("topic", item.topic)
                    put("completed", completed)
                }.toString()
                offlineDao.enqueueSync(PendingSyncEntity(actionType = "PROGRESS", payloadJson = payload))
            }
            showMessage(if (completed) "Marked complete!" else "Progress updated.")
        }
    }

    fun recordExamAttempt(exam: ExamItem, score: Int, total: Int, weakTopics: String) {
        viewModelScope.launch {
            if (isOnline.value) {
                repo.saveExamAttempt(
                    ExamAttempt(
                        examId = exam.id,
                        examTitle = exam.title,
                        subject = exam.subject,
                        score = score.toLong(),
                        totalQuestions = total.toLong(),
                        weakTopics = weakTopics
                    )
                )
            } else {
                val payload = JSONObject().apply {
                    put("examId", exam.id)
                    put("examTitle", exam.title)
                    put("subject", exam.subject)
                    put("score", score)
                    put("totalQuestions", total)
                    put("weakTopics", weakTopics)
                }.toString()
                offlineDao.enqueueSync(PendingSyncEntity(actionType = "EXAM_ATTEMPT", payloadJson = payload))
            }
        }
    }

    fun syncPendingQueue() {
        if (!isOnline.value) {
            showMessage("Still offline. Connect to internet to sync.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val pending = offlineDao.getAllPendingSync()
            var synced = 0
            pending.forEach { entry ->
                val obj = JSONObject(entry.payloadJson)
                val ok = when (entry.actionType) {
                    "CONTENT_REQUEST" -> repo.submitMissingContentRequest(
                        obj.optString("subject"),
                        obj.optString("topic"),
                        obj.optString("formLevel", "Form 4"),
                        obj.optString("language", "SW"),
                        obj.optString("questionContext")
                    ).isSuccess
                    "EXAM_ATTEMPT" -> repo.saveExamAttempt(
                        ExamAttempt(
                            examId = obj.optString("examId"),
                            examTitle = obj.optString("examTitle"),
                            subject = obj.optString("subject"),
                            score = obj.optLong("score"),
                            totalQuestions = obj.optLong("totalQuestions", 1L),
                            weakTopics = obj.optString("weakTopics")
                        )
                    ).isSuccess
                    "PROGRESS" -> repo.markLessonProgress(
                        LibraryItem(
                            id = obj.optString("itemId"),
                            title = obj.optString("title"),
                            subject = obj.optString("subject"),
                            topic = obj.optString("topic")
                        ),
                        obj.optBoolean("completed", true)
                    ).isSuccess
                    else -> true
                }
                if (ok) {
                    offlineDao.deletePendingSync(entry.localId)
                    synced++
                }
            }
            _isBusy.value = false
            showMessage("Synced $synced pending offline record(s).")
        }
    }

    // --- LEARNING PATH ---
    fun generateLearningPath() {
        if (!isOnline.value) {
            _learningPathState.value = AiStreamState.Error("Internet connection required for AI Learning Path.")
            return
        }
        viewModelScope.launch {
            _learningPathState.value = AiStreamState.Loading
            try {
                val completed = learningProgress.value.filter { it.completed }.map { it.title }
                val weak = examAttempts.value.mapNotNull { it.weakTopics.takeIf(String::isNotBlank) }.distinct()
                val text = ai.generateLearningPath(
                    formLevel = userProfile.value?.formLevel ?: "Form 4",
                    language = language.value,
                    completedTitles = completed,
                    weakTopics = weak,
                    availableSubjects = libraryItems.value.map { it.subject }.distinct().ifEmpty { TANZANIA_SUBJECTS.take(6) },
                    onChunk = { _learningPathState.value = AiStreamState.Streaming(it) }
                )
                _learningPathState.value = AiStreamState.Success(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _learningPathState.value = AiStreamState.Error(e.localizedMessage ?: "Failed to build learning path.")
            }
        }
    }

    // --- TEACHER PORTAL ---
    fun submitTeacherContent(
        title: String,
        description: String,
        subject: String,
        topic: String,
        formLevel: String,
        langCode: String,
        contentType: String,
        requestedTier: String,
        bodyContent: String,
        mediaUrl: String,
        sourceAttr: String,
        copyrightOk: Boolean,
        asDraft: Boolean
    ) {
        if (title.trim().length < 2 || bodyContent.trim().length < 10) {
            showMessage("Enter a title and meaningful lesson content.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.createSubmission(
                ContentSubmission(
                    title = title,
                    description = description,
                    subject = subject,
                    topic = topic,
                    formLevel = formLevel,
                    language = langCode,
                    contentType = contentType,
                    requestedTier = requestedTier,
                    origin = "TEACHER",
                    authorName = userProfile.value?.fullName ?: "Teacher",
                    bodyContent = bodyContent,
                    mediaUrl = mediaUrl,
                    sourceAttribution = sourceAttr,
                    copyrightConfirmed = copyrightOk,
                    status = if (asDraft) "DRAFT" else "PENDING"
                )
            )
            _isBusy.value = false
            showMessage(
                if (res.isSuccess) if (asDraft) "Saved as draft." else "Submitted to Entrance Door for review!"
                else res.exceptionOrNull()?.localizedMessage ?: "Submission failed."
            )
        }
    }

    // --- OWNER: STARTER SEED ---
    fun seedStarterCurriculumPack() {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            _isBusy.value = true
            StarterCurriculum.sampleLibraryItems.forEach { repo.publishLibraryItem(it) }
            StarterCurriculum.sampleExams.forEach { repo.publishExam(it) }
            StarterCurriculum.sampleAnnouncements.forEach { repo.publishAnnouncement(it) }
            repo.updatePublicConfig(publicConfig.value)
            _isBusy.value = false
            showMessage("Starter Curriculum Pack published to Firestore!")
        }
    }

    // --- OWNER: AI SPECIAL ---
    fun setAiSpecialEnabled(enabled: Boolean) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            val res = repo.updatePublicConfig(publicConfig.value.copy(aiSpecialEnabled = enabled))
            showMessage(
                if (res.isSuccess) if (enabled) "AI Special STARTED." else "AI Special STOPPED."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to update AI Special state."
            )
        }
    }

    fun runAiSpecialResearch(subject: String, topic: String, formLevel: String, lang: AppLanguage, contentType: String) {
        if (!isVerifiedOwner) return
        if (!publicConfig.value.aiSpecialEnabled) {
            showMessage("Press START AI SPECIAL RESEARCH first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val draft = ai.generateAiSpecialDraft(subject, topic, formLevel, lang, contentType)
                val res = repo.createSubmission(
                    ContentSubmission(
                        title = draft.title,
                        description = draft.description,
                        subject = subject,
                        topic = topic,
                        formLevel = formLevel,
                        language = lang.code,
                        contentType = contentType,
                        requestedTier = "DRAFT",
                        approvedTier = "DRAFT",
                        origin = "AI_SPECIAL",
                        authorName = "AI Special Creator",
                        bodyContent = draft.bodyContent,
                        sourceAttribution = draft.sourceAttribution,
                        copyrightConfirmed = true,
                        status = "PENDING",
                        aiReviewSummary = "Generated by AI Special — awaiting Owner Entrance Door approval."
                    )
                )
                showMessage(if (res.isSuccess) "AI Special draft sent to Entrance Door!" else res.exceptionOrNull()?.localizedMessage ?: "Save failed.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "AI Special research failed.")
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- OWNER: ENTRANCE DOOR ---
    fun runAiReviewOnSubmission(sub: ContentSubmission) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = ai.reviewSubmissionForEntranceDoor(sub)
                val summary = "Rec: ${result.recommendedAction} | Fit: ${result.curriculumFit} | Copyright: ${result.copyrightStatus} | ${result.summary}"
                repo.reviewSubmission(sub, "UNDER_REVIEW", sub.approvedTier, sub.reviewerNote, summary)
                showMessage("AI quality check saved for ${sub.title}.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(e.localizedMessage ?: "AI review failed.")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun decideEntranceDoor(sub: ContentSubmission, newStatus: String, tier: String, note: String) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.reviewSubmission(sub, newStatus, tier, note)
            _isBusy.value = false
            showMessage(if (res.isSuccess) "Updated: $newStatus ($tier)" else res.exceptionOrNull()?.localizedMessage ?: "Update failed.")
        }
    }

    // --- OWNER: BULK UPLOAD METADATA ---
    fun submitBulkBatch(items: List<ContentSubmission>) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            _isBusy.value = true
            var ok = 0
            items.forEach {
                if (repo.createSubmission(it.copy(origin = "BULK_ADMIN", status = "PENDING")).isSuccess) ok++
            }
            _isBusy.value = false
            showMessage("Queued $ok/${items.size} bulk items into Entrance Door.")
        }
    }

    // --- OWNER: AI UCHAMBUZI ---
    fun runAiUchambuzi() {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            _uchambuziState.value = AiStreamState.Loading
            try {
                val themes = allFeedback.value.map { "${it.category}: ${it.subject} — ${it.message.take(120)}" }
                val report = ai.generateUchambuziReport(
                    gaps = topicGaps.value,
                    feedbackSummaries = themes,
                    language = language.value,
                    onChunk = { _uchambuziState.value = AiStreamState.Streaming(it) }
                )
                _uchambuziState.value = AiStreamState.Success(report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uchambuziState.value = AiStreamState.Error(e.localizedMessage ?: "AI Uchambuzi failed.")
            }
        }
    }

    // --- FEEDBACK & ANNOUNCEMENTS ---
    fun submitFeedback(category: String, subject: String, message: String) {
        if (subject.trim().length < 2 || message.trim().length < 4) {
            showMessage("Please fill subject and message.")
            return
        }
        viewModelScope.launch {
            val res = repo.submitFeedback(userProfile.value?.role ?: "STUDENT", category, subject, message)
            showMessage(if (res.isSuccess) "Feedback sent!" else res.exceptionOrNull()?.localizedMessage ?: "Failed.")
        }
    }

    fun replyFeedback(item: FeedbackItem, status: String, reply: String) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            val res = repo.respondToFeedback(item, status, reply)
            showMessage(if (res.isSuccess) "Feedback updated & user notified." else "Update failed.")
        }
    }

    fun publishAnnouncement(title: String, summary: String, category: String, source: String, url: String, audience: String) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            val res = repo.publishAnnouncement(
                AnnouncementItem(
                    title = title,
                    summary = summary,
                    category = category,
                    sourceLabel = source.ifBlank { "EduServe Editorial" },
                    externalUrl = url,
                    targetAudience = audience
                )
            )
            showMessage(if (res.isSuccess) "Announcement published!" else res.exceptionOrNull()?.localizedMessage ?: "Failed.")
        }
    }

    // --- SUBSCRIPTIONS & FINANCE ---
    fun createSandboxPayment(gateway: String, phoneHint: String) {
        val cfg = publicConfig.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.createSandboxPaymentReference(cfg.premiumPriceTzs, cfg.premiumDurationDays, gateway, phoneHint)
            _isBusy.value = false
            showMessage(
                if (res.isSuccess) "Sandbox ref created: ${res.getOrNull()}. Awaiting server-side webhook verification."
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to create reference."
            )
        }
    }

    fun saveSubscriptionPricing(priceTzs: Long, durationDays: Long, version: String, notes: String) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            val res = repo.updatePublicConfig(
                publicConfig.value.copy(
                    premiumPriceTzs = priceTzs,
                    premiumDurationDays = durationDays,
                    currentVersion = version,
                    releaseNotes = notes
                )
            )
            showMessage(if (res.isSuccess) "Subscription & version settings saved." else "Save failed.")
        }
    }

    fun savePayoutConfig(primaryLabel: String, secondaryLabel: String, primaryPct: Long, secondaryPct: Long) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            val res = repo.saveAdminFinanceConfig(
                AdminFinanceConfig(
                    primaryAccountLabel = primaryLabel,
                    secondaryAccountLabel = secondaryLabel,
                    primaryPercent = primaryPct,
                    secondaryPercent = secondaryPct,
                    gatewayMode = "SANDBOX_PENDING_CREDENTIALS"
                )
            )
            showMessage(if (res.isSuccess) "Payout split saved (100% validated)." else res.exceptionOrNull()?.localizedMessage ?: "Failed.")
        }
    }

    // --- INNOVATION LAB ---
    fun runInnovationLabAnalysis(instruction: String, targetVersion: String) {
        if (!isVerifiedOwner || instruction.trim().length < 4) return
        viewModelScope.launch {
            _innovationPlanState.value = AiStreamState.Loading
            try {
                val plan = ai.generateInnovationPlan(
                    ownerInstruction = instruction,
                    currentVersion = publicConfig.value.currentVersion,
                    onChunk = { _innovationPlanState.value = AiStreamState.Streaming(it) }
                )
                repo.saveImprovementIdea(
                    ImprovementIdea(
                        prompt = instruction,
                        aiPlanSummary = plan,
                        targetVersion = targetVersion.ifBlank { "1.1.0" },
                        status = "PLANNED"
                    )
                )
                _innovationPlanState.value = AiStreamState.Success(plan)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _innovationPlanState.value = AiStreamState.Error(e.localizedMessage ?: "Innovation plan failed.")
            }
        }
    }

    fun updateIdeaStatus(idea: ImprovementIdea, status: String) {
        if (!isVerifiedOwner) return
        viewModelScope.launch {
            repo.updateImprovementIdeaStatus(idea.id, status)
            if (status == "RELEASED") {
                repo.updatePublicConfig(
                    publicConfig.value.copy(
                        currentVersion = idea.targetVersion,
                        releaseNotes = idea.prompt.take(240)
                    )
                )
                repo.publishAnnouncement(
                    AnnouncementItem(
                        title = "App Update v${idea.targetVersion}",
                        summary = idea.prompt.take(300),
                        category = "APP_UPDATE",
                        sourceLabel = "EduServe Release Log",
                        targetAudience = "ALL"
                    )
                )
            }
            showMessage("Lab proposal updated to $status.")
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repo.markNotificationSeen(id) }
    }
}
