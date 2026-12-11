package kurumi.unshackle.domain.model

import kurumi.unshackle.core.common.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionsTest {
    @Test
    fun `coerce drops defaults and reshapes values`() {
        val fields = listOf(
            OptionField("video_only", FieldType.BOOL, "Video only"),
            OptionField("workers", FieldType.INT, "Workers"),
            OptionField("acodec", FieldType.CSV, "Audio codec"),
            OptionField("slow", FieldType.TEXT, "Slow"),
        )
        val values = OptionValues()
            .withFlag("video_only", true)
            .withText("workers", "4")
            .withText("acodec", "AAC, EC3")
            .withText("slow", "true")

        val result = coerceOptions(fields, values)
        assertEquals(true, result["video_only"]?.jsonPrimitive?.boolean)
        assertEquals(4, result["workers"]?.jsonPrimitive?.content?.toInt())
        assertEquals(
            listOf("AAC", "EC3"),
            (result["acodec"] as JsonArray).map { it.jsonPrimitive.content },
        )
        assertEquals(true, result["slow"]?.jsonPrimitive?.boolean)
    }

    @Test
    fun `coerce omits empty and invalid numbers`() {
        val fields = listOf(
            OptionField("tag", FieldType.TEXT, "Tag"),
            OptionField("workers", FieldType.INT, "Workers"),
            OptionField("no_subs", FieldType.BOOL, "No subs"),
        )
        val result = coerceOptions(fields, OptionValues().withText("workers", "nope"))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `service cli params map to fields`() {
        val params = listOf(
            CliParam(name = "region", kind = "option", opts = listOf("--region"), help = "Region"),
            CliParam(name = "is_movie", kind = "option", opts = listOf("--movie"), isFlag = true),
            CliParam(name = "dl", kind = "argument"),
            CliParam(name = "extras", kind = "option", multiple = true),
        )
        val fields = serviceFields(params)
        assertEquals(3, fields.size)
        assertEquals("region", fields[0].label)
        assertEquals(FieldType.BOOL, fields[1].type)
        assertEquals(FieldType.CSV, fields[2].type)
    }

    @Test
    fun `blank values prefill defaults`() {
        val fields = listOf(
            OptionField("best_available", FieldType.BOOL, "Best", defaultBool = true),
            OptionField("profile", FieldType.TEXT, "Profile", defaultValue = "default"),
        )
        val values = blankValues(fields)
        assertTrue(values.enabled("best_available"))
        assertEquals("default", values.textValue("profile"))
    }

    @Test
    fun `cached options round trip through json`() {
        val values = OptionValues(
            text = mapOf("workers" to "4", "output_dir" to "shows"),
            flags = setOf("skip_dl", "no_mux"),
        )
        val decoded = AppJson.decodeFromString<CachedOptions>(
            AppJson.encodeToString(values.toCached()),
        ).toValues()
        assertEquals(values, decoded)
    }

    @Test
    fun `cached values merge over defaults without dropping saved keys`() {
        val defaults = blankValues(ADVANCED_FIELDS)
        val cached = OptionValues(text = mapOf("workers" to "8"), flags = setOf("no_mux"))
        val merged = cached.mergedOver(defaults)

        assertEquals("8", merged.textValue("workers"))
        assertTrue(merged.enabled("no_mux"))
        defaults.text.forEach { (key, value) -> assertEquals(value, merged.textValue(key)) }
    }
}
