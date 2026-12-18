package com.nuvio.app.core.sync

import com.nuvio.app.core.network.NuvioApiClient
import com.nuvio.app.features.addons.AddonRow
import com.nuvio.app.features.calendar.CalendarRemoteSeries
import com.nuvio.app.features.collection.SupabaseCollectionBlob
import com.nuvio.app.features.home.SupabaseHomeCatalogSettingsBlob
import com.nuvio.app.features.membership.SupabaseProfileBackgroundCatalogItem
import com.nuvio.app.features.plugins.PluginRow
import com.nuvio.app.features.profiles.AvatarCatalogItem
import com.nuvio.app.features.profiles.MemberAvatarCatalogItem
import com.nuvio.app.features.profiles.NuvioProfile
import com.nuvio.app.features.profiles.PinVerifyResult
import com.nuvio.app.features.profiles.ProfileLockState
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
private data class ApiSettingsBlobDto(
    val settings: JsonObject = JsonObject(emptyMap()),
)

/**
 * Native `AccountSync` adapter backed by the Rust/Axum `nuvio-api` v1 REST endpoints.
 */
class NuvioApiAccountSync(
    private val apiClientRef: Lazy<NuvioApiClient>,
) : AccountSync {
    private val client get() = apiClientRef.value

    override suspend fun addons(profileId: Int): List<AddonRow> {
        val raw = client.getText("/v1/sync/profiles/$profileId/addons")
        return client.json.decodeFromString(ListSerializer(AddonRow.serializer()), raw)
    }

    override suspend fun plugins(profileId: Int): List<PluginRow> {
        val raw = client.getText("/v1/sync/profiles/$profileId/plugins")
        return client.json.decodeFromString(ListSerializer(PluginRow.serializer()), raw)
    }

    override suspend fun pushAddons(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 1)
        val addons = params["p_addons"] ?: JsonArray(emptyList())
        val body = buildJsonObject { put("addons", addons) }
        client.putJsonText("/v1/sync/profiles/$profileId/addons", body.toString())
    }

    override suspend fun pushPlugins(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 1)
        val plugins = params["p_plugins"] ?: JsonArray(emptyList())
        val body = buildJsonObject { put("plugins", plugins) }
        client.putJsonText("/v1/sync/profiles/$profileId/plugins", body.toString())
    }

    override suspend fun getAvatarCatalog(): List<AvatarCatalogItem> {
        val raw = client.getText("/v1/avatars/catalog", authenticated = false)
        return client.json.decodeFromString(ListSerializer(AvatarCatalogItem.serializer()), raw)
    }

    override suspend fun getMemberProfileAvatarCatalog(): List<MemberAvatarCatalogItem> = emptyList()

    override suspend fun getMemberProfileBackgroundCatalog(): List<SupabaseProfileBackgroundCatalogItem> = emptyList()

    override suspend fun pullProfiles(): List<NuvioProfile> {
        val raw = client.getText("/v1/profiles")
        return client.json.decodeFromString(ListSerializer(NuvioProfile.serializer()), raw)
    }

    override suspend fun pushProfiles(params: JsonObject) {
        val profiles = params["p_profiles"] ?: JsonArray(emptyList())
        val body = buildJsonObject { put("profiles", profiles) }
        client.putJsonText("/v1/profiles", body.toString())
    }

    override suspend fun deleteProfileData(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 0)
        if (profileId > 1) {
            client.deleteRequest("/v1/profiles/$profileId")
        }
    }

    override suspend fun verifyProfilePin(params: JsonObject): PinVerifyResult {
        val profileId = params.intField("p_profile_id", 1)
        val pin = params.stringField("p_pin").orEmpty()
        val body = buildJsonObject { put("pin", pin) }
        val raw = client.postJsonText("/v1/profiles/$profileId/pin/verify", body.toString())
        return client.json.decodeFromString(PinVerifyResult.serializer(), raw)
    }

    override suspend fun setProfilePin(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 1)
        val newPin = params.stringField("p_pin").orEmpty()
        val currentPin = params.stringField("p_current_pin")
        val body = buildJsonObject {
            put("new_pin", newPin)
            if (currentPin != null) put("current_pin", currentPin)
        }
        client.putJsonText("/v1/profiles/$profileId/pin", body.toString())
    }

    override suspend fun clearProfilePin(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 1)
        val currentPin = params.stringField("p_current_pin")
        val body = buildJsonObject {
            if (currentPin != null) put("current_pin", currentPin)
        }
        client.postJsonText("/v1/profiles/$profileId/pin/clear", body.toString())
    }

    override suspend fun clearProfilePinWithAccountPassword(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 1)
        val password = params.stringField("p_account_password").orEmpty()
        val body = buildJsonObject { put("account_password", password) }
        client.postJsonText("/v1/profiles/$profileId/pin/reset", body.toString())
    }

    override suspend fun pullProfileLocks(): List<ProfileLockState> =
        pullProfiles().map { profile ->
            ProfileLockState(
                profileIndex = profile.profileIndex,
                pinEnabled = profile.pinEnabled,
            )
        }

    override suspend fun pullProfileSettingsBlob(params: JsonObject): List<SettingsBlobResponse> {
        val profileId = params.intField("p_profile_id", 1)
        val platform = params.stringField("p_platform") ?: "desktop"
        val raw = client.getText("/v1/sync/profiles/$profileId/settings/${platform.encodeURLPathPart()}")
        val blob = client.json.decodeFromString(ApiSettingsBlobDto.serializer(), raw)
        return listOf(SettingsBlobResponse(profileId = profileId, settingsJson = blob.settings))
    }

    override suspend fun pushProfileSettingsBlob(params: JsonObject) {
        val profileId = params.intField("p_profile_id", 1)
        val platform = params.stringField("p_platform") ?: "desktop"
        val settings = params["p_settings_json"] ?: JsonObject(emptyMap())
        val body = buildJsonObject { put("settings", settings) }
        client.putJsonText(
            "/v1/sync/profiles/$profileId/settings/${platform.encodeURLPathPart()}",
            body.toString(),
        )
    }

    // Surfaces not yet migrated on self-hosted v1 stay safe no-ops rather than throwing.
    override suspend fun pullCalendarSeries(params: JsonObject): List<CalendarRemoteSeries> = emptyList()
    override suspend fun pushCalendarSeries(params: JsonObject) = Unit
    override suspend fun pullCollections(params: JsonObject): List<SupabaseCollectionBlob> = emptyList()
    override suspend fun pushCollections(params: JsonObject) = Unit
    override suspend fun pushHomeCatalogSettings(params: JsonObject) = Unit
    override suspend fun pullHomeCatalogSettings(params: JsonObject): List<SupabaseHomeCatalogSettingsBlob> = emptyList()
    override suspend fun pullMediaServers(params: JsonObject): List<SupabaseMediaServers> = emptyList()
    override suspend fun pushMediaServers(params: JsonObject) = Unit
    override suspend fun pushProviderCredentials(params: JsonObject) = Unit
    override suspend fun pullProviderCredentials(params: JsonObject): List<SupabaseProviderCredential> = emptyList()
    override suspend fun registerCurrentDevice(params: JsonObject) = Unit

    override suspend fun downloadAsset(bucket: String, path: String): ByteArray =
        client.getBytes("/v1/storage/${bucket.encodeURLPathPart()}/${path.trimStart('/')}", authenticated = false)

    override suspend fun avatarUrl(bucket: String, path: String): String =
        "${client.baseUrl}/v1/storage/${bucket.encodeURLPathPart()}/${path.trimStart('/')}"

    private fun JsonObject.intField(key: String, default: Int): Int =
        this[key]?.jsonPrimitive?.intOrNull ?: default

    private fun JsonObject.stringField(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull
}
