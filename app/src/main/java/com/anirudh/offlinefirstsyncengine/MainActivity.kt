// In app/src/main/java/com/anirudh/offlinefirstsyncengine/MainActivity.kt
package com.anirudh.offlinefirstsyncengine

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anirudh.offlinefirstsyncengine.ui.DocumentViewModel
import com.anirudh.offlinefirstsyncengine.ui.ViewModelFactory
import com.anirudh.offlinefirstsyncengine.ui.theme.OfflineFirstSyncEngineTheme

class MainActivity : ComponentActivity() {

    // Use the factory to create the ViewModel instance
    private val documentViewModel: DocumentViewModel by viewModels {
        ViewModelFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OfflineFirstSyncEngineTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DocumentScreen(viewModel = documentViewModel)
                }
            }
        }
    }
}

@Composable
fun DocumentScreen(viewModel: DocumentViewModel) {
    // Collect the document text from the ViewModel's StateFlow
    val documentText by viewModel.documentText.collectAsState()

    // Internal UI state for the TextFieldValue to manage cursor position
    var textFieldValue by remember { mutableStateOf(TextFieldValue(documentText)) }

    // This LaunchedEffect is crucial to sync state from the ViewModel to the UI
    // without causing an infinite recomposition loop.
    LaunchedEffect(documentText) {
        if (textFieldValue.text != documentText) {
            textFieldValue = textFieldValue.copy(text = documentText)
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text("Collaborative Document", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = textFieldValue,
            onValueChange = { newValue ->
                val oldText = textFieldValue.text
                val newText = newValue.text
                val cursorPosition = newValue.selection.start

                // Basic diffing logic
                if (newText.length > oldText.length) {
                    // Insertion
                    val insertedChar = newText.getOrNull(cursorPosition - 1)
                    if (insertedChar != null) {
                        viewModel.onInsert(cursorPosition - 1, insertedChar)
                    }
                } else if (newText.length < oldText.length) {
                    // Deletion
                    viewModel.onDelete(cursorPosition)
                }

                // Update the local UI state immediately for responsiveness
                textFieldValue = newValue
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f) // Take up all available space
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    OfflineFirstSyncEngineTheme {
        // We can't preview the real screen as it needs a ViewModel.
        // This is a common scenario.
        Text("Preview of Document Screen")
    }
}
