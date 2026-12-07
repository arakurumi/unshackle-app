package kurumi.unshackle.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TrackingDatabase =
        Room.databaseBuilder(context, TrackingDatabase::class.java, "unshackle_tracking.db")
            .build()

    @Provides
    fun provideTrackDao(database: TrackingDatabase): TrackDao = database.trackDao()
}
