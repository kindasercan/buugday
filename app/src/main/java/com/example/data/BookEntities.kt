package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val coverColor: String, // Hex string, e.g. "#FF8E53"
    val addedDate: Long = System.currentTimeMillis(),
    val fileType: String = "TXT", // "PDF", "DOCX", "TXT", "KINDLE-DEMO"
    val lastReadChapterIndex: Int = 0, // Points to index of chapter in book
    val lastReadPageIndex: Int = 0, // Points to page inside that chapter
    val isDownloaded: Boolean = true // Mock download toggle
) {
    val progressPercent: Float
        get() = 0f // We can compute progress based on current chapter / total chapters or custom logic
}

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId"])]
)
data class Chapter(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val title: String,
    val content: String,
    val sequenceIndex: Int // Ordered chapters
)

@Entity(
    tableName = "highlights",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId"])]
)
data class Highlight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val chapterId: Long,
    val paragraphIndex: Int, // The paragraph block index in the chapter
    val textToHighlight: String,
    val note: String = "",
    val highlightColor: String = "#FFFE525A", // default warm yellow / soft coral
    val createdAt: Long = System.currentTimeMillis()
)
