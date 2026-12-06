package com.mailventure.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Lenient JSON used for both Supabase and our own payloads. */
val MailventureJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
    isLenient = true
}

@Serializable
data class AuthUserDto(
    val id: String,
    val email: String? = null,
)

@Serializable
data class AuthSessionDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long = 3600,
    val user: AuthUserDto,
)

@Serializable
data class ProfileDto(
    val id: String? = null,
    val handle: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
data class LetterDto(
    val id: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("recipient_id") val recipientId: String,
    @SerialName("origin_city_id") val originCityId: String,
    @SerialName("destination_city_id") val destinationCityId: String,
    val transport: String,
    val personality: String,
    @SerialName("adventure_level") val adventureLevel: String,
    @SerialName("journey_start") val journeyStart: String,
    @SerialName("journey_end") val journeyEnd: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("is_read") val isRead: Boolean = false,
    val sender: ProfileDto? = null,
    val recipient: ProfileDto? = null,
)

@Serializable
data class LetterContentDto(
    @SerialName("letter_id") val letterId: String,
    val message: String,
)

@Serializable
data class JourneyEventDto(
    @SerialName("letter_id") val letterId: String,
    @SerialName("event_key") val eventKey: String,
    val sequence: Int,
    @SerialName("event_type") val eventType: String,
    val title: String,
    val narrative: String,
    @SerialName("place_name") val placeName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val progress: Double,
    @SerialName("event_at") val eventAt: String,
)

/** The compact payload sent to sync_journey_events(). */
@Serializable
data class JourneyEventPayload(
    @SerialName("event_key") val eventKey: String,
    val sequence: Int,
    @SerialName("event_type") val eventType: String,
    val title: String,
    val narrative: String,
    @SerialName("place_name") val placeName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val progress: Double,
)
