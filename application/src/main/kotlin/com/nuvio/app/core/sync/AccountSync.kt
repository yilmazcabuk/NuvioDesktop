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

interface AccountSync {
    suspend fun addons(profileId: Int): List<AddonRow>
    suspend fun plugins(profileId: Int): List<PluginRow>
    suspend fun pushAddons(params: JsonObject)
    suspend fun pullCalendarSeries(params: JsonObject): List<CalendarRemoteSeries>
    suspend fun pushCalendarSeries(params: JsonObject)
    suspend fun pullCollections(params: JsonObject): List<SupabaseCollectionBlob>
    suspend fun pushCollections(params: JsonObject)
    suspend fun pushHomeCatalogSettings(params: JsonObject)
    suspend fun pullHomeCatalogSettings(params: JsonObject): List<SupabaseHomeCatalogSettingsBlob>
    suspend fun pushPlugins(params: JsonObject)
    suspend fun getAvatarCatalog(): List<AvatarCatalogItem>
    suspend fun getMemberProfileAvatarCatalog(): List<MemberAvatarCatalogItem>
    suspend fun getMemberProfileBackgroundCatalog(): List<SupabaseProfileBackgroundCatalogItem>
    suspend fun pullProfiles(): List<NuvioProfile>
    suspend fun pushProfiles(params: JsonObject)
    suspend fun deleteProfileData(params: JsonObject)
    suspend fun verifyProfilePin(params: JsonObject): PinVerifyResult
    suspend fun setProfilePin(params: JsonObject)
    suspend fun clearProfilePin(params: JsonObject)
    suspend fun clearProfilePinWithAccountPassword(params: JsonObject)
    suspend fun pullProfileLocks(): List<ProfileLockState>
    suspend fun pullMediaServers(params: JsonObject): List<SupabaseMediaServers>
    suspend fun pushMediaServers(params: JsonObject)
    suspend fun pullProfileSettingsBlob(params: JsonObject): List<SettingsBlobResponse>
    suspend fun pushProfileSettingsBlob(params: JsonObject)
    suspend fun pushProviderCredentials(params: JsonObject)
    suspend fun pullProviderCredentials(params: JsonObject): List<SupabaseProviderCredential>
    suspend fun registerCurrentDevice(params: JsonObject)
    suspend fun downloadAsset(bucket: String, path: String): ByteArray
    suspend fun avatarUrl(bucket: String, path: String): String
}

val accountSync: AccountSync get() = com.nuvio.app.adapters.remote.accounts
