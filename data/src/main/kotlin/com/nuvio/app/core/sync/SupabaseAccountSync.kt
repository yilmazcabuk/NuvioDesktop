package com.nuvio.app.core.sync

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
import kotlinx.serialization.json.JsonObject
import com.nuvio.app.core.network.SupabaseProvider
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.days

class SupabaseAccountSync(
    private val supabaseProviderRef: Lazy<SupabaseProvider>,
) : AccountSync {
    private val client get() = supabaseProviderRef.value.client

    override suspend fun addons(profileId: Int): List<AddonRow> =
        client.postgrest
            .from("addons")
            .select {
                filter { eq("profile_id", profileId) }
                order("sort_order", Order.ASCENDING)
            }
            .decodeList<AddonRow>()

    override suspend fun plugins(profileId: Int): List<PluginRow> =
        client.postgrest
            .from("plugins")
            .select {
                filter { eq("profile_id", profileId) }
                order("sort_order", Order.ASCENDING)
            }
            .decodeList<PluginRow>()

    override suspend fun pushAddons(params: JsonObject) {
        client.postgrest.rpc("sync_push_addons", params)
    }

    override suspend fun pullCalendarSeries(params: JsonObject): List<CalendarRemoteSeries> =
        client.postgrest.rpc("sync_pull_calendar_series", params).decodeList<CalendarRemoteSeries>()

    override suspend fun pushCalendarSeries(params: JsonObject) {
        client.postgrest.rpc("sync_push_calendar_series", params)
    }

    override suspend fun pullCollections(params: JsonObject): List<SupabaseCollectionBlob> =
        client.postgrest.rpc("sync_pull_collections", params).decodeList<SupabaseCollectionBlob>()

    override suspend fun pushCollections(params: JsonObject) {
        client.postgrest.rpc("sync_push_collections", params)
    }

    override suspend fun pushHomeCatalogSettings(params: JsonObject) {
        client.postgrest.rpc("sync_push_home_catalog_settings", params)
    }

    override suspend fun pullHomeCatalogSettings(params: JsonObject): List<SupabaseHomeCatalogSettingsBlob> =
        client.postgrest.rpc("sync_pull_home_catalog_settings", params).decodeList<SupabaseHomeCatalogSettingsBlob>()

    override suspend fun pushPlugins(params: JsonObject) {
        client.postgrest.rpc("sync_push_plugins", params)
    }

    override suspend fun getAvatarCatalog(): List<AvatarCatalogItem> =
        client.postgrest.rpc("get_avatar_catalog").decodeList<AvatarCatalogItem>()

    override suspend fun getMemberProfileAvatarCatalog(): List<MemberAvatarCatalogItem> =
        client.postgrest.rpc("get_member_profile_avatar_catalog").decodeList<MemberAvatarCatalogItem>()

    override suspend fun getMemberProfileBackgroundCatalog(): List<SupabaseProfileBackgroundCatalogItem> =
        client.postgrest.rpc("get_member_profile_background_catalog").decodeList<SupabaseProfileBackgroundCatalogItem>()

    override suspend fun pullProfiles(): List<NuvioProfile> =
        client.postgrest.rpc("sync_pull_profiles").decodeList<NuvioProfile>()

    override suspend fun pushProfiles(params: JsonObject) {
        client.postgrest.rpc("sync_push_profiles", params)
    }

    override suspend fun deleteProfileData(params: JsonObject) {
        client.postgrest.rpc("sync_delete_profile_data", params)
    }

    override suspend fun verifyProfilePin(params: JsonObject): PinVerifyResult =
        client.postgrest.rpc("verify_profile_pin", params).decodeSingle<PinVerifyResult>()

    override suspend fun setProfilePin(params: JsonObject) {
        client.postgrest.rpc("set_profile_pin", params)
    }

    override suspend fun clearProfilePin(params: JsonObject) {
        client.postgrest.rpc("clear_profile_pin", params)
    }

    override suspend fun clearProfilePinWithAccountPassword(params: JsonObject) {
        client.postgrest.rpc("clear_profile_pin_with_account_password", params)
    }

    override suspend fun pullProfileLocks(): List<ProfileLockState> =
        client.postgrest.rpc("sync_pull_profile_locks").decodeList<ProfileLockState>()

    override suspend fun pullMediaServers(params: JsonObject): List<SupabaseMediaServers> =
        client.postgrest.rpc("sync_pull_media_servers", params).decodeList<SupabaseMediaServers>()

    override suspend fun pushMediaServers(params: JsonObject) {
        client.postgrest.rpc("sync_push_media_servers", params)
    }

    override suspend fun pullProfileSettingsBlob(params: JsonObject): List<SettingsBlobResponse> =
        client.postgrest.rpc("sync_pull_profile_settings_blob", params).decodeList<SettingsBlobResponse>()

    override suspend fun pushProfileSettingsBlob(params: JsonObject) {
        client.postgrest.rpc("sync_push_profile_settings_blob", params)
    }

    override suspend fun pushProviderCredentials(params: JsonObject) {
        client.postgrest.rpc("sync_push_provider_credentials", params)
    }

    override suspend fun pullProviderCredentials(params: JsonObject): List<SupabaseProviderCredential> =
        client.postgrest.rpc("sync_pull_provider_credentials", params).decodeList<SupabaseProviderCredential>()

    override suspend fun registerCurrentDevice(params: JsonObject) {
        client.postgrest.rpc("register_current_device", params)
    }

    override suspend fun downloadAsset(bucket: String, path: String): ByteArray =
        client.storage[bucket].downloadAuthenticated(path)

    override suspend fun avatarUrl(bucket: String, path: String): String =
        client.storage[bucket].createSignedUrl(path, 1.days)
}
