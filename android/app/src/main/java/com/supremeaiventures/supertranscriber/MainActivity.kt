package com.supremeaiventures.supertranscriber

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: MainViewModel
    private var pendingExport: PendingExport? = null

    private val audioPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::selectAudio)
    }

    private val documentCreator = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val export = pendingExport ?: return@registerForActivityResult
        val destination = result.data?.data
        if (result.resultCode != RESULT_OK || destination == null) {
            pendingExport = null
            return@registerForActivityResult
        }

        try {
            contentResolver.openOutputStream(destination)?.bufferedWriter(Charsets.UTF_8).use { writer ->
                if (writer == null) throw IllegalStateException("Unable to open the destination file.")
                writer.write(export.content)
            }
            Toast.makeText(this, "Saved ${export.fileName}", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Unable to save the transcript.", Toast.LENGTH_LONG).show()
        } finally {
            pendingExport = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!viewModel.handleBack()) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })

        setContent {
            SuperTranscriberApp(
                viewModel = viewModel,
                onPickAudio = ::openAudioPicker,
                onSaveDocument = ::createDocument,
            )
        }
    }

    private fun openAudioPicker() {
        audioPicker.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a"))
    }

    private fun createDocument(fileName: String, mimeType: String, content: String) {
        pendingExport = PendingExport(fileName, content)
        documentCreator.launch(
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mimeType
                putExtra(Intent.EXTRA_TITLE, fileName)
            },
        )
    }

    private data class PendingExport(
        val fileName: String,
        val content: String,
    )

}
