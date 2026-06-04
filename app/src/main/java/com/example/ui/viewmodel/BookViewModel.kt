package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.util.DocumentImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BookViewModel(application: Application) : AndroidViewModel(application) {

    private val bookDao = BookDatabase.getDatabase(application).bookDao()
    private val repository = BookRepository(bookDao)

    // UI States
    val books: StateFlow<List<Book>> = repository.allBooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentBookId = MutableStateFlow<Long?>(null)
    val currentBook: StateFlow<Book?> = _currentBookId
        .flatMapLatest { id ->
            if (id != null) repository.getBookByIdFlow(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentChapters: StateFlow<List<Chapter>> = _currentBookId
        .flatMapLatest { id ->
            if (id != null) repository.getChaptersFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentHighlights: StateFlow<List<Highlight>> = _currentBookId
        .flatMapLatest { id ->
            if (id != null) repository.getHighlightsFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Settings States
    private val _fontSize = MutableStateFlow(18f)
    val fontSize: StateFlow<Float> = _fontSize.asStateFlow()

    private val _fontFamily = MutableStateFlow("Serif") // "Serif", "Sans-Serif", "Monospace"
    val fontFamily: StateFlow<String> = _fontFamily.asStateFlow()

    private val _readingTheme = MutableStateFlow("warm") // "warm" (Saman), "dark", "light"
    val readingTheme: StateFlow<String> = _readingTheme.asStateFlow()

    // Import Flow states
    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importStatus = MutableStateFlow("")
    val importStatus: StateFlow<String> = _importStatus.asStateFlow()

    init {
        // Initialize database with premium preloaded classical Turkish and World books so the app shines out-of-the-box
        viewModelScope.launch {
            try {
                repository.seedDemoBooksIfEmpty()
            } catch (e: Exception) {
                Log.e("BookViewModel", "Database seeding failed", e)
            }
        }
    }

    fun selectBook(bookId: Long) {
        _currentBookId.value = bookId
    }

    fun deselectBook() {
        _currentBookId.value = null
    }

    // Save reading coordinates automatically
    fun updateProgress(chapterIndex: Int, pageIndex: Int) {
        val bookId = _currentBookId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBookProgress(bookId, chapterIndex, pageIndex)
        }
    }

    // Reader personalization triggers
    fun changeFontSize(size: Float) {
        _fontSize.value = size.coerceIn(12f, 36f)
    }

    fun changeFontFamily(family: String) {
        _fontFamily.value = family
    }

    fun changeReadingTheme(theme: String) {
        _readingTheme.value = theme
    }

    // Highlighting / Notes interactions
    fun toggleHighlight(chapterId: Long, paragraphIndex: Int, paragraphText: String, colorHex: String, note: String = "") {
        val bookId = _currentBookId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val exists = currentHighlights.value.any { 
                it.chapterId == chapterId && it.paragraphIndex == paragraphIndex 
            }
            if (exists) {
                repository.removeHighlight(bookId, chapterId, paragraphIndex)
            } else {
                repository.addHighlight(bookId, chapterId, paragraphIndex, paragraphText, note, colorHex)
            }
        }
    }

    fun saveNoteForHighlight(highlightId: Long, noteText: String) {
        val bookId = _currentBookId.value ?: return
        val current = currentHighlights.value.find { it.id == highlightId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = current.copy(note = noteText)
            bookDao.insertHighlight(updated)
        }
    }

    fun removeHighlightById(highlightId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteHighlightById(highlightId)
        }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBook(bookId)
        }
    }

    // Heavy document parser with beautiful animation frames
    fun importUserDocument(uri: Uri, originalName: String) {
        viewModelScope.launch(Dispatchers.Main) {
            _isImporting.value = true
            _importStatus.value = "Belge açılıyor..."
            delay(800)
            
            _importStatus.value = "Format çözümleniyor (PDF/Word/Text)..."
            delay(1000)
            
            _importStatus.value = "İçindekiler tablosu otomatik yapılandırılıyor..."
            delay(1200)

            try {
                val context = getApplication<Application>()
                val result = DocumentImporter.importDocument(context, uri, originalName)
                
                _importStatus.value = "Kütüphaneye entegre ediliyor..."
                delay(800)

                // Save Book and Chapters to Room
                val assignedId = repository.insertBook(result.book)
                val bookChapters = result.chapters.map { it.copy(bookId = assignedId) }
                repository.insertChapters(bookChapters)

                _importStatus.value = "Dönüştürme tamamlandı! Keyifli okumalar dileriz."
                delay(1000)
                
                // Select imported book and enjoy reading immediately
                selectBook(assignedId)
            } catch (e: Exception) {
                _importStatus.value = "Hata oluştu: ${e.localizedMessage}"
                delay(2000)
            } finally {
                _isImporting.value = false
            }
        }
    }
}
