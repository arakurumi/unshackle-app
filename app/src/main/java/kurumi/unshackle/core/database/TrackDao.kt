package kurumi.unshackle.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query(
        """
        SELECT tracks.*,
            (SELECT COUNT(*) FROM track_items
                WHERE track_items.trackId = tracks.id AND seenAt IS NULL AND goneAt IS NULL) AS unseen,
            (SELECT COUNT(*) FROM track_items WHERE track_items.trackId = tracks.id) AS total
        FROM tracks
        ORDER BY addedAt DESC
        """,
    )
    fun observeTracks(): Flow<List<TrackWithCounts>>

    @Query("SELECT * FROM tracks WHERE state = 'active' ORDER BY addedAt ASC")
    suspend fun activeTracks(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrack(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE id = :id")
    fun observeTrack(id: String): Flow<TrackEntity?>

    @Query(
        """
        SELECT * FROM tracks
        WHERE service = :service AND titleId = :titleId
          AND ((remote IS NULL AND :remote IS NULL) OR remote = :remote)
        LIMIT 1
        """,
    )
    suspend fun findTrack(service: String, titleId: String, remote: String?): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTrack(track: TrackEntity)

    @Update
    suspend fun updateTrack(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: String)

    @Query("UPDATE tracks SET lastCheckedAt = :time, lastError = :error WHERE id = :id")
    suspend fun updateCheckState(id: String, time: Long, error: String?)

    @Query("SELECT * FROM track_items WHERE trackId = :trackId ORDER BY code ASC")
    suspend fun getItems(trackId: String): List<TrackItemEntity>

    @Query("SELECT * FROM track_items WHERE trackId = :trackId ORDER BY code ASC")
    fun observeItems(trackId: String): Flow<List<TrackItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<TrackItemEntity>)

    @Query("UPDATE track_items SET seenAt = :at WHERE trackId = :trackId AND code IN (:codes)")
    suspend fun markSeen(trackId: String, codes: List<String>, at: Long)

    @Query("UPDATE track_items SET seenAt = :at WHERE trackId = :trackId AND seenAt IS NULL")
    suspend fun markAllSeen(trackId: String, at: Long)

    @Query("UPDATE track_items SET seenAt = :at WHERE seenAt IS NULL")
    suspend fun markAllSeenGlobally(at: Long)

    @Query("UPDATE track_items SET goneAt = :at WHERE trackId = :trackId AND code = :code")
    suspend fun markGone(trackId: String, code: String, at: Long)

    @Query("UPDATE track_items SET goneAt = NULL WHERE trackId = :trackId AND code = :code")
    suspend fun clearGone(trackId: String, code: String)
}
