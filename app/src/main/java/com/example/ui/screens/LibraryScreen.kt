package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Book
import com.example.ui.viewmodel.BookViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    viewModel: BookViewModel,
    onNavigateToReader: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val books by viewModel.books.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedBookForAction by remember { mutableStateOf<Book?>(null) }
    var showPasteImportDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // File Picker for PDF/Word/TXT
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Find file original name
            var fileName = "Yüklenen_Kitap.txt"
            context.contentResolver.query(it, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex)
                }
            }
            viewModel.importUserDocument(it, fileName)
        }
    }

    val filteredBooks = books.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
                it.author.contains(searchQuery, ignoreCase = true)
    }

    // High level stats
    val totalBooks = books.size
    val totalHighlights = books.sumOf { 0 } // Computed dynamically in visual UI later
    val activeStreak = 4 // Styled as a fun daily continuous stat

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            LargeTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            "buugday kitaplık",
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Button 1: Quick Paste Content (For emulators or offline copy paste!)
                SmallFloatingActionButton(
                    onClick = { showPasteImportDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("paste_content_fab")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Metin Yapıştır")
                }

                // Button 2: Import PDF/Word/TXT
                ExtendedFloatingActionButton(
                    onClick = {
                        // Accept standard document MIME types, or generic stream/any file to be permissive
                        documentPickerLauncher.launch("*/*")
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                    text = { Text("E-Kitap Yükle") },
                    modifier = Modifier.testTag("upload_book_fab")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Kindle Mini Dashboard Stats Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(1.dp, RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatMetric(label = "Kitaplar", value = "$totalBooks", icon = Icons.Default.Book)
                    Divider(modifier = Modifier.height(36.dp).width(1.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    StatMetric(label = "Seri", value = "$activeStreak gün", icon = Icons.Default.LocalFireDepartment)
                    Divider(modifier = Modifier.height(36.dp).width(1.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    StatMetric(label = "Çevrimdışı", value = "Aktif", icon = Icons.Default.OfflinePin)
                }

                // Modern Search Bar
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Kitap veya yazar ara...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("search_books_input"),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )

                if (filteredBooks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.LibraryBooks,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            Text(
                                if (searchQuery.isEmpty()) "Kitaplığınız Boş" else "Sonuç Bulunamadı",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (searchQuery.isEmpty()) "Lütfen sağ alttaki butonu kullanarak PDF, Word veya TXT belgesi yükleyin ya da örnek metin yapıştırın."
                                else "Farklı bir arama terimi deneyin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 24.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Kindle Library Grid
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("books_grid"),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredBooks, key = { it.id }) { book ->
                            BookCoverItem(
                                book = book,
                                onClick = {
                                    viewModel.selectBook(book.id)
                                    onNavigateToReader(book.id)
                                },
                                onLongClick = {
                                    selectedBookForAction = book
                                }
                            )
                        }
                    }
                }
            }

            // Converter Progress Overlay
            val converting by viewModel.isImporting.collectAsState()
            val importStatusText by viewModel.importStatus.collectAsState()
            
            AnimatedVisibility(
                visible = converting,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(0.85f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Text(
                                "Kindle Dönüştürücü",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif
                            )
                            
                            // A gorgeous modern linear loader with state
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            
                            Text(
                                text = importStatusText,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Quick Book Actions BottomSheet / Dialog
            selectedBookForAction?.let { book ->
                AlertDialog(
                    onDismissRequest = { selectedBookForAction = null },
                    title = { Text(book.title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
                    text = { Text("'${book.title}' kitabını kütüphanenizden tamamen silmek istiyor musunuz? Bu işlem geri alınamaz.") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteBook(book.id)
                                selectedBookForAction = null
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Kitabı Sil")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { selectedBookForAction = null }) {
                            Text("Vazgeç")
                        }
                    },
                    modifier = Modifier.testTag("book_action_dialog")
                )
            }

            // Quick Paste Content Import Dialog
            if (showPasteImportDialog) {
                PasteImportDialog(
                    onDismiss = { showPasteImportDialog = false },
                    onImport = { title, content ->
                        // Convert pasted string into a text URI and import
                        scope.launch {
                            try {
                                val tempFile = java.io.File(context.cacheDir, "$title.txt")
                                tempFile.writeText(content)
                                val fileUri = Uri.fromFile(tempFile)
                                viewModel.importUserDocument(fileUri, "$title.txt")
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        showPasteImportDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun StatMetric(label: String, value: String, icon: ImageVector) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun size(dp: androidx.compose.ui.unit.Dp) = Modifier.size(dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookCoverItem(
    book: Book,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val coverBrush = try {
        val baseColor = Color(android.graphics.Color.parseColor(book.coverColor))
        Brush.verticalGradient(
            colors = listOf(
                baseColor,
                baseColor.copy(alpha = 0.85f),
                baseColor.copy(alpha = 0.7f)
            )
        )
    } catch (e: Exception) {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.secondary
            )
        )
    }

    Column(
        modifier = Modifier
            .width(150.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("book_item_${book.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Book Spine Cover Visual
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .shadow(6.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(coverBrush)
                .padding(12.dp)
        ) {
            // Textured Kindle book spine paper bar (adds physical feel)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(6.dp)
                    .align(Alignment.CenterStart)
                    .background(Color.Black.copy(alpha = 0.15f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Book Format Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.25f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = book.fileType,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Book Title Heading
                Text(
                    text = book.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                // Author name
                Text(
                    text = book.author,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Title underneath (for better recognition)
        Text(
            text = book.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

// Dialog for fast copy pasting book text (essential fallback UX)
@Composable
fun PasteImportDialog(
    onDismiss: () -> Unit,
    onImport: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Metin Yapıştırarak Kitap Yap",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("E-Kitap Başlığı") },
                    modifier = Modifier.fillMaxWidth().testTag("paste_title_input"),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("İçerik Metni (Paragrafları boş satır ile ayırın)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("paste_content_input"),
                    placeholder = { Text("Bölüm başlıkları için satır başlarında 'Bölüm 1: ...' yazabilirsiniz. Sistem otomatik algılayıp içindekiler tablosunu kuracaktır.") }
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Vazgeç")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank() && content.isNotBlank()) {
                                onImport(title, content)
                            }
                        },
                        enabled = title.isNotBlank() && content.isNotBlank(),
                        modifier = Modifier.testTag("paste_submit_button")
                    ) {
                        Text("Dönüştür")
                    }
                }
            }
        }
    }
}
