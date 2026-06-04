package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.Book
import com.example.data.Chapter
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream
import java.util.regex.Pattern

object DocumentImporter {

    data class ImportedBookResult(
        val book: Book,
        val chapters: List<Chapter>
    )

    fun importDocument(context: Context, uri: Uri, fileName: String): ImportedBookResult {
        val contentResolver = context.contentResolver
        val fileExtension = fileName.substringAfterLast(".", "").lowercase()
        
        var rawText = ""
        val fileTypeLabel: String
        
        when (fileExtension) {
            "txt" -> {
                rawText = readTextFromUri(contentResolver.openInputStream(uri))
                fileTypeLabel = "METİN (TXT)"
            }
            "docx" -> {
                rawText = readDocxFromUri(contentResolver.openInputStream(uri))
                fileTypeLabel = "BELGE (DOCX)"
            }
            "pdf" -> {
                rawText = readPdfFromUri(contentResolver.openInputStream(uri))
                fileTypeLabel = "E-KİTAP (PDF)"
            }
            else -> {
                // Fallback / standard raw text
                rawText = readTextFromUri(contentResolver.openInputStream(uri))
                fileTypeLabel = "DÖKÜMAN"
            }
        }

        if (rawText.isBlank()) {
            rawText = "Bu dökümanın içeriği boş veya okunamadı. Lütfen geçerli bir döküman yükleyin."
        }

        // Auto-generation of Table of Contents
        val titleAndChapters = parseTextToChapters(fileName.substringBeforeLast("."), rawText)
        
        val randomCovers = listOf("#FF1F4E79", "#FF2D5F39", "#FF8B1A1A", "#FF5E35B1", "#FFD81B60", "#FF00897B", "#FFEE0000", "#FF455A64")
        val coverColor = randomCovers.random()

        val book = Book(
            title = titleAndChapters.first,
            author = "Yüklenen Belge",
            coverColor = coverColor,
            fileType = fileTypeLabel,
            isDownloaded = true
        )

        val preparedChapters = titleAndChapters.second.mapIndexed { index, pair ->
            Chapter(
                bookId = 0, // Assigned by Room insert
                title = pair.first,
                content = pair.second,
                sequenceIndex = index
            )
        }

        return ImportedBookResult(book, preparedChapters)
    }

    private fun readTextFromUri(inputStream: InputStream?): String {
        if (inputStream == null) return ""
        val content = StringBuilder()
        BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { reader ->
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                content.append(line).append("\n")
            }
        }
        return content.toString()
    }

    private fun readDocxFromUri(inputStream: InputStream?): String {
        if (inputStream == null) return ""
        val content = StringBuilder()
        try {
            val zipInputStream = ZipInputStream(inputStream)
            var entry = zipInputStream.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val reader = BufferedReader(InputStreamReader(zipInputStream, "UTF-8"))
                    var line: String?
                    val xmlStringBuilder = StringBuilder()
                    while (reader.readLine().also { line = it } != null) {
                        xmlStringBuilder.append(line)
                    }
                    
                    // Simple regex to extract text between <w:t> elements which contain Word text
                    val pattern = Pattern.compile("<w:t.*?>(.*?)</w:t>")
                    val matcher = pattern.matcher(xmlStringBuilder.toString())
                    while (matcher.find()) {
                        val txt = matcher.group(1) ?: ""
                        // Decode common XML entities
                        var decoded = txt
                            .replace("&amp;", "&")
                            .replace("&lt;", "<")
                            .replace("&gt;", ">")
                            .replace("&quot;", "\"")
                            .replace("&apos;", "'")
                        content.append(decoded)
                    }
                    break
                }
                zipInputStream.closeEntry()
                entry = zipInputStream.nextEntry
            }
            zipInputStream.close()
        } catch (e: Exception) {
            e.printStackTrace()
            return "DOCX Ayrıştırma Hatası: " + e.localizedMessage
        }
        return content.toString()
    }

    private fun readPdfFromUri(inputStream: InputStream?): String {
        if (inputStream == null) return ""
        val content = StringBuilder()
        try {
            // A simple pure Kotlin stream extractor for PDF textual elements.
            // PDF text elements are enclosed in layout blocks, typically inside BT...ET blocks
            // with text strings appearing inside parentheses (string).
            val bytes = inputStream.readBytes()
            var i = 0
            val len = bytes.size
            while (i < len - 1) {
                // Look for text token '('
                if (bytes[i] == '('.code.toByte()) {
                    val start = i + 1
                    var end = start
                    var escape = false
                    while (end < len) {
                        if (escape) {
                            escape = false
                        } else if (bytes[end] == '\\'.code.toByte()) {
                            escape = true
                        } else if (bytes[end] == ')'.code.toByte()) {
                            break
                        }
                        end++
                    }
                    if (end < len) {
                        val textBytes = bytes.copyOfRange(start, end)
                        // Make a string, filtering out non-printable ASCII/Turkish chars or just basic mapping
                        val textStr = String(textBytes, Charsets.ISO_8859_1)
                        if (isValidPdfString(textStr)) {
                            content.append(textStr)
                        }
                        i = end
                    }
                }
                i++
            }
            inputStream.close()
        } catch (e: Exception) {
            e.printStackTrace()
            return "PDF Ayrıştırma Hatası: " + e.localizedMessage
        }

        // Clean up formatting
        var cleaned = content.toString()
            .replace(Regex("\\s+"), " ")
            .replace("\\(", "(")
            .replace("\\)", ")")
        
        // Split with some margin to look like paragraphs
        val formatted = StringBuilder()
        val sentences = cleaned.split(". ")
        var sentenceCount = 0
        for (sentence in sentences) {
            formatted.append(sentence).append(". ")
            sentenceCount++
            if (sentenceCount % 6 == 0) {
                formatted.append("\n\n")
            }
        }
        return formatted.toString()
    }

    private fun isValidPdfString(str: String): Boolean {
        if (str.length < 2) return false
        // PDFs contain many binary/system streams. We filter out those without normal alphanumeric density.
        val alphas = str.count { it.isLetterOrDigit() || it.isWhitespace() }
        val density = alphas.toFloat() / str.length
        return density > 0.85f && !str.contains(Regex("^\\s*$"))
    }

    private fun parseTextToChapters(bookTitle: String, content: String): Pair<String, List<Pair<String, String>>> {
        val lines = content.split("\n")
        val chapters = mutableListOf<Pair<String, String>>()
        var currentChapterTitle = "Giriş"
        val currentChapterContent = StringBuilder()

        // Match patterns like "Bölüm 1", "BÖLÜM I", "CHAPTER III", "Giriş:", "1."
        val chapterRegex = Regex("^(BÖLÜM|Bölüm|Chapter|KISIM|Kısım)\\s+(\\d+|[IVXLCDM]+).*$|^(Giriş|Önsöz|Son Söz|GİRİŞ|ÖNSÖZ)$")

        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.isNotEmpty() && chapterRegex.matches(trimmedLine)) {
                // Save current chapter if we have accumulated content
                if (currentChapterContent.isNotBlank()) {
                    chapters.add(Pair(currentChapterTitle, currentChapterContent.toString().trim()))
                    currentChapterContent.clear()
                }
                currentChapterTitle = trimmedLine
            } else {
                currentChapterContent.append(line).append("\n")
            }
        }

        // Append the last chapter
        if (currentChapterContent.isNotBlank() || chapters.isEmpty()) {
            chapters.add(Pair(currentChapterTitle, currentChapterContent.toString().trim()))
        }

        // If only 1 chapter was formed and it is very long, automatically slice it up to provide a nice TOC
        if (chapters.size == 1) {
            val fullText = chapters[0].second
            if (fullText.length > 6000) {
                val slicedChapters = mutableListOf<Pair<String, String>>()
                val chunkSize = 3500
                var startIndex = 0
                var chapterNum = 1
                while (startIndex < fullText.length) {
                    var endIndex = startIndex + chunkSize
                    if (endIndex >= fullText.length) {
                        endIndex = fullText.length
                    } else {
                        // Attempt to break at a clean double newline or paragraph breakpoint
                        val searchTarget = fullText.substring(startIndex, endIndex)
                        val lastParagraphBreak = searchTarget.lastIndexOf("\n\n")
                        if (lastParagraphBreak > 1000) {
                            endIndex = startIndex + lastParagraphBreak
                        }
                    }
                    val chunkText = fullText.substring(startIndex, endIndex).trim()
                    if (chunkText.isNotEmpty()) {
                        slicedChapters.add(Pair("Bölüm $chapterNum", chunkText))
                        chapterNum++
                    }
                    startIndex = endIndex
                }
                return Pair(bookTitle, slicedChapters)
            }
        }

        return Pair(bookTitle, chapters)
    }
}
