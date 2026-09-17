package com.supremeaiventures.supertranscriber

import android.content.ClipData
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant

@Composable
fun SuperTranscriberApp(
    viewModel: MainViewModel,
    onPickAudio: () -> Unit,
    onSaveDocument: (fileName: String, mimeType: String, content: String) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.ink),
    ) {
        when (state.screen) {
            AppScreen.LOGIN -> LoginScreen(state, viewModel)
            AppScreen.REGISTER -> RegisterScreen(state, viewModel)
            AppScreen.VERIFY -> VerifyScreen(state, viewModel)
            AppScreen.DASHBOARD -> DashboardScreen(state, viewModel, onPickAudio)
            AppScreen.TRANSCRIPT -> TranscriptScreen(state, viewModel, onSaveDocument)
        }
    }
}

@Composable
private fun LoginScreen(state: AppUiState, viewModel: MainViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AuthFrame(
        eyebrow = "Private audio workspace",
        title = "Transcription without the platform bloat.",
        subtitle = "Sign in to send audio through your own AWS-backed transcription pipeline.",
    ) {
        LabeledInput(
            label = "Email",
            value = email,
            onValueChange = { email = it },
            placeholder = "you@example.com",
        )
        LabeledInput(
            label = "Password",
            value = password,
            onValueChange = { password = it },
            placeholder = "Your password",
            isPassword = true,
        )
        MessageBanner(state.errorMessage, isError = true)
        MessageBanner(state.infoMessage, isError = false)
        GoldButton(
            label = if (state.isLoadingJobs) "Signing in…" else "Sign in",
            enabled = !state.isLoadingJobs,
            onClick = { viewModel.login(email, password) },
        )
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            BasicText("Need an account? ", style = AppTypography.small)
            LinkButton("Register") { viewModel.showRegister() }
        }
    }
}

@Composable
private fun RegisterScreen(state: AppUiState, viewModel: MainViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }

    AuthFrame(
        eyebrow = "Create a private workspace",
        title = "Your audio stays in your account.",
        subtitle = "Create an account to upload, track, and export speaker-labeled transcripts.",
    ) {
        LabeledInput(
            label = "Email",
            value = email,
            onValueChange = { email = it },
            placeholder = "you@example.com",
        )
        LabeledInput(
            label = "Password",
            value = password,
            onValueChange = { password = it },
            placeholder = "8+ characters, upper, number, symbol",
            isPassword = true,
        )
        LabeledInput(
            label = "Confirm password",
            value = confirmation,
            onValueChange = { confirmation = it },
            placeholder = "Repeat your password",
            isPassword = true,
        )
        MessageBanner(state.errorMessage, isError = true)
        GoldButton(
            label = if (state.isLoadingJobs) "Creating account…" else "Create account",
            enabled = !state.isLoadingJobs,
            onClick = { viewModel.register(email, password, confirmation) },
        )
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            BasicText("Already registered? ", style = AppTypography.small)
            LinkButton("Sign in") { viewModel.showLogin() }
        }
    }
}

@Composable
private fun VerifyScreen(state: AppUiState, viewModel: MainViewModel) {
    var code by remember { mutableStateOf("") }

    AuthFrame(
        eyebrow = "One last step",
        title = "Verify your email.",
        subtitle = "Enter the 6-digit code sent to ${state.pendingVerificationEmail}. The code submits automatically when complete.",
    ) {
        LabeledInput(
            label = "Verification code",
            value = code,
            onValueChange = { next ->
                code = next.filter(Char::isDigit).take(6)
                if (code.length == 6) viewModel.verify(code)
            },
            placeholder = "000000",
        )
        MessageBanner(state.errorMessage, isError = true)
        MessageBanner(state.infoMessage, isError = false)
        GoldButton(
            label = if (state.isLoadingJobs) "Verifying…" else "Verify email",
            enabled = !state.isLoadingJobs && code.length == 6,
            onClick = { viewModel.verify(code) },
        )
        LinkButton("Back to sign in") { viewModel.showLogin() }
    }
}

@Composable
private fun AuthFrame(
    eyebrow: String,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BrandHeader()
        Spacer(Modifier.height(34.dp))
        Eyebrow(eyebrow)
        Spacer(Modifier.height(10.dp))
        BasicText(title, style = AppTypography.display)
        Spacer(Modifier.height(10.dp))
        BasicText(subtitle, style = AppTypography.small.copy(fontSize = 14.sp, lineHeight = 21.sp))
        Spacer(Modifier.height(24.dp))
        AppPanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
        }
        Spacer(Modifier.height(24.dp))
        BasicText("©2026 SUPREME AI VENTURES LLC", style = AppTypography.small.copy(fontSize = 10.sp))
    }
}

@Composable
private fun DashboardScreen(
    state: AppUiState,
    viewModel: MainViewModel,
    onPickAudio: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        BrandHeader(
            email = state.session?.email,
            onSignOut = viewModel::logout,
        )

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Eyebrow("Dashboard")
            BasicText("Low-cost audio ", style = AppTypography.display)
            BasicText("transcription", style = AppTypography.display.copy(color = AppColors.gold))
            BasicText(
                "Upload MP3 or M4A, see duration before you spend Transcribe minutes, then follow the job through a diarized transcript and export.",
                style = AppTypography.small.copy(fontSize = 14.sp),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Jobs", state.jobs.size.toString(), Modifier.weight(1f))
            MetricCard("Done", state.jobs.count { it.status == JobStatus.COMPLETED }.toString(), Modifier.weight(1f))
            MetricCard(
                "Active",
                state.jobs.count { it.status == JobStatus.PENDING || it.status == JobStatus.IN_PROGRESS }.toString(),
                Modifier.weight(1f),
            )
        }

        AppPanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                BasicText("New transcription", style = AppTypography.heading)
                BasicText(
                    "Direct-to-S3 upload. The app validates the file header, size, and duration before making a network request.",
                    style = AppTypography.small,
                )
                OutlineButton("Choose MP3 or M4A", modifier = Modifier.fillMaxWidth(), onClick = onPickAudio)

                if (state.isInspectingAudio) {
                    BasicText("Reading audio metadata…", style = AppTypography.small.copy(color = AppColors.gold))
                }

                val audio = state.selectedAudio
                if (audio != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(AppColors.panelSoft)
                            .border(1.dp, AppColors.line, RoundedCornerShape(16.dp))
                            .padding(15.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BasicText(audio.name, style = AppTypography.title)
                            BasicText(
                                "${formatFileSize(audio.sizeBytes)}  ·  ${formatDuration(audio.durationSeconds)}  ·  estimated cost ${estimatedCost(audio.durationSeconds)}",
                                style = AppTypography.small,
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlineButton("Remove", modifier = Modifier.fillMaxWidth(), onClick = viewModel::clearSelectedAudio)
                        GoldButton(
                            label = if (state.isUploading) "Uploading ${state.uploadProgress}%" else "Upload and transcribe",
                            enabled = !state.isUploading,
                            onClick = viewModel::submitUpload,
                        )
                    }
                    if (state.isUploading) UploadProgressBar(state.uploadProgress)
                }

                MessageBanner(state.errorMessage, isError = true)
            }
        }

        AppPanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BasicText("Job history", style = AppTypography.heading)
                        BasicText("Your latest 20 jobs, with cursor pagination from DynamoDB.", style = AppTypography.small)
                    }
                    LinkButton("Refresh") { viewModel.loadJobs() }
                }
                if (state.isLoadingJobs) {
                    BasicText("Loading…", style = AppTypography.small.copy(color = AppColors.gold))
                }
                if (state.jobs.isEmpty() && !state.isLoadingJobs) {
                    BasicText("No transcription jobs yet.", style = AppTypography.small)
                }
                state.jobs.forEach { job ->
                    JobRow(job, viewModel)
                }
                if (state.nextCursor != null) {
                    OutlineButton("Load more", modifier = Modifier.fillMaxWidth(), onClick = viewModel::loadMoreJobs)
                }
            }
        }

        AppPanel(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Eyebrow("Privacy by design")
                BasicText("Your files stay in your AWS account.", style = AppTypography.title)
                BasicText(
                    "The Android client talks to your Cognito user pool, uploads directly to a private S3 bucket with a short-lived URL, and never stores tokens on disk.",
                    style = AppTypography.small,
                )
            }
        }
        BasicText("©2026 SUPREME AI VENTURES LLC", style = AppTypography.small.copy(fontSize = 10.sp))
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.panelSoft)
            .border(1.dp, AppColors.line, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(label.uppercase(), style = AppTypography.eyebrow.copy(fontSize = 9.sp, letterSpacing = 1.sp))
            BasicText(value, style = AppTypography.display.copy(fontSize = 27.sp, lineHeight = 30.sp))
        }
    }
}

@Composable
private fun JobRow(job: JobSummary, viewModel: MainViewModel) {
    AppPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.openTranscript(job.jobId) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(job.fileName, style = AppTypography.title)
                    BasicText(
                        "${job.createdAt.take(10).ifBlank { "Unknown date" }}  ·  ${formatDuration(job.durationSeconds)}",
                        style = AppTypography.small,
                    )
                }
                StatusPill(job.status)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LinkButton("View") { viewModel.openTranscript(job.jobId) }
                LinkButton("Delete") { viewModel.deleteJob(job.jobId) }
            }
        }
    }
}

@Composable
private fun UploadProgressBar(progress: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText("Uploading to private S3 storage", style = AppTypography.small)
            BasicText("$progress%", style = AppTypography.small.copy(color = AppColors.gold))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(AppColors.panelRaised),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((progress / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(AppColors.gold),
            )
        }
    }
}

@Composable
private fun TranscriptScreen(
    state: AppUiState,
    viewModel: MainViewModel,
    onSaveDocument: (fileName: String, mimeType: String, content: String) -> Unit,
) {
    val detail = state.transcriptJob
    val clipboard = LocalContext.current.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    var copied by remember(detail?.summary?.jobId) { mutableStateOf(false) }
    var pageIndex by remember(detail?.summary?.jobId) { mutableIntStateOf(0) }
    val transcriptText = detail?.transcriptText.orEmpty()
    val chunks = remember(transcriptText) { transcriptChunks(transcriptText) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BrandHeader(
            email = state.session?.email,
            onBack = { viewModel.handleBack() },
            onSignOut = viewModel::logout,
        )

        if (detail == null) {
            AppPanel(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LoadingMark()
                    BasicText("Loading transcription job…", style = AppTypography.body)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Eyebrow("Transcript job")
                    BasicText(detail.summary.fileName, style = AppTypography.display.copy(fontSize = 30.sp, lineHeight = 34.sp))
                    BasicText(detail.summary.jobId, style = AppTypography.small.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp))
                }
                StatusPill(detail.summary.status)
            }

            if (detail.summary.status != JobStatus.COMPLETED) {
                AppPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BasicText("Processing status", style = AppTypography.heading)
                        BasicText(
                            "Polling starts at 3 seconds, doubles between checks, and caps at a 30-second interval.",
                            style = AppTypography.small,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AppColors.panelSoft)
                                .padding(15.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (detail.summary.status == JobStatus.FAILED) {
                                BasicText("Failed", style = AppTypography.title.copy(color = AppColors.red))
                            } else {
                                LoadingMark()
                                BasicText(
                                    if (state.isPolling) "Waiting for Amazon Transcribe…" else "Processing paused.",
                                    style = AppTypography.body,
                                )
                            }
                        }
                        if (detail.summary.status == JobStatus.FAILED) {
                            BasicText(
                                detail.summary.failureReason.ifBlank { "Amazon Transcribe did not provide a failure reason." },
                                style = AppTypography.small.copy(color = AppColors.red),
                            )
                            GoldButton(
                                label = if (state.isRetrying) "Retrying…" else "Try again without re-uploading",
                                enabled = !state.isRetrying,
                                onClick = viewModel::retryTranscript,
                            )
                        }
                        if (state.pollingTimedOut) {
                            BasicText(
                                "This job has not reached a terminal status after 15 minutes. You can return to the dashboard and check it again later.",
                                style = AppTypography.small.copy(color = AppColors.gold),
                            )
                        }
                    }
                }
            }

            if (detail.summary.status == JobStatus.COMPLETED && transcriptText.isNotBlank()) {
                AppPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                BasicText("Transcript", style = AppTypography.heading)
                                BasicText("Speaker-labeled output with export controls.", style = AppTypography.small)
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlineButton(
                                label = if (copied) "Copied" else "Copy",
                                onClick = {
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Transcript", transcriptText))
                                    copied = true
                                },
                            )
                            OutlineButton(
                                label = "Save .txt",
                                onClick = {
                                    onSaveDocument(
                                        "transcript-${detail.summary.jobId}-${Instant.now().toString().take(10)}.txt",
                                        "text/plain",
                                        transcriptText,
                                    )
                                },
                            )
                            OutlineButton(
                                label = "Save .json",
                                onClick = {
                                    onSaveDocument(
                                        "transcript-${detail.summary.jobId}-raw.json",
                                        "application/json",
                                        detail.rawTranscript ?: "{}",
                                    )
                                },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF090A0F))
                                .border(1.dp, AppColors.line, RoundedCornerShape(16.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                        ) {
                            BasicText(
                                chunks.getOrElse(pageIndex) { transcriptText },
                                style = TextStyle(
                                    color = AppColors.text,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 22.sp,
                                ),
                            )
                        }
                        if (chunks.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText("Chunk ${pageIndex + 1} of ${chunks.size}", style = AppTypography.small)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlineButton("Previous", enabled = pageIndex > 0) { pageIndex -= 1 }
                                    OutlineButton("Next", enabled = pageIndex < chunks.lastIndex) { pageIndex += 1 }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TranscriptStat("Words", transcriptText.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toString(), Modifier.weight(1f))
                            TranscriptStat("Characters", transcriptText.length.toString(), Modifier.weight(1f))
                            TranscriptStat("Read time", "${readTimeMinutes(transcriptText)} min", Modifier.weight(1f))
                        }
                    }
                }
            }
            MessageBanner(state.errorMessage, isError = true)
        }
        BasicText("©2026 SUPREME AI VENTURES LLC", style = AppTypography.small.copy(fontSize = 10.sp))
    }
}

@Composable
private fun TranscriptStat(label: String, value: String, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.panelSoft)
            .padding(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(label, style = AppTypography.small.copy(fontSize = 11.sp))
            BasicText(value, style = AppTypography.title)
        }
    }
}

private fun transcriptChunks(text: String): List<String> {
    val totalWords = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    if (totalWords <= 10_000) return listOf(text)

    val chunks = mutableListOf<String>()
    val current = mutableListOf<String>()
    var currentWords = 0
    text.lines().forEach { line ->
        val lineWords = line.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        if (current.isNotEmpty() && currentWords + lineWords > 2_500) {
            chunks += current.joinToString("\n")
            current.clear()
            currentWords = 0
        }
        current += line
        currentWords += lineWords
    }
    if (current.isNotEmpty()) chunks += current.joinToString("\n")
    return chunks.ifEmpty { listOf(text) }
}

private fun readTimeMinutes(text: String): Int {
    val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    return ((words + 199) / 200).coerceAtLeast(1)
}
