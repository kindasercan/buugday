package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Book
import com.example.data.Chapter
import com.example.data.Highlight
import com.example.ui.theme.*
import com.example.ui.viewmodel.BookViewModel
import kotlinx.coroutines.launch

// Structures to handle local paginated chapters
data class ParagraphItem(val index: Int, val text: String)
typealias Page = List<ParagraphItem>

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: BookViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentBook by viewModel.currentBook.collectAsState()
    val chapters by viewModel.currentChapters.collectAsState()
    val highlights by viewModel.currentHighlights.collectAsState()

    val fontSize by viewModel.fontSize.collectAsState()
    val fontFamilyName by viewModel.fontFamily.collectAsState()
    val readingThemeName by viewModel.readingTheme.collectAsState()

    // UI overlays
    var isMenuVisible by remember { mutableStateOf(true) }
    var showFormattingSheet by remember { mutableStateOf(false) }
    var showTocDrawer by remember { mutableStateOf(false) }
    var showHighlightsDialog by remember { mutableStateOf(false) }
    
    // Highlight creator overlay
    var selectedParagraphForHighlight by remember { mutableStateOf<ParagraphItem?>(null) }
    var textForNewNote by remember { mutableStateOf("") }
    var isAddingNoteState by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    if (currentBook == null || chapters.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val book = currentBook!!
    val activeChapterIndex = book.lastReadChapterIndex.coerceIn(0, chapters.size - 1)
    val activeChapter = chapters[activeChapterIndex]

    // Paginate current chapter
    val paginatedPages = remember(activeChapter.content, fontSize) {
        paginateChapter(activeChapter.content, fontSize)
    }

    val initialPage = book.lastReadPageIndex.coerceIn(0, paginatedPages.size - 1)
    
    // Horizontal pager state representing soft transition page swipes
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { paginatedPages.size }
    )

    // Sync state to db when swipes happen
    LaunchedEffect(pagerState.currentPage, activeChapterIndex) {
        viewModel.updateProgress(activeChapterIndex, pagerState.currentPage)
    }

    // Force pager to update state if chapter is loaded/switched by TOC drawer
    LaunchedEffect(activeChapterIndex) {
        val targetPage = if (activeChapterIndex == book.lastReadChapterIndex) {
            book.lastReadPageIndex.coerceIn(0, paginatedPages.size - 1)
        } else {
            0
        }
        pagerState.scrollToPage(targetPage)
    }

    // Map reading style strings to colors
    val (bgColor, textColor, secondaryTextColor, cardColor) = when (readingThemeName) {
        "warm" -> Quadruple(SamanKagidiBg, SamanKagidiText, SamanKagidiSecondary, SamanKagidiCard)
        "dark" -> Quadruple(KindleDarkBg, KindleDarkText, KindleDarkSecondary, KindleDarkCard)
        else -> Quadruple(PaperLightBg, PaperLightText, PaperLightSecondary, PaperLightCard)
    }

    val customFontFamily = when (fontFamilyName) {
        "Serif" -> FontFamily.Serif
        "Sans-Serif" -> FontFamily.SansSerif
        "Monospace" -> FontFamily.Monospace
        else -> FontFamily.Serif
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF1A1C1E)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF1A1C1E))
        ) {
            
            // Immersive Reading View Area
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Control Bar (Slides in/out) - beautifully stylized to match HTML header
                AnimatedVisibility(
                    visible = isMenuVisible,
                    enter = slideInVertically(initialOffsetY = { -it }),
                    exit = slideOutVertically(targetOffsetY = { -it })
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1A1C1E))
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .windowInsetsPadding(WindowInsets.statusBars),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Geri Dön",
                                tint = Color(0xFFE2E2E6)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                color = Color(0xFFE2E2E6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${book.author.uppercase()} • ${activeChapter.title.uppercase()}",
                                fontSize = 10.sp,
                                color = Color(0xFFC4C6D0),
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = { showHighlightsDialog = true }) {
                            Icon(Icons.Default.Bookmark, contentDescription = "Vurgular", tint = Color(0xFFE2E2E6))
                        }

                        IconButton(onClick = { showTocDrawer = true }) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "İçindekiler", tint = Color(0xFFE2E2E6))
                        }

                        IconButton(onClick = { showFormattingSheet = true }) {
                            Icon(Icons.Default.TextFormat, contentDescription = "Metin Ayarları", tint = Color(0xFFE2E2E6))
                        }
                    }
                }

                if (!isMenuVisible) {
                    Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Elegant nested curved paper sheet
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .shadow(20.dp, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                        .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                        .background(bgColor)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reader_pager")
                    ) { pageIndex ->
                        val pageParagraphs = paginatedPages.getOrElse(pageIndex) { emptyList() }
                        
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) {
                                    // Tap center of screen to toggle menus
                                    isMenuVisible = !isMenuVisible
                                }
                                .padding(horizontal = 24.dp, vertical = 20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // First-page visual design italicized title matching HTML
                            if (pageIndex == 0) {
                                Text(
                                    text = activeChapter.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    fontFamily = FontFamily.Serif,
                                    color = textColor,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }

                            pageParagraphs.forEach { para ->
                                val isHighlighted = highlights.any { 
                                    it.chapterId == activeChapter.id && it.paragraphIndex == para.index 
                                }
                                val highlightItem = highlights.find { 
                                    it.chapterId == activeChapter.id && it.paragraphIndex == para.index 
                                }

                                val hlBg = if (isHighlighted && highlightItem != null) {
                                    mapHexToColor(highlightItem.highlightColor)
                                } else {
                                    Color.Transparent
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(hlBg)
                                        .combinedClickable(
                                            onClick = {
                                                selectedParagraphForHighlight = para
                                                isMenuVisible = true
                                            }
                                        )
                                        .padding(vertical = 4.dp, horizontal = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = para.text,
                                            fontSize = fontSize.sp,
                                            color = textColor,
                                            lineHeight = (fontSize * 1.55).sp,
                                            fontFamily = customFontFamily,
                                            modifier = Modifier.weight(1f)
                                        )
                                        
                                        if (highlightItem != null && highlightItem.note.isNotBlank()) {
                                            Icon(
                                                imageVector = Icons.Default.StickyNote2,
                                                contentDescription = "Not",
                                                tint = secondaryTextColor,
                                                modifier = Modifier
                                                    .padding(start = 6.dp)
                                                    .size((fontSize * 0.95).dp)
                                                    .clickable {
                                                        selectedParagraphForHighlight = para
                                                        textForNewNote = highlightItem.note
                                                        isAddingNoteState = true
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // A subtle visual dots container inspired by the bottom of HTML mockup
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val activeDotIndex = if (paginatedPages.isNotEmpty()) {
                            (pagerState.currentPage * 3 / paginatedPages.size).coerceIn(0, 2)
                        } else 1

                        (0..2).forEach { dotIdx ->
                            val isActive = dotIdx == activeDotIndex
                            Box(
                                modifier = Modifier
                                    .size(width = if (isActive) 16.dp else 4.dp, height = 4.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) secondaryTextColor else secondaryTextColor.copy(alpha = 0.4f))
                            )
                        }
                    }

                    // Absolute top right page indicator exactly like "Sayfa 142 / 840" mono text in HTML
                    Text(
                        text = "Sayfa ${pagerState.currentPage + 1} / ${paginatedPages.size}",
                        fontSize = 10.sp,
                        color = secondaryTextColor.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 16.dp, end = 24.dp)
                    )
                }

                // If isMenuVisible is false, we can still have a tiny ambient padding or spacer on bottom so it looks cozy
                if (!isMenuVisible) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Bottom Configuration Panel representing "Sophisticated Dark" UI Dock
            AnimatedVisibility(
                visible = isMenuVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(Color(0xFF2D2F33))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Actions buttons row mirroring the Sophisticated Dark look
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Appearance Button
                        BottomDockButton(
                            label = "Görünüm",
                            icon = Icons.Default.TextFormat,
                            active = showFormattingSheet
                        ) {
                            showFormattingSheet = true
                        }

                        // TOC Button
                        BottomDockButton(
                            label = "İçindekiler",
                            icon = Icons.AutoMirrored.Filled.List,
                            active = showTocDrawer
                        ) {
                            showTocDrawer = true
                        }

                        // Highlights Dialog Button
                        BottomDockButton(
                            label = "Alıntılar",
                            icon = Icons.Default.BookmarkBorder,
                            active = showHighlightsDialog
                        ) {
                            showHighlightsDialog = true
                        }

                        // Gece Toggle Button
                        val isGeceActive = readingThemeName == "dark"
                        BottomDockButton(
                            label = if (isGeceActive) "Gündüz" else "Gece",
                            icon = if (isGeceActive) Icons.Default.LightMode else Icons.Default.DarkMode,
                            active = isGeceActive
                        ) {
                            viewModel.changeReadingTheme(if (isGeceActive) "warm" else "dark")
                        }
                    }

                    // 2. Custom Progress Slider Row with Glowing Lavender Accents
                    val progressPercent = if (chapters.size > 1) {
                        ((activeChapterIndex.toFloat() / (chapters.size - 1)) * 100).toInt()
                    } else {
                        100
                    }
                    val currentPageNum = pagerState.currentPage + 1
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "$progressPercent%",
                            fontSize = 11.sp,
                            color = Color(0xFFC4C6D0),
                            fontFamily = FontFamily.Monospace
                        )
                        
                        // Clean Progress slider / glowing bar
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF44474E))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressPercent.toFloat() / 100f)
                                    .background(Color(0xFFD0BCFF))
                            )
                        }

                        Text(
                            text = "S: $currentPageNum",
                            fontSize = 11.sp,
                            color = Color(0xFFC4C6D0),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    
                    // Chapter navigator controls (Previous & Next Chapters)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (activeChapterIndex > 0) {
                                    viewModel.updateProgress(activeChapterIndex - 1, 0)
                                }
                            },
                            enabled = activeChapterIndex > 0,
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE2E2E6))
                        ) {
                            Icon(Icons.Default.NavigateBefore, contentDescription = null, tint = if (activeChapterIndex > 0) Color(0xFFE2E2E6) else Color(0xFFC4C6D0).copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Önceki Bölüm", color = if (activeChapterIndex > 0) Color(0xFFE2E2E6) else Color(0xFFC4C6D0).copy(alpha = 0.3f), fontSize = 11.sp)
                        }

                        TextButton(
                            onClick = {
                                if (activeChapterIndex < chapters.size - 1) {
                                    viewModel.updateProgress(activeChapterIndex + 1, 0)
                                }
                            },
                            enabled = activeChapterIndex < chapters.size - 1,
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE2E2E6))
                        ) {
                            Text("Sonraki Bölüm", color = if (activeChapterIndex < chapters.size - 1) Color(0xFFE2E2E6) else Color(0xFFC4C6D0).copy(alpha = 0.3f), fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.NavigateNext, contentDescription = null, tint = if (activeChapterIndex < chapters.size - 1) Color(0xFFE2E2E6) else Color(0xFFC4C6D0).copy(alpha = 0.3f))
                        }
                    }
                }
            }

            // Float Popover for Paragraph Actions (Highlight / Note)
            selectedParagraphForHighlight?.let { para ->
                val currentHighlightOfPara = highlights.find { 
                    it.chapterId == activeChapter.id && it.paragraphIndex == para.index 
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable { selectedParagraphForHighlight = null },
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .shadow(12.dp, RoundedCornerShape(16.dp))
                            .clickable(enabled = false) {},
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                if (isAddingNoteState) "Not Ekle" else "Seçilen Paragraf",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                fontFamily = FontFamily.Serif
                            )

                            if (isAddingNoteState) {
                                OutlinedTextField(
                                    value = textForNewNote,
                                    onValueChange = { textForNewNote = it },
                                    label = { Text("Notunuz") },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textColor,
                                        unfocusedTextColor = textColor,
                                        focusedLabelColor = secondaryTextColor,
                                        unfocusedLabelColor = secondaryTextColor
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("paragraph_note_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = {
                                        isAddingNoteState = false
                                        textForNewNote = ""
                                    }) {
                                        Text("Vazgeç", color = textColor)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            viewModel.toggleHighlight(
                                                activeChapter.id,
                                                para.index,
                                                para.text,
                                                "#7FFFFD54", // yellow
                                                textForNewNote
                                            )
                                            isAddingNoteState = false
                                            textForNewNote = ""
                                            selectedParagraphForHighlight = null
                                        },
                                        modifier = Modifier.testTag("save_note_button")
                                    ) {
                                        Text("Hafızaya Al")
                                    }
                                }
                            } else {
                                Text(
                                    text = "\"${para.text}\"",
                                    fontSize = 14.sp,
                                    color = textColor.copy(alpha = 0.85f),
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Divider(color = textColor.copy(alpha = 0.12f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Fosforlu Vurgu:", fontSize = 12.sp, color = textColor, fontWeight = FontWeight.Medium)
                                    
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HighlightMarkerCircle(color = SoftYellowHighlight) {
                                            viewModel.toggleHighlight(activeChapter.id, para.index, para.text, "#7FFFFD54")
                                            selectedParagraphForHighlight = null
                                        }
                                        HighlightMarkerCircle(color = SoftGreenHighlight) {
                                            viewModel.toggleHighlight(activeChapter.id, para.index, para.text, "#7F99FF99")
                                            selectedParagraphForHighlight = null
                                        }
                                        HighlightMarkerCircle(color = SoftCoralHighlight) {
                                            viewModel.toggleHighlight(activeChapter.id, para.index, para.text, "#7FFF9999")
                                            selectedParagraphForHighlight = null
                                        }
                                        HighlightMarkerCircle(color = SoftBlueHighlight) {
                                            viewModel.toggleHighlight(activeChapter.id, para.index, para.text, "#7F99E5FF")
                                            selectedParagraphForHighlight = null
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = {
                                        textForNewNote = currentHighlightOfPara?.note ?: ""
                                        isAddingNoteState = true
                                    }) {
                                        Icon(Icons.Default.Notes, contentDescription = null, tint = textColor)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Düşünce / Not Yaz", color = textColor)
                                    }

                                    if (currentHighlightOfPara != null) {
                                        TextButton(onClick = {
                                            viewModel.toggleHighlight(activeChapter.id, para.index, para.text, "")
                                            selectedParagraphForHighlight = null
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Vurguyu Sil", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Typography Config Drawer Panel (Sheet-like dialog overlay)
            if (showFormattingSheet) {
                Dialog(onDismissRequest = { showFormattingSheet = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(4.dp, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Kitap Görünümü",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                fontFamily = FontFamily.Serif
                            )

                            // FontSize Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Yazı Boyutu", fontSize = 12.sp, color = textColor)
                                    Text("${fontSize.toInt()} sp", fontSize = 12.sp, color = textColor, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = fontSize,
                                    onValueChange = { viewModel.changeFontSize(it) },
                                    valueRange = 12f..36f,
                                    steps = 11,
                                    modifier = Modifier.testTag("font_size_slider")
                                )
                            }

                            // Font Family selector
                            Text("Yazı Tipi Karakteri", fontSize = 12.sp, color = textColor)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Serif", "Sans-Serif", "Monospace").forEach { fam ->
                                    val isSelected = fontFamilyName == fam
                                    Button(
                                        onClick = { viewModel.changeFontFamily(fam) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelected) textColor else textColor.copy(alpha = 0.12f),
                                            contentColor = if (isSelected) bgColor else textColor
                                        ),
                                        modifier = Modifier.weight(1f).testTag("font_btn_$fam"),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(fam, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            // Reading Theme selector (with user-requested Saman kâğıdı background!)
                            Text("Okuma Teması", fontSize = 12.sp, color = textColor)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeCardButton(
                                    label = "Saman Kağıdı",
                                    selected = readingThemeName == "warm",
                                    previewBg = SamanKagidiBg,
                                    previewText = SamanKagidiText,
                                    modifier = Modifier.weight(1f).testTag("theme_btn_saman")
                                ) {
                                    viewModel.changeReadingTheme("warm")
                                }
                                ThemeCardButton(
                                    label = "Gece Modu",
                                    selected = readingThemeName == "dark",
                                    previewBg = KindleDarkBg,
                                    previewText = KindleDarkText,
                                    modifier = Modifier.weight(1f).testTag("theme_btn_gece")
                                ) {
                                    viewModel.changeReadingTheme("dark")
                                }
                                ThemeCardButton(
                                    label = "Sade Gün",
                                    selected = readingThemeName == "light",
                                    previewBg = PaperLightBg,
                                    previewText = PaperLightText,
                                    modifier = Modifier.weight(1f).testTag("theme_btn_gun")
                                ) {
                                    viewModel.changeReadingTheme("light")
                                }
                            }

                            Button(
                                onClick = { showFormattingSheet = false },
                                modifier = Modifier.fillMaxWidth().testTag("close_format_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = textColor,
                                    contentColor = bgColor
                                )
                            ) {
                                Text("Uygula")
                            }
                        }
                    }
                }
            }

            // Drawer for automatic Table of Contents
            if (showTocDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { showTocDrawer = false }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .fillMaxHeight()
                            .background(cardColor)
                            .shadow(8.dp)
                            .clickable(enabled = false) {}
                            .padding(24.dp)
                            .align(Alignment.CenterStart)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        Text(
                            "İçindekiler Tablosu",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        Text(
                            "Sistem tarafından dökümandan otomatik çıkartılmıştır.",
                            fontSize = 11.sp,
                            color = secondaryTextColor,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        Divider(color = textColor.copy(alpha = 0.12f))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            chapters.forEachIndexed { idx, chapter ->
                                val isSelected = idx == activeChapterIndex
                                
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) textColor.copy(alpha = 0.1f) else Color.Transparent)
                                        .clickable {
                                            viewModel.updateProgress(idx, 0)
                                            showTocDrawer = false
                                        }
                                        .padding(vertical = 12.dp, horizontal = 8.dp)
                                        .testTag("toc_item_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = chapter.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) textColor else textColor.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = "Okunuyor",
                                            tint = textColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dialog listing all highlights and corresponding personal notes (Vurgular ve Notlar)
            if (showHighlightsDialog) {
                Dialog(onDismissRequest = { showHighlightsDialog = false }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.8f)
                            .shadow(12.dp, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Kitaptaki Alıntılarım",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    fontFamily = FontFamily.Serif
                                )
                                IconButton(onClick = { showHighlightsDialog = false }) {
                                    Icon(Icons.Default.Close, contentDescription = "Kapat", tint = textColor)
                                }
                            }

                            Divider(color = textColor.copy(alpha = 0.12f))

                            if (highlights.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(48.dp), tint = secondaryTextColor)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Kayıtlı notunuz yok.", style = MaterialTheme.typography.bodyMedium, color = secondaryTextColor)
                                        Text("Paragraflara tıklayarak notlar alabilirsiniz.", style = MaterialTheme.typography.labelSmall, color = secondaryTextColor)
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    highlights.forEach { hl ->
                                        val cTitle = chapters.find { it.id == hl.chapterId }?.title ?: ""
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = textColor.copy(alpha = 0.05f)
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = cTitle,
                                                        fontSize = 10.sp,
                                                        color = secondaryTextColor,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = { viewModel.removeHighlightById(hl.id) },
                                                        modifier = Modifier.size(16.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "Sil", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(mapHexToColor(hl.highlightColor).copy(alpha = 0.4f))
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = "\"${hl.textToHighlight}\"",
                                                        fontSize = 12.sp,
                                                        color = textColor,
                                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                                    )
                                                }

                                                if (hl.note.isNotBlank()) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(Icons.Default.Notes, contentDescription = null, size(12.dp), tint = textColor)
                                                        Text(
                                                            text = hl.note,
                                                            fontSize = 12.sp,
                                                            color = textColor,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HighlightMarkerCircle(color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .shadow(2.dp, CircleShape)
            .clip(CircleShape)
            .background(color)
            .clickable { onClick() }
    )
}

@Composable
fun ThemeCardButton(
    label: String,
    selected: Boolean,
    previewBg: Color,
    previewText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(1.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(previewBg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else previewText.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Aa", fontSize = 18.sp, color = previewText, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, fontSize = 8.sp, color = previewText, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun BottomDockButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color(0xFFD0BCFF) else Color(0xFFE2E2E6).copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) Color(0xFFD0BCFF) else Color(0xFFE2E2E6).copy(alpha = 0.6f)
        )
    }
}

private fun size(dp: androidx.compose.ui.unit.Dp) = Modifier.size(dp)

// Utility to parse translucent hexadecimal colored strings
fun mapHexToColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        SoftYellowHighlight
    }
}

data class Quadruple<T1, T2, T3, T4>(
    val first: T1,
    val second: T2,
    val third: T3,
    val fourth: T4
)

// Main Pagination Logic
fun paginateChapter(content: String, fontSize: Float): List<Page> {
    if (content.isBlank()) return listOf(emptyList())
    
    // Split text by paragraphs
    val rawParagraphs = content.split("\n\n")
    val paragraphs = rawParagraphs.mapIndexed { idx, text -> 
        ParagraphItem(idx, text.trim()) 
    }.filter { it.text.isNotEmpty() }
    
    val pages = mutableListOf<Page>()
    var currentPage = mutableListOf<ParagraphItem>()
    var currentChars = 0
    
    // Smooth responsive character margin limits per page
    val maxCharsPerPage = (2000 - (fontSize - 12) * 55).toInt().coerceIn(350, 2500)

    for (p in paragraphs) {
        // If single paragraph is extremely large, slice it directly so it is comfortable on the page
        if (p.text.length > maxCharsPerPage) {
            val sentences = p.text.split(". ")
            var chunkText = StringBuilder()
            var subIdx = p.index
            for (sentence in sentences) {
                if (chunkText.length + sentence.length > maxCharsPerPage) {
                    currentPage.add(ParagraphItem(subIdx, chunkText.toString().trim()))
                    pages.add(currentPage)
                    currentPage = mutableListOf()
                    chunkText = StringBuilder()
                }
                chunkText.append(sentence).append(". ")
            }
            if (chunkText.isNotEmpty()) {
                currentPage.add(ParagraphItem(subIdx, chunkText.toString().trim()))
            }
            currentChars = chunkText.length
        } else {
            if (currentChars + p.text.length > maxCharsPerPage && currentPage.isNotEmpty()) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                currentChars = 0
            }
            currentPage.add(p)
            currentChars += p.text.length
        }
    }
    if (currentPage.isNotEmpty()) {
        pages.add(currentPage)
    }
    return if (pages.isEmpty()) listOf(emptyList()) else pages
}
