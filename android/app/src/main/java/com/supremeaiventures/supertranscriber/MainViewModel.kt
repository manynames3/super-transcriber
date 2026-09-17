package com.supremeaiventures.supertranscriber

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.min

enum class AppScreen {
    LOGIN,
    REGISTER,
    VERIFY,
    DASHBOARD,
    TRANSCRIPT,
}

data class AppUiState(
    val screen: AppScreen = AppScreen.LOGIN,
    val session: AuthSession? = null,
    val pendingVerificationEmail: String = "",
    val jobs: List<JobSummary> = emptyList(),
    val nextCursor: String? = null,
    val isLoadingJobs: Boolean = false,
    val isInspectingAudio: Boolean = false,
    val selectedAudio: SelectedAudio? = null,
    val isUploading: Boolean = false,
    val uploadProgress: Int = 0,
    val currentJobId: String? = null,
    val transcriptJob: JobDetail? = null,
    val isPolling: Boolean = false,
    val isRetrying: Boolean = false,
    val pollingTimedOut: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private val config = runtimeConfig
    private val cognito = CognitoClient(config)
    private val api = ApiClient(
        config = config,
        cognito = cognito,
        sessionProvider = { _state.value.session },
        sessionUpdater = { nextSession -> _state.update { it.copy(session = nextSession) } },
        onSessionExpired = ::expireSession,
    )
    private val uploader = S3Uploader(application.applicationContext)
    private var pollingJob: Job? = null

    fun showLogin() {
        stopPolling()
        _state.update { it.copy(screen = AppScreen.LOGIN, errorMessage = null, infoMessage = null) }
    }

    fun showRegister() {
        _state.update { it.copy(screen = AppScreen.REGISTER, errorMessage = null, infoMessage = null) }
    }

    fun login(email: String, password: String) {
        if (_state.value.isLoadingJobs || email.isBlank() || password.isBlank()) {
            if (email.isBlank() || password.isBlank()) showError("Email and password are required.")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoadingJobs = true, errorMessage = null, infoMessage = null) }
            try {
                val session = cognito.login(email.trim(), password)
                _state.update {
                    it.copy(
                        screen = AppScreen.DASHBOARD,
                        session = session,
                        isLoadingJobs = false,
                        jobs = emptyList(),
                        nextCursor = null,
                    )
                }
                runCatching { loadJobsInternal() }
                    .onFailure { showError(messageFor(it)) }
            } catch (error: Exception) {
                _state.update { it.copy(isLoadingJobs = false) }
                showError(messageFor(error))
            }
        }
    }

    fun register(email: String, password: String, confirmation: String) {
        if (email.isBlank() || password.isBlank()) {
            showError("Email and password are required.")
            return
        }
        if (password != confirmation) {
            showError("Passwords do not match.")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoadingJobs = true, errorMessage = null, infoMessage = null) }
            try {
                cognito.register(email.trim(), password)
                _state.update {
                    it.copy(
                        screen = AppScreen.VERIFY,
                        pendingVerificationEmail = email.trim(),
                        isLoadingJobs = false,
                        infoMessage = "Check your email for the 6-digit verification code.",
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(isLoadingJobs = false) }
                showError(messageFor(error))
            }
        }
    }

    fun verify(code: String) {
        val email = _state.value.pendingVerificationEmail
        if (email.isBlank() || code.length != 6 || code.any { !it.isDigit() }) {
            showError("Enter the 6-digit verification code.")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoadingJobs = true, errorMessage = null, infoMessage = null) }
            try {
                cognito.verify(email, code)
                _state.update {
                    it.copy(
                        screen = AppScreen.LOGIN,
                        pendingVerificationEmail = "",
                        isLoadingJobs = false,
                        infoMessage = "Email verified. Sign in to continue.",
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(isLoadingJobs = false) }
                showError(messageFor(error))
            }
        }
    }

    fun selectAudio(uri: android.net.Uri) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    selectedAudio = null,
                    isInspectingAudio = true,
                    errorMessage = null,
                    infoMessage = null,
                )
            }
            try {
                val audio = AudioInspector.inspect(getApplication(), uri)
                _state.update { it.copy(selectedAudio = audio, isInspectingAudio = false) }
            } catch (error: Exception) {
                _state.update { it.copy(isInspectingAudio = false) }
                showError(messageFor(error))
            }
        }
    }

    fun clearSelectedAudio() {
        if (!_state.value.isUploading) {
            _state.update { it.copy(selectedAudio = null, uploadProgress = 0, errorMessage = null) }
        }
    }

    fun submitUpload() {
        val audio = _state.value.selectedAudio
        if (audio == null || _state.value.isUploading) {
            showError("Select a valid MP3 or M4A file first.")
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isUploading = true,
                    uploadProgress = 0,
                    errorMessage = null,
                    infoMessage = null,
                )
            }
            try {
                val target = api.requestUploadUrl(audio.extension)
                uploader.upload(audio, target.presignedUrl) { progress ->
                    _state.update { current -> current.copy(uploadProgress = progress) }
                }
                val jobId = api.startTranscription(audio, target.s3Key)
                runCatching { loadJobsInternal() }
                _state.update { it.copy(isUploading = false, selectedAudio = null, uploadProgress = 100) }
                beginPolling(jobId)
            } catch (error: Exception) {
                _state.update { it.copy(isUploading = false) }
                showError(messageFor(error))
            }
        }
    }

    fun loadJobs() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingJobs = true, errorMessage = null) }
            try {
                loadJobsInternal()
            } catch (error: Exception) {
                showError(messageFor(error))
            } finally {
                _state.update { it.copy(isLoadingJobs = false) }
            }
        }
    }

    fun loadMoreJobs() {
        val cursor = _state.value.nextCursor ?: return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingJobs = true, errorMessage = null) }
            try {
                val page = api.listJobs(cursor)
                _state.update {
                    it.copy(
                        jobs = (it.jobs + page.items).distinctBy(JobSummary::jobId),
                        nextCursor = page.nextCursor,
                    )
                }
            } catch (error: Exception) {
                showError(messageFor(error))
            } finally {
                _state.update { it.copy(isLoadingJobs = false) }
            }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            try {
                api.deleteJob(jobId)
                _state.update { it.copy(jobs = it.jobs.filterNot { job -> job.jobId == jobId }) }
            } catch (error: Exception) {
                showError(messageFor(error))
            }
        }
    }

    fun openTranscript(jobId: String) {
        beginPolling(jobId)
    }

    fun retryTranscript() {
        val detail = _state.value.transcriptJob ?: return
        if (detail.s3Key.isBlank() || _state.value.isRetrying) return

        viewModelScope.launch {
            _state.update { it.copy(isRetrying = true, errorMessage = null, pollingTimedOut = false) }
            try {
                val jobId = api.startTranscription(
                    fileName = detail.summary.fileName,
                    durationSeconds = detail.summary.durationSeconds,
                    s3Key = detail.s3Key,
                )
                _state.update { it.copy(isRetrying = false) }
                beginPolling(jobId)
            } catch (error: Exception) {
                _state.update { it.copy(isRetrying = false) }
                showError(messageFor(error))
            }
        }
    }

    fun logout() {
        val previousSession = _state.value.session
        stopPolling()
        _state.value = AppUiState(screen = AppScreen.LOGIN)
        if (previousSession != null) {
            viewModelScope.launch { runCatching { cognito.logout(previousSession) } }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun handleBack(): Boolean {
        return when (_state.value.screen) {
            AppScreen.TRANSCRIPT -> {
                stopPolling()
                _state.update { it.copy(screen = AppScreen.DASHBOARD, transcriptJob = null, currentJobId = null) }
                true
            }

            AppScreen.REGISTER,
            AppScreen.VERIFY,
            -> {
                showLogin()
                true
            }

            else -> false
        }
    }

    private suspend fun loadJobsInternal() {
        val page = api.listJobs()
        _state.update { it.copy(jobs = page.items, nextCursor = page.nextCursor) }
    }

    private fun beginPolling(jobId: String) {
        stopPolling()
        _state.update {
            it.copy(
                screen = AppScreen.TRANSCRIPT,
                currentJobId = jobId,
                transcriptJob = null,
                isPolling = true,
                pollingTimedOut = false,
                errorMessage = null,
                infoMessage = null,
            )
        }

        pollingJob = viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            var intervalSeconds = 3L
            try {
                while (SystemClock.elapsedRealtime() - startedAt < POLLING_TIMEOUT_MS) {
                    val detail = api.getJob(jobId)
                    if (_state.value.currentJobId != jobId) return@launch
                    _state.update { it.copy(transcriptJob = detail, errorMessage = null) }

                    if (detail.summary.status == JobStatus.COMPLETED || detail.summary.status == JobStatus.FAILED) {
                        return@launch
                    }

                    val elapsed = SystemClock.elapsedRealtime() - startedAt
                    val remaining = POLLING_TIMEOUT_MS - elapsed
                    delay(min(intervalSeconds * 1_000L, remaining.coerceAtLeast(0L)))
                    intervalSeconds = (intervalSeconds * 2).coerceAtMost(30L)
                }

                if (_state.value.currentJobId == jobId) {
                    _state.update { it.copy(pollingTimedOut = true) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (_state.value.currentJobId == jobId) showError(messageFor(error))
            } finally {
                if (_state.value.currentJobId == jobId) {
                    _state.update { it.copy(isPolling = false) }
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun expireSession() {
        stopPolling()
        _state.update {
            it.copy(
                screen = AppScreen.LOGIN,
                session = null,
                jobs = emptyList(),
                transcriptJob = null,
                currentJobId = null,
                errorMessage = "Your session has expired. Please sign in again.",
                infoMessage = null,
            )
        }
    }

    private fun showError(message: String) {
        _state.update { it.copy(errorMessage = message, infoMessage = null) }
    }

    private fun messageFor(error: Throwable): String {
        return error.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
    }

    companion object {
        private const val POLLING_TIMEOUT_MS = 15L * 60L * 1_000L
    }
}
