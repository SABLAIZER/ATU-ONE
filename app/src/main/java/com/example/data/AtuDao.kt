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

    @Query("UPDATE library_books SET isSaved = :saved WHERE id = :bookId")
    suspend fun updateLibraryBookSaved(bookId: String, saved: Boolean)

    @Query("UPDATE library_books SET isDownloaded = 1, downloads = downloads + 1 WHERE id = :bookId")
    suspend fun incrementLibraryBookDownload(bookId: String)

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
}
