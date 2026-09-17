package com.supremeaiventures.supertranscriber

import android.net.Uri

data class AuthSession(
    val accessToken: String,
    val idToken: String,
    val refreshToken: String,
    val email: String,
)

enum class JobStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED,
    UNKNOWN;

    companion object {
        fun from(value: String): JobStatus = entries.firstOrNull { it.name == value } ?: UNKNOWN
    }
}

data class JobSummary(
    val createdAt: String,
    val durationSeconds: Int,
    val failureReason: String,
    val fileName: String,
    val jobId: String,
    val status: JobStatus,
    val updatedAt: String,
    val wordCount: Int,
)

data class JobDetail(
    val summary: JobSummary,
    val rawTranscript: String?,
    val s3Key: String,
    val transcriptText: String?,
)

data class JobsPage(
    val items: List<JobSummary>,
    val nextCursor: String?,
)

data class UploadTarget(
    val jobId: String,
    val presignedUrl: String,
    val s3Key: String,
)

data class SelectedAudio(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val extension: String,
    val contentType: String,
    val durationSeconds: Int,
)
