package kurumi.unshackle.core.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DiscoveryModule {

    @Provides
    @Singleton
    @Named("discovery")
    fun provideDiscoveryClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

    @Provides
    @Singleton
    fun provideJustWatchApi(
        json: Json,
        @Named("discovery") client: OkHttpClient,
    ): JustWatchApi =
        Retrofit.Builder()
            .baseUrl("https://apis.justwatch.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(JustWatchApi::class.java)

    @Provides
    @Singleton
    fun provideHomeModulesApi(
        json: Json,
        @Named("discovery") client: OkHttpClient,
    ): HomeModulesApi =
        Retrofit.Builder()
            .baseUrl("https://apis.justwatch.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HomeModulesApi::class.java)
}
