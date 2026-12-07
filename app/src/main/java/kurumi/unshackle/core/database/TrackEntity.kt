package kurumi.unshackle.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracks",
    indices = [Index(value = ["service", "titleId"])],
)
data class TrackEntity(
    @PrimaryKey val id: String,
    val service: String,
    val titleId: String,
    val label: String,
    val presetJson: String,
    val state: String,
    val addedAt: Long,
    val lastCheckedAt: Long?,
    val lastError: String?,
    val intervalMinutes: Int?,
    val remote: String?,
    val coverUrl: String?,
    val seriesTitle: String?,
)

@Entity(
    tableName = "track_items",
    primaryKeys = ["trackId", "code"],
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trackId")],
)
data class TrackItemEntity(
    val trackId: String,
    val code: String,
    val title: String?,
    val firstSeen: Long,
    val seenAt: Long?,
    val goneAt: Long?,
)

data class TrackWithCounts(
    @Embedded val track: TrackEntity,
    val unseen: Int,
    val total: Int,
)
