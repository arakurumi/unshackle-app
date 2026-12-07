package kurumi.unshackle.core

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.network.UnshackleApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

class ApiContractTest {
    private lateinit var server: MockWebServer
    private lateinit var api: UnshackleApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(UnshackleApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `health decodes version and update check`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"status":"ok","version":"5.4.0","code_hash":"abc","unknown":true,"update_check":{"update_available":true,"current_version":"5.4.0","latest_version":"5.5.0"}}""",
            ),
        )
        val health = api.health()
        assertEquals("ok", health.status)
        assertEquals("5.4.0", health.version)
        assertEquals("abc", health.codeHash)
        assertEquals(true, health.updateCheck?.updateAvailable)
        assertEquals("5.5.0", health.updateCheck?.latestVersion)
    }

    @Test
    fun `job decodes progress, prompts and parameters`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"job_id":"j1","status":"downloading","progress":42.5,"parameters":{"wanted":["S01E01","S01E02"],"skip_dl":false},"track_progress":[{"label":"video","progress":50,"speed":"1.2 MB/s"}],"skipped_subtitles":[{"id":"s1","language":"id"}],"input_prompt":"OTP","qr":"code","output_files":[]}""",
            ),
        )
        val job = api.job("j1")
        assertEquals("downloading", job.status)
        assertEquals(42.5, job.progress!!, 0.001)
        assertEquals("OTP", job.inputPrompt)
        assertEquals("code", job.qr)
        assertEquals("video", job.trackProgress?.first()?.label)
        assertEquals("id", job.skippedSubtitles?.first()?.language)
        assertEquals(2, (job.parameters?.get("wanted") as? kotlinx.serialization.json.JsonArray)?.size)
    }

    @Test
    fun `search decodes results and tolerates null descriptions`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"results":[{"id":"1","title":"Show","description":null,"label":"1080p"}],"count":1}""",
            ),
        )
        val response = api.search(buildJsonObject {})
        assertEquals(1, response.count)
        assertEquals("Show", response.results.first().title)
        assertNull(response.results.first().description)
        assertEquals("1080p", response.results.first().label)
    }

    @Test
    fun `download returns the job reference`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"job_id":"j9","status":"queued","created_time":"2026-01-01T00:00:00Z"}""",
            ),
        )
        val response = api.download(buildJsonObject {})
        assertTrue(response.isSuccessful)
        val payload: JsonObject = requireNotNull(response.body())
        assertEquals("j9", payload["job_id"]?.jsonPrimitive?.content)
        assertEquals("queued", payload["status"]?.jsonPrimitive?.content)
    }

    @Test
    fun `download refusal is not decoded as a job reference`() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"status":"401","message":"Secret Key is Empty."}"""),
        )
        val response = api.download(buildJsonObject {})
        assertTrue(response.isSuccessful)
        val payload: JsonObject = requireNotNull(response.body())
        assertNull(payload["job_id"])
        assertEquals("Secret Key is Empty.", payload["message"]?.jsonPrimitive?.content)
    }
}
