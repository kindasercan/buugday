package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class BookRepository(private val bookDao: BookDao) {

    val allBooks: Flow<List<Book>> = bookDao.getAllBooks()

    fun getBookByIdFlow(id: Long): Flow<Book?> = bookDao.getBookByIdFlow(id)

    fun getChaptersFlow(bookId: Long): Flow<List<Chapter>> = bookDao.getChaptersForBookFlow(bookId)

    suspend fun getChapters(bookId: Long): List<Chapter> = bookDao.getChaptersForBook(bookId)

    fun getHighlightsFlow(bookId: Long): Flow<List<Highlight>> = bookDao.getHighlightsForBookFlow(bookId)

    fun getHighlightsByChapterFlow(bookId: Long, chapterId: Long): Flow<List<Highlight>> =
        bookDao.getHighlightsByChapterFlow(bookId, chapterId)

    suspend fun insertBook(book: Book): Long = bookDao.insertBook(book)

    suspend fun insertChapters(chapters: List<Chapter>) = bookDao.insertChapters(chapters)

    suspend fun updateBookProgress(bookId: Long, chapterIndex: Int, pageIndex: Int) {
        val existing = bookDao.getBookById(bookId)
        if (existing != null) {
            bookDao.updateBook(
                existing.copy(
                    lastReadChapterIndex = chapterIndex,
                    lastReadPageIndex = pageIndex
                )
            )
        }
    }

    suspend fun addHighlight(bookId: Long, chapterId: Long, paragraphIndex: Int, text: String, note: String, color: String) {
        val highlight = Highlight(
            bookId = bookId,
            chapterId = chapterId,
            paragraphIndex = paragraphIndex,
            textToHighlight = text,
            note = note,
            highlightColor = color
        )
        bookDao.insertHighlight(highlight)
    }

    suspend fun removeHighlight(bookId: Long, chapterId: Long, paragraphIndex: Int) {
        bookDao.deleteHighlight(bookId, chapterId, paragraphIndex)
    }

    suspend fun deleteHighlightById(id: Long) {
        bookDao.deleteHighlightById(id)
    }

    suspend fun deleteBook(bookId: Long) {
        bookDao.deleteBookById(bookId)
    }

    suspend fun seedDemoBooksIfEmpty() {
        // Read current books list in a coroutine
        val currentBooks = bookDao.getAllBooks().first()
        if (currentBooks.isEmpty()) {
            val nutukId = bookDao.insertBook(
                Book(
                    title = "Nutuk",
                    author = "Mustafa Kemal Atatürk",
                    coverColor = "#FF8B1A1A", // Dark crimson elegant cover
                    fileType = "TÜRKÇE KLASİK",
                    isDownloaded = true
                )
            )

            bookDao.insertChapters(
                listOf(
                    Chapter(
                        bookId = nutukId,
                        title = "Giriş: Samsun'a Çıkış",
                        content = """1919 yılı Mayısının 19'uncu günü Samsun'a çıktım. Genel durum ve manzara şöyleydi:
Osmanlı Devleti'nin içinde bulunduğu grup, Birinci Dünya Savaşı'nda yenilmiş, Osmanlı ordusu her tarafta zedelenmiş, şartları ağır bir mütarekename imzalanmış. Büyük Savaş'ın uzun yılları boyunca millet yorgun ve fakir bir durumda.
Milleti ve memleketi Birinci Dünya Savaşı'na sürükleyenler, kendi hayatlarının endişesine düşerek memleketten kaçmışlar. Saltanat ve hilafet makamında oturan Vahdettin, soysuzlaşmış, yalnız kendini ve tahtını koruyabileceğini hayal ettiği alçakça tedbirler araştırmakta.
Damat Ferit Paşa'nın başkanlığındaki kabine; aciz, haysiyetsiz ve korkak. Yalnız padişahın iradesine boyun eğmekte ve onunla birlikte kendilerini koruyabilecek herhangi bir duruma razı.
Ordunun elinden silahları ve cephanesi alınmış ve alınmakta...""",
                        sequenceIndex = 0
                    ),
                    Chapter(
                        bookId = nutukId,
                        title = "Milli Kuruluşlar ve Direniş",
                        content = """Bu durum karşısında ve özellikle İtilaf Devletleri'nin yer yer haksız işgallere başlaması üzerine, milletimiz her köşede bölgesel savunma dernekleri kurmaya başladı. Trakya-Paşaeli Müdafaa-i Heyet-i Osmaniyesi, Doğu Anadolu Müdafaa-i Hukuk-ı Milliye Cemiyeti ve İzmir Müdafaa-i Hukuk-ı Milliye Cemiyeti gibi kuruluşlar kuruldu.
Fakat bu derneklerin her biri kendi bölgesini kurtarmaya çalışıyordu. Aralarındaki bağ son derece zayıftı. Memleket kurtuluşu için genel bir vizyona ihtiyaç vardı.
Karargahım olan Sivas ve Amasya'da yaptığım görüşmelerde, vatanın bütünlüğünün ve milletin bağımsızlığının tehlikede olduğunu, ancak ve ancak milletin azim ve kararının bu gidişatı tersine çevireceğini bir kez daha açıkça ilan ettik.""",
                        sequenceIndex = 1
                    ),
                    Chapter(
                        bookId = nutukId,
                        title = "Kurtuluş Çaresi ve Kararımız",
                        content = """Efendiler, bu manzara karşısında tek bir karar vardı. O da milli egemenliğe dayanan, kayıtsız şartsız bağımsız, yeni bir Türk devleti kurmaktır.
İngiliz himayesini istemek, Amerikan mandasını dilemek gibi teslimiyetçi fikirler kesin olarak reddedilmiştir. Yabancı bir devletin koruyuculuğunu kabul etmek, insanlık vasıflarından yoksunluğu ve güçsüzlüğü itiraftan başka bir şey değildi. Gerçekten de, bu durumdaki bir millet için esaret zincirlerini kırmaktan başka kurtuluş yolu yoktu.
Temel ilke şudur: Türk milletinin haysiyetli ve şerefli bir millet olarak yaşamasıdır. Bu da ancak tam bağımsızlığa sahip olmakla sağlanabilir. "Ya istiklal ya ölüm!" diyerek yola çıktık.""",
                        sequenceIndex = 2
                    )
                )
            )

            val kucukPrensId = bookDao.insertBook(
                Book(
                    title = "Küçük Prens",
                    author = "Antoine de Saint-Exupéry",
                    coverColor = "#FF1F4E79", // Deep space outer-blue
                    fileType = "DÜNYA KLASİĞİ",
                    isDownloaded = true
                )
            )

            bookDao.insertChapters(
                listOf(
                    Chapter(
                        bookId = kucukPrensId,
                        title = "Bölüm I: Boa Yılanı",
                        content = """Altı yaşındayken, balta girmemiş ormanlar üzerine yapılmış gerçek dışı bir kitapta harikulade bir resim görmüştüm. Vahşi hayvanları yutan bir boa yılanını gösteriyordu. Resme bakıp uzun uzun düşündüm ve ben de bir boa yılanı resmi çizdim.
Çizdiğim bu birinci resmi büyüklere gösterdiğimde, korkup korkmadıklarını sordum. Bana, "Bir şapkadan neden korkalım ki?" dediler.
Oysa benim çizdiğim resim bir şapka değil, yuttuğu fili sindirmeye çalışan devasa bir boa yılanıydı. Büyükler hiçbir şeyi asla kendi başlarına anlayamazlar. Onlara her şeyi tekrar tekrar açıklamak biz çocuklar için çok yorucudur.""",
                        sequenceIndex = 0
                    ),
                    Chapter(
                        bookId = kucukPrensId,
                        title = "Bölüm II: Karşılaşma",
                        content = """Böylece, konuşabileceğim gerçek dostlar bulamadan, altı yıl önce Büyük Sahra Çölü'nde uçağım arızalanana kadar yapayalnız yaşadım. Yanımda ne bir makinist vardı ne de yolcu; uçağın motorundaki ciddi bir arızayı tek başıma onarmaya çalışacaktım. İçme suyum ise ancak sekiz gün yetebilirdi.
Çöldeki ilk gecemde, insan yerleşimlerinden binlerce mil uzakta kumların üzerinde uyuyakaldım.
Sabah gün ağarırken garip, incecik bir sesle uyandım. Ses şöyle diyordu:
- Lütfen bana bir koyun çizer misin?
Gözlerimi şaşkınlıkla açarak doğruldum. Karşımda gözlerini dikmiş, ciddiyetle beni izleyen, son derece sıra dışı, küçük bir altın saçlı çocuk duruyordu.""",
                        sequenceIndex = 1
                    ),
                    Chapter(
                        bookId = kucukPrensId,
                        title = "Bölüm III: Asteroid B-612",
                        content = """Küçük prensin geldiği yer hakkında yeni bir şey öğrenmem uzun sürdü. Bana durmadan sorular soruyor, ama kendisininkileri hiç duymuyordu. Sorularından damla damla dökülen kelimeler sayesinde her şeyi yavaş yavaş anladım.
Uçağımı gördüğünde sordu: "Bu nesne de nedir?"
- O bir nesne değil. O gökyüzünde uçan bir uçak. Benim uçağım.
O zaman çok şaşırdı: "Nasıl yani? Sen gökten mi düştün?"
Gülümseyerek evet dedim. O da tatlı bir kahkaha attı. İşte o an onun başka bir gezegenden, belki de ev büyüklüğündeki küçük bir asteroidden (B-612) geldiğini anladım.""",
                        sequenceIndex = 2
                    )
                )
            )
        }
    }
}
