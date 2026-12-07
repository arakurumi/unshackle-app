package kurumi.unshackle.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TrackEntity::class, TrackItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class TrackingDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
}
