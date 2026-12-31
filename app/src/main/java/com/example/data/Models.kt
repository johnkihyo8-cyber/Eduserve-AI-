package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    STUDENT, TEACHER, OWNER;

    companion object {
        fun safeParse(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class AccessTier {
    FREE, PREMIUM;

    companion object {
        fun safeParse(raw: String?): AccessTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class ContentType(val labelEn: String, val labelSw: String) {
    TEXTBOOK("Textbook", "Kitabu"),
    NOTES("Notes", "Notes"),
    SUMMARY("Summary", "Muhtasari"),
    PAST_PAPER("Past Paper", "Mtihani uliopita"),
    VIDEO("Video Lesson", "Somo la Video"),
    QA("Q&A", "Maswali & Majibu");

    companion object {
        fun safeParse(raw: String?): ContentType =
            entries.firstOrNull { it.name == raw } ?: NOTES
    }
}

enum class SubmissionStatus {
    DRAFT, PENDING, UNDER_REVIEW, APPROVED, NEEDS_CHANGES, REJECTED, PUBLISHED;

    companion object {
        fun safeParse(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class RequestStatus {
    SUBMITTED, PENDING, UNDER_RESEARCH, UNDER_REVIEW, PUBLISHED, REJECTED;

    companion object {
        fun safeParse(raw: String?): RequestStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class FeedbackCategory(val labelEn: String, val labelSw: String) {
    FEEDBACK("Feedback", "Maoni"),
    BUG("Bug Report", "Hitilafu"),
    FEATURE_REQUEST("Feature Idea", "Kipengele kipya"),
    CONTENT_CORRECTION("Correction", "Marekebisho"),
    COMPLAINT("Complaint", "Malalamiko");

    companion object {
        fun safeParse(raw: String?): FeedbackCategory =
            entries.firstOrNull { it.name == raw } ?: FEEDBACK
    }
}

enum class FeedbackStatus {
    PENDING, INVESTIGATING, IN_PROGRESS, RESOLVED, REJECTED;

    companion object {
        fun safeParse(raw: String?): FeedbackStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String? = null,
    val schoolName: String? = null,
    val formLevel: String = "Form 4",
    val language: String = "SW",
    val role: String = "STUDENT",
    val teacherQualification: String? = null,
    val teacherSubjectSpecialty: String? = null,
    val teacherVerified: Boolean = false,
    val subscriptionTier: String = "FREE",
    val subscriptionExpiresAtMs: Long = 0L,
    val notifNewContent: Boolean = true,
    val notifExams: Boolean = true,
    val notifUpdates: Boolean = true,
    val notifAccount: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val topic: String = "",
    val formLevel: String = "Form 2",
    val language: String = "EN",
    val contentType: String = "NOTES",
    val accessTier: String = "FREE",
    val bodyContent: String = "",
    val mediaUrl: String = "",
    val sourceAttribution: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val status: String = "PUBLISHED",
    val offlineAllowed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentSubmission(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val topic: String = "",
    val formLevel: String = "Form 2",
    val language: String = "EN",
    val contentType: String = "NOTES",
    val requestedTier: String = "FREE",
    val approvedTier: String = "DRAFT",
    val origin: String = "TEACHER",
    val authorId: String = "",
    val authorName: String = "",
    val bodyContent: String = "",
    val mediaUrl: String = "",
    val sourceAttribution: String = "",
    val copyrightConfirmed: Boolean = true,
    val status: String = "PENDING",
    val aiReviewSummary: String = "",
    val reviewerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentRequest(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val subject: String = "",
    val topic: String = "",
    val formLevel: String = "Form 2",
    val language: String = "SW",
    val questionContext: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopicGap(
    @DocumentId val id: String = "",
    val subject: String = "",
    val topic: String = "",
    val formLevel: String = "Form 2",
    val language: String = "SW",
    val requestCount: Long = 1L,
    val urgency: String = "LOW",
    val status: String = "OPEN",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamQuestion(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val topic: String = "",
    val shortAnswerHint: String = ""
)

@Keep
@IgnoreExtraProperties
data class ExamItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val formLevel: String = "Form 4",
    val language: String = "EN",
    val durationMinutes: Long = 20L,
    val accessTier: String = "FREE",
    val status: String = "PUBLISHED",
    val questionsJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val subject: String = "",
    val score: Long = 0L,
    val totalQuestions: Long = 1L,
    val weakTopics: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningProgress(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val title: String = "",
    val subject: String = "",
    val topic: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "EDUCATION_NEWS",
    val sourceLabel: String = "",
    val externalUrl: String = "",
    val targetAudience: String = "ALL",
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeedbackItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userRole: String = "STUDENT",
    val category: String = "FEEDBACK",
    val subject: String = "",
    val message: String = "",
    val status: String = "PENDING",
    val ownerReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceCode: String = "",
    val amountTzs: Long = 3000L,
    val durationDays: Long = 30L,
    val gateway: String = "SELCOM_SANDBOX",
    val phoneHint: String = "",
    val status: String = "PENDING_VERIFICATION",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicAppConfig(
    @DocumentId val id: String = "platform",
    val premiumPriceTzs: Long = 3000L,
    val premiumDurationDays: Long = 30L,
    val aiSpecialEnabled: Boolean = false,
    val currentVersion: String = "1.0.0",
    val releaseNotes: String = "Initial EduServe AI release.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminFinanceConfig(
    @DocumentId val id: String = "finance",
    val primaryAccountLabel: String = "Primary Business Account (Pending Setup)",
    val secondaryAccountLabel: String = "Teacher Royalty Pool (Pending Setup)",
    val primaryPercent: Long = 70L,
    val secondaryPercent: Long = 30L,
    val gatewayMode: String = "SANDBOX_PENDING_CREDENTIALS",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ImprovementIdea(
    @DocumentId val id: String = "",
    val prompt: String = "",
    val aiPlanSummary: String = "",
    val targetVersion: String = "1.1.0",
    val status: String = "PROPOSED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TutorMessage(
    @DocumentId val id: String = "",
    val sender: String = "USER",
    val text: String = "",
    val subject: String = "",
    val topic: String = "",
    val sourceType: String = "USER",
    val missingContentSuggested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "CONTENT",
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
