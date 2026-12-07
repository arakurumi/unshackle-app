package kurumi.unshackle.domain.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestsTest {
    @Test
    fun `download request puts service cli options last`() {
        val serviceFields = listOf(OptionField("profile", FieldType.TEXT, "Profile"))
        val body = buildDownloadRequest(
            service = "ATV",
            titleId = "123",
            selection = DownloadSelection(
                wanted = listOf("S01E01", "S01E02"),
                quality = listOf("1080", "2160"),
                vcodec = listOf("H.265"),
                range = listOf("HDR10"),
                audioLanguages = listOf("en"),
                subtitleLanguages = listOf("id"),
            ),
            advancedFields = listOf(OptionField("profile", FieldType.TEXT, "Profile")),
            advancedValues = OptionValues().withText("profile", "default"),
            serviceOptionFields = serviceFields,
            serviceOptionValues = OptionValues().withText("profile", "service-profile"),
            transport = TransportOptions(remote = "edge"),
        )
        assertEquals("ATV", body["service"]?.jsonPrimitive?.content)
        assertEquals("123", body["title_id"]?.jsonPrimitive?.content)
        assertEquals("edge", body["remote"]?.jsonPrimitive?.content)
        assertEquals(
            listOf("S01E01", "S01E02"),
            (body["wanted"] as JsonArray).map { it.jsonPrimitive.content },
        )
        assertEquals(
            listOf(1080, 2160),
            (body["quality"] as JsonArray).map { it.jsonPrimitive.content.toInt() },
        )
        assertEquals("service-profile", body["profile"]?.jsonPrimitive?.content)
    }

    @Test
    fun `list request from preset keeps only listing options`() {
        val preset = kotlinx.serialization.json.buildJsonObject {
            put("service", "ATV")
            put("title_id", "wrong")
            put("profile", "default")
            put("proxy", "US")
            put("no_proxy", false)
            put("wanted", JsonArray(listOf(JsonPrimitive("S01E01"))))
            put("quality", JsonArray(listOf(JsonPrimitive(1080))))
            put("vcodec", JsonArray(listOf(JsonPrimitive("H.265"))))
            put("tvdb_id", "99")
            put("tag", "GROUP")
            put("is_movie", true)
        }
        val body = buildListRequestFromPreset(preset, "ATV", "1234", remote = null)
        assertEquals("ATV", body["service"]?.jsonPrimitive?.content)
        assertEquals("1234", body["title_id"]?.jsonPrimitive?.content)
        assertEquals("default", body["profile"]?.jsonPrimitive?.content)
        assertEquals("US", body["proxy"]?.jsonPrimitive?.content)
        assertTrue(body["is_movie"]?.jsonPrimitive?.boolean == true)
        assertFalse(body.containsKey("wanted"))
        assertFalse(body.containsKey("quality"))
        assertFalse(body.containsKey("vcodec"))
        assertFalse(body.containsKey("tvdb_id"))
        assertFalse(body.containsKey("tag"))
    }

    @Test
    fun `tracking preset stores selectors without transport identity`() {
        val preset = buildTrackingPreset(
            selection = DownloadSelection(quality = listOf("1080"), audioLanguages = listOf("en")),
            advancedValues = OptionValues().withText("profile", "default"),
        )
        assertEquals(listOf(1080), (preset["quality"] as JsonArray).map { it.jsonPrimitive.content.toInt() })
        assertEquals(listOf("en"), (preset["a_lang"] as JsonArray).map { it.jsonPrimitive.content })
        assertEquals("default", preset["profile"]?.jsonPrimitive?.content)
        assertFalse(preset.containsKey("service"))
        assertFalse(preset.containsKey("title_id"))
    }

    @Test
    fun `tracking preset drops episode picks and keeps extras`() {
        val preset = buildTrackingPreset(
            selection = DownloadSelection(quality = listOf("1080")),
            advancedValues = OptionValues().withFlag("latest_episode", true),
            extra = kotlinx.serialization.json.buildJsonObject { put("tvdb_id", "99") },
        )
        assertEquals(listOf(1080), (preset["quality"] as JsonArray).map { it.jsonPrimitive.content.toInt() })
        assertEquals("99", preset["tvdb_id"]?.jsonPrimitive?.content)
        assertFalse(preset.containsKey("wanted"))
        assertFalse(preset.containsKey("latest_episode"))
        assertFalse(preset.containsKey("latest_episodes"))
    }

    @Test
    fun `preset round trip keeps picks and extras apart`() {
        val source = kotlinx.serialization.json.buildJsonObject {
            put("quality", JsonArray(listOf(JsonPrimitive(2160))))
            put("range", JsonArray(listOf(JsonPrimitive("DV"))))
            put("profile", "default")
            put("tvdb_id", "99")
        }
        val rebuilt = buildTrackingPreset(
            selection = source.toDownloadSelection(),
            advancedValues = source.toAdvancedValues(),
            extra = source.presetExtras(),
        )
        assertEquals(listOf("2160"), source.toDownloadSelection().quality)
        assertEquals(listOf("DV"), source.toDownloadSelection().range)
        assertEquals("default", rebuilt["profile"]?.jsonPrimitive?.content)
        assertEquals("99", rebuilt["tvdb_id"]?.jsonPrimitive?.content)
        assertFalse(rebuilt.containsKey("wanted"))
    }

    @Test
    fun `download from preset overrides wanted and identity`() {
        val preset = kotlinx.serialization.json.buildJsonObject {
            put("service", "old")
            put("title_id", "old")
            put("quality", JsonArray(listOf(JsonPrimitive(1080))))
            put("wanted", JsonArray(listOf(JsonPrimitive("S01E01"))))
        }
        val body = buildDownloadRequestFromPreset(preset, "ATV", "999", listOf("S02E05"), remote = "edge")
        assertEquals("ATV", body["service"]?.jsonPrimitive?.content)
        assertEquals("999", body["title_id"]?.jsonPrimitive?.content)
        assertEquals("edge", body["remote"]?.jsonPrimitive?.content)
        assertEquals(listOf("S02E05"), (body["wanted"] as JsonArray).map { it.jsonPrimitive.content })
        assertEquals(listOf(1080), (body["quality"] as JsonArray).map { it.jsonPrimitive.content.toInt() })
    }
}
