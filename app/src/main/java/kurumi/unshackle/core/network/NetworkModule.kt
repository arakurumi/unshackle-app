package kurumi.unshackle.core.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kurumi.unshackle.BuildConfig
import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.datastore.SettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = AppJson

    private fun loggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
            redactHeader("X-Secret-Key")
            redactHeader("Authorization")
        }

    @Provides
    @Singleton
    @Named("api")
    fun provideApiClient(settings: SettingsRepository): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(ServerUrlInterceptor(settings))
            .addInterceptor(AuthInterceptor(settings))
            .addInterceptor(GetRetryInterceptor())
            .addInterceptor(loggingInterceptor())
            .build()

    @Provides
    @Singleton
    @Named("sse")
    fun provideSseClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(@Named("api") client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl("http://localhost/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideApi(retrofit: Retrofit): UnshackleApi = retrofit.create(UnshackleApi::class.java)
}
