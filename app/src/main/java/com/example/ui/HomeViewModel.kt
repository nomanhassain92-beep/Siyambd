package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WorkspaceRepository
import com.example.model.PdfDocumentRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
  val documents: List<PdfDocumentRecord> = emptyList(),
  val searchQuery: String = "",
  val isImporting: Boolean = false,
  val darkTheme: Boolean = false,
  val errorMessage: String? = null,
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = WorkspaceRepository(application.applicationContext)

  private val searchQuery = MutableStateFlow("")
  private val isImporting = MutableStateFlow(false)
  private val errorMessage = MutableStateFlow<String?>(null)

  val uiState: StateFlow<HomeUiState> =
    combine(
        repository.recentDocumentsFlow,
        searchQuery,
        isImporting,
        repository.darkThemeFlow,
        errorMessage,
      ) { docs, query, importing, dark, error ->
        val filtered =
          if (query.isBlank()) docs
          else docs.filter { it.displayName.contains(query.trim(), ignoreCase = true) }
        HomeUiState(
          documents = filtered,
          searchQuery = query,
          isImporting = importing,
          darkTheme = dark,
          errorMessage = error,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

  init {
    viewModelScope.launch { repository.ensureSampleDocumentSeeded() }
  }

  fun onSearchQueryChanged(query: String) {
    searchQuery.value = query
  }

  fun toggleDarkTheme(enabled: Boolean) {
    viewModelScope.launch { repository.setDarkTheme(enabled) }
  }

  fun clearError() {
    errorMessage.value = null
  }

  fun importPdf(uri: Uri, onOpened: (String) -> Unit) {
    viewModelScope.launch {
      isImporting.value = true
      val record = repository.importPdf(uri)
      isImporting.value = false
      if (record != null) {
        onOpened(record.id)
      } else {
        errorMessage.value = "Unable to import that PDF file. Please try another document."
      }
    }
  }

  fun createBlankPdf(onOpened: (String) -> Unit) {
    viewModelScope.launch {
      isImporting.value = true
      val timestamp = android.text.format.DateFormat.format("MMMdd_HHmm", System.currentTimeMillis())
      val record = repository.createBlankDocument("Folio_Note_$timestamp.pdf")
      isImporting.value = false
      if (record != null) {
        onOpened(record.id)
      } else {
        errorMessage.value = "Could not create a blank PDF."
      }
    }
  }

  fun openOrCreateSample(onOpened: (String) -> Unit) {
    viewModelScope.launch {
      val existing = uiState.value.documents.firstOrNull { it.isSample }
      if (existing != null) {
        onOpened(existing.id)
        return@launch
      }
      isImporting.value = true
      val sample = repository.createSampleDocument()
      isImporting.value = false
      if (sample != null) {
        onOpened(sample.id)
      } else {
        errorMessage.value = "Could not generate the sample PDF."
      }
    }
  }

  fun deleteDocument(record: PdfDocumentRecord) {
    viewModelScope.launch { repository.deleteDocument(record) }
  }
}
