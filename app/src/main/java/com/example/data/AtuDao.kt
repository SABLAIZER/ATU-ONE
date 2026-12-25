package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AtuDao {
    // Courses for CGPA
    @Query("SELECT * FROM courses ORDER BY createdAt DESC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun getCourseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(courses: List<CourseEntity>)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourseById(id: Int)

    @Query("DELETE FROM courses")
    suspend fun clearAllCourses()

    // Downloaded Past Questions PDFs
    @Query("SELECT paperId FROM downloaded_papers")
    fun observeDownloadedPaperIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markPaperDownloaded(entity: DownloadedPaperEntity)

    @Query("DELETE FROM downloaded_papers WHERE paperId = :paperId")
    suspend fun removeDownloadedPaper(paperId: String)

    // Wallet Transactions
    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    fun observeTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT COUNT(*) FROM wallet_transactions")
    suspend fun getTransactionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<WalletTransactionEntity>)

    @Query("DELETE FROM wallet_transactions")
    suspend fun clearTransactions()

    // Bookmarks & Event RSVPs
    @Query("SELECT itemId FROM campus_bookmarks")
    fun observeBookmarkIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: CampusBookmarkEntity)

    @Query("DELETE FROM campus_bookmarks WHERE itemId = :itemId")
    suspend fun removeBookmark(itemId: String)

    // Registered Student Accounts
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: StudentAccountEntity)

    @Query("SELECT * FROM student_accounts WHERE studentId = :studentId LIMIT 1")
    suspend fun getAccountByStudentId(studentId: String): StudentAccountEntity?

    @Query("SELECT COUNT(*) FROM student_accounts")
    suspend fun getAccountCount(): Int

    // Timetable Classes & Synced Semester Planner Events
    @Query("SELECT * FROM timetable_classes ORDER BY createdAt ASC")
    fun observeTimetableClasses(): Flow<List<TimetableClassEntity>>

    @Query("SELECT COUNT(*) FROM timetable_classes")
    suspend fun getTimetableCount(): Int

    @Query("SELECT COUNT(*) FROM timetable_classes WHERE entryType != 'CLASS'")
    suspend fun getPlannerEventCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableClass(item: TimetableClassEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableClassReturningId(item: TimetableClassEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimetableClasses(items: List<TimetableClassEntity>)

    @Query("UPDATE timetable_classes SET reminderEnabled = :enabled WHERE id = :id")
    suspend fun updateTimetableReminder(id: Int, enabled: Boolean)

    @Query("DELETE FROM timetable_classes WHERE entryType = 'CLASS' AND isUserCustom = 0")
    suspend fun deleteSeededTimetableClasses()

    @Query("DELETE FROM timetable_classes WHERE id = :id")
    suspend fun deleteTimetableClassById(id: Int)

    // Marketplace Items
    @Query("SELECT * FROM marketplace_items ORDER BY createdAt DESC")
    fun observeMarketplaceItems(): Flow<List<MarketplaceItemEntity>>

    @Query("SELECT COUNT(*) FROM marketplace_items")
    suspend fun getMarketplaceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketplaceItem(item: MarketplaceItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketplaceItems(items: List<MarketplaceItemEntity>)

    @Query("DELETE FROM marketplace_items WHERE id = :id")
    suspend fun deleteMarketplaceItemById(id: Int)

    // ATU ONE E-Library Books
    @Query("SELECT * FROM library_books ORDER BY createdAt DESC")
    fun observeLibraryBooks(): Flow<List<LibraryBookEntity>>

    @Query("SELECT COUNT(*) FROM library_books")
    suspend fun getLibraryBookCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLibraryBook(book: LibraryBookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLibraryBooks(books: List<LibraryBookEntity>)

    @Query("SELECT * FROM library_books WHERE id = :bookId LIMIT 1")
    suspend fun getLibraryBookById(bookId: String): LibraryBookEntity?

    @Query("SELECT id FROM library_books WHERE isSaved = 1")
    suspend fun getSavedLibraryBookIds(): List<String>

    @Query("UPDATE library_books SET isSaved = 0")
    suspend fun clearAllSavedLibraryBooks()

    @Query("UPDATE library_books SET isSaved = 1 WHERE id IN (:bookIds)")
    suspend fun markLibraryBooksSaved(bookIds: List<String>)

    @Query("SELECT COUNT(*) FROM library_books WHERE isDownloaded = 1")
    suspend fun getDownloadedLibraryBookCount(): Int

    @Query("UPDATE library_books SET isSaved = :saved WHERE id = :bookId")
    suspend fun updateLibraryBookSaved(bookId: String, saved: Boolean)

    @Query("UPDATE library_books SET isDownloaded = 1, downloads = downloads + 1 WHERE id = :bookId")
    suspend fun incrementLibraryBookDownload(bookId: String)

    @Query(
        "UPDATE library_books SET isDownloaded = :downloaded, " +
            "downloads = CASE WHEN :incrementDownloads THEN downloads + 1 ELSE downloads END, " +
            "cachedFilePath = :cachedFilePath, downloadedAt = :downloadedAt WHERE id = :bookId"
    )
    suspend fun updateLibraryBookOfflineState(
        bookId: String,
        downloaded: Boolean,
        incrementDownloads: Boolean,
        cachedFilePath: String,
        downloadedAt: Long
    )

    // E-Library Top Uploaders Leaderboard
    @Query("SELECT * FROM library_leaderboard ORDER BY points DESC, booksUploaded DESC, updatedAt DESC")
    fun observeTopUploaders(): Flow<List<UploaderLeaderboardEntity>>

    @Query("SELECT COUNT(*) FROM library_leaderboard")
    suspend fun getLeaderboardCount(): Int

    @Query("SELECT * FROM library_leaderboard WHERE studentId = :studentId LIMIT 1")
    suspend fun getUploaderById(studentId: String): UploaderLeaderboardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUploader(uploader: UploaderLeaderboardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUploaders(uploaders: List<UploaderLeaderboardEntity>)

    // Cached Past Questions (Courses & PDFs)
    @Query("SELECT * FROM cached_pq_courses ORDER BY code ASC")
    fun observePastQuestionCourses(): Flow<List<PastQuestionCourseEntity>>

    @Query("SELECT COUNT(*) FROM cached_pq_courses")
    suspend fun getPastQuestionCourseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPastQuestionCourses(courses: List<PastQuestionCourseEntity>)

    @Query("SELECT * FROM cached_pq_pdfs ORDER BY year DESC, fileName ASC")
    fun observePastQuestionPdfs(): Flow<List<PastQuestionPdfEntity>>

    @Query("SELECT COUNT(*) FROM cached_pq_pdfs")
    suspend fun getPastQuestionPdfCount(): Int

    @Query("SELECT COUNT(*) FROM cached_pq_pdfs WHERE isDownloaded = 1")
    suspend fun getDownloadedPastQuestionPdfCount(): Int

    @Query("SELECT * FROM cached_pq_pdfs WHERE id = :pdfId LIMIT 1")
    suspend fun getPastQuestionPdfById(pdfId: String): PastQuestionPdfEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPastQuestionPdfs(pdfs: List<PastQuestionPdfEntity>)

    @Query("UPDATE cached_pq_pdfs SET isDownloaded = :downloaded, cachedFilePath = :cachedFilePath, cachedAt = :cachedAt WHERE id = :pdfId")
    suspend fun updatePastQuestionPdfOffline(
        pdfId: String,
        downloaded: Boolean,
        cachedFilePath: String,
        cachedAt: Long
    )

    // Cache Sync Metadata
    @Query("SELECT * FROM cache_sync_status ORDER BY cacheKey ASC")
    fun observeCacheSyncStatuses(): Flow<List<CacheSyncStatusEntity>>

    @Query("SELECT COUNT(*) FROM cache_sync_status")
    suspend fun getCacheSyncStatusCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCacheSyncStatus(status: CacheSyncStatusEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCacheSyncStatuses(statuses: List<CacheSyncStatusEntity>)

    @Query("DELETE FROM library_books WHERE id = :bookId")
    suspend fun deleteLibraryBookById(bookId: String)

    // Campus Announcements (Admin-managed + seeded)
    @Query("SELECT * FROM campus_announcements ORDER BY isUrgent DESC, createdAt DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Query("SELECT COUNT(*) FROM campus_announcements")
    suspend fun getAnnouncementCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(item: AnnouncementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(items: List<AnnouncementEntity>)

    @Query("DELETE FROM campus_announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: String)

    // Campus Hostels (Admin-managed + seeded)
    @Query("SELECT * FROM campus_hostels ORDER BY createdAt DESC")
    fun observeHostels(): Flow<List<HostelEntity>>

    @Query("SELECT COUNT(*) FROM campus_hostels")
    suspend fun getHostelCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHostel(item: HostelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHostels(items: List<HostelEntity>)

    @Query("DELETE FROM campus_hostels WHERE id = :id")
    suspend fun deleteHostelById(id: String)

    // Live Classes (Admin-managed + seeded)
    @Query("SELECT * FROM live_classes ORDER BY startHour ASC, createdAt DESC")
    fun observeLiveClasses(): Flow<List<LiveClassEntity>>

    @Query("SELECT COUNT(*) FROM live_classes")
    suspend fun getLiveClassCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveClass(item: LiveClassEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveClasses(items: List<LiveClassEntity>)

    @Query("UPDATE live_classes SET statusName = :statusName WHERE id = :id")
    suspend fun updateLiveClassStatus(id: String, statusName: String)

    @Query("DELETE FROM live_classes WHERE id = :id")
    suspend fun deleteLiveClassById(id: String)

    // Campus Map Locations (Admin-managed + seeded)
    @Query("SELECT * FROM campus_locations ORDER BY isCibt ASC, name ASC")
    fun observeCampusLocations(): Flow<List<CampusLocationEntity>>

    @Query("SELECT COUNT(*) FROM campus_locations")
    suspend fun getCampusLocationCount(): Int

    @Query("SELECT id FROM campus_locations")
    suspend fun getCampusLocationIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampusLocation(item: CampusLocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampusLocations(items: List<CampusLocationEntity>)

    @Query("DELETE FROM campus_locations WHERE id = :id")
    suspend fun deleteCampusLocationById(id: String)
}


