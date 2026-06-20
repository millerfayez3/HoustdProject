package com.houstd.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MessageResponse(
    val status: Boolean? = null,
    val message: String? = null,
)

data class ApiListEnvelope<T>(
    val status: Boolean? = null,
    val message: String? = null,
    val data: T? = null,
)

data class ApiObjectEnvelope<T>(
    val status: Boolean? = null,
    val message: String? = null,
    val data: T? = null,
)

data class UnitDetailEnvelope(
    val status: Boolean? = null,
    val message: String? = null,
    val data: UnitDto? = null,
)

data class BookingCreateEnvelope(
    val status: Boolean? = null,
    val message: String? = null,
    val data: BookingDto? = null,
)

data class BookingUpdateEnvelope(
    val status: Boolean? = null,
    val message: String? = null,
    val data: BookingDto? = null,
)

data class LoginResponse(
    val status: Boolean? = null,
    val message: String? = null,
    val token: String? = null,
    val user: UserDto? = null,
)

data class UpdateProfileResponse(
    val status: Boolean? = null,
    val message: String? = null,
    val user: UserDto? = null,
)

data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String? = null,
    val role: String,
    val gender: String? = null,
    val status: String? = null,
    val photo: String? = null,
    val signature: String? = null,
    @SerializedName("id_front") val idFront: String? = null,
    @SerializedName("id_back") val idBack: String? = null,
)

data class RegisterBody(
    val role: String,
    val name: String,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String,
    val gender: String,
    val phone: String,
)

data class LoginBody(
    val email: String,
    val password: String,
)

data class VerifyOtpBody(
    val email: String,
    val otp: String,
)

data class ReviewBody(
    val rating: Int,
    val comment: String? = null,
)

data class ReviewUserDto(
    val id: Int,
    val name: String,
    val email: String? = null,
)

data class ReviewDto(
    val id: Int,
    @SerializedName("unit_id") val unitId: Int? = null,
    @SerializedName("user_id") val userId: Int? = null,
    val rating: Int,
    val comment: String? = null,
    val user: ReviewUserDto? = null,
)

data class UserStatusBody(
    val status: String,
)

data class UserVerificationDto(
    val id: Int,
    @SerializedName("user_id") val userId: Int,
    val type: String,
    @SerializedName("photo_path") val photoPath: String,
    val status: String,
    val user: UserDto? = null,
)

data class UpdateUserVerificationBody(
    val status: String,
)

data class NotificationDto(
    val id: Int,
    @SerializedName("user_id") val userId: Int,
    val title: String? = null,
    val message: String? = null,
    val type: String? = null,
    val data: Any? = null,
    @SerializedName("is_read") val isRead: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
)

data class OcrEnvelope(
    val status: Boolean? = null,
    val text: String? = null,
    val message: String? = null,
)

data class UnitDto(
    val id: Int,
    @SerializedName("ownerId") val ownerId: String? = null,
    @SerializedName("ownerName") val ownerName: String? = null,
    @SerializedName("ownerSignature") val ownerSignature: String? = null,
    val type: String? = null,
    val title: String,
    val address: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("price_per_month") val pricePerMonth: Double? = null,
    @SerializedName("price_per_term") val pricePerTerm: Double? = null,
    val beds: Int? = null,
    @SerializedName("bathrooms_count") val bathroomsCount: Int? = null,
    @SerializedName("allowed_gender") val allowedGender: String? = null,
    @SerializedName("imageUrl") val imageUrl: String? = null,
    val images: List<String>? = null,
    val utilities: List<String>? = null,
    val description: String? = null,
    @SerializedName("terms_conditions") val termsConditions: String? = null,
    val status: String? = null,
    @SerializedName("createdAt") val createdAt: Long? = null,
    val rating: Float? = null,
    val comment: String? = null,
    val rooms: List<RoomDto>? = null,
    @SerializedName("is_favorite") val isFavorite: Boolean? = null,
    val reviews: List<ReviewDto>? = null,
    @SerializedName("delete_requested") val deleteRequested: Boolean? = null,
)

data class UnitWriteBody(
    val type: String,
    val city: String,
    val area: String,
    val street: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("building_no") val buildingNo: String,
    val floor: Int,
    @SerializedName("unit_no") val unitNo: String,
    @SerializedName("rooms_count") val roomsCount: Int,
    @SerializedName("bathrooms_count") val bathroomsCount: Int,
    val description: String,
    @SerializedName("allowed_gender") val allowedGender: String,
    @SerializedName("terms_conditions") val termsConditions: String? = null,
    @SerializedName("price_per_month") val pricePerMonth: Double,
    @SerializedName("price_per_term") val pricePerTerm: Double,
    val rooms: List<RoomWizardDto>? = null,
    @SerializedName("utility_ids") val utilityIds: List<Int>? = null,
)

data class RoomWizardDto(
    @SerializedName("beds_count") val bedsCount: Int,
    @SerializedName("AC") val hasAc: Boolean,
)

data class CityDto(
    val id: Int,
    val name: String
)

data class UtilityDto(
    val id: Int,
    val name: String,
    val icon: String? = null
)

data class GeneralListEnvelope<T>(
    val status: Boolean? = null,
    val message: String? = null,
    val data: List<T>? = null
)

data class RoomDto(
    val id: Int,
    @SerializedName("room_number") val roomNumber: Int,
    @SerializedName("AC") val hasAc: Boolean = false,
    val beds: List<BedDto>? = null,
)

data class BedDto(
    val id: Int,
    @SerializedName("bed_number") val bedNumber: Int,
    val price: Double? = null,
    val status: String? = null,
)

data class RoomWriteBody(
    @SerializedName("room_number") val roomNumber: Int,
    @SerializedName("beds_count") val bedsCount: Int,
    @SerializedName("AC") val hasAc: Boolean = false,
    val beds: List<BedWriteBody>,
)

data class OcrResponseEnvelope(
    val status: Boolean? = null,
    val message: String? = null,
    val data: OcrResponseDto? = null
)

data class OcrResponseDto(
    @SerializedName("has_egp") val hasEgp: Boolean,
    @SerializedName("has_success_phrase") val hasSuccessPhrase: Boolean,
    @SerializedName("has_id_front_phrase") val hasIdFrontPhrase: Boolean,
    @SerializedName("has_id_back_phrase") val hasIdBackPhrase: Boolean,
    @SerializedName("found_phone") val foundPhone: String? = null
)

// Chat
data class ChatThreadListEnvelope(
    val status: Boolean? = null,
    val data: List<ChatThreadDto>? = null
)

data class ChatMessageListEnvelope(
    val status: Boolean? = null,
    val data: List<ChatMessageDto>? = null
)

data class ChatThreadDto(
    val id: Int,
    val type: String,
    @SerializedName("peer_id") val peerId: Int?,
    @SerializedName("peer_name") val peerName: String,
    @SerializedName("peer_role") val peerRole: String,
    @SerializedName("updated_at") val updatedAt: Long
)

data class ChatMessageDto(
    val id: Int,
    @SerializedName("sender_id") val senderId: Int?,  // null means bot
    val text: String,
    @SerializedName("is_read") val isRead: Boolean,
    val timestamp: String
)

data class ChatSendMessageBody(
    val text: String
)

data class ChatSendMessageEnvelope(
    val status: Boolean? = null,
    val message: String? = null,
    val data: ChatMessageDto? = null,
    @SerializedName("bot_reply") val botReply: ChatMessageDto? = null,
    val action: String? = null,
    @SerializedName("new_thread_id") val newThreadId: Int? = null
)

data class ChatThreadIdEnvelope(
    val status: Boolean? = null,
    val data: Map<String, Int>? = null
)

data class UnreadCountEnvelope(
    val status: Boolean? = null,
    val data: Map<String, Int>? = null
)

data class BedWriteBody(
    @SerializedName("bed_number") val bedNumber: Int,
    val price: Double,
)

data class CreateBookingBody(
    @SerializedName("unit_id") val unitId: Int,
    @SerializedName("room_id") val roomId: Int,
    @SerializedName("bed_id") val bedId: Int,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    val agreement: Boolean = true,
    @SerializedName("ocr_verified") val ocrVerified: Boolean = true,
)

data class BookingStatusBody(
    val status: String,
)

data class BookingPaymentBody(
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("transaction_id") val transactionId: String? = null,
    @SerializedName("ocr_verified") val ocrVerified: Boolean = true,
)

data class BookingPaymentDto(
    val id: Int,
    val amount: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    val status: String,
    @SerializedName("transaction_id") val transactionId: String? = null
)

data class BookingDto(
    val id: Int,
    val status: String? = null,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null,
    @SerializedName("total_price") val totalPrice: Double? = null,
    val agreement: Boolean? = null,
    val user: BookingUserDto? = null,
    val unit: BookingUnitDto? = null,
    val room: BookingRoomDto? = null,
    val bed: BookingBedDto? = null,
    val payment: BookingPaymentDto? = null,
)

data class BookingUserDto(
    val id: Int,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null,
)

data class BookingUnitDto(
    val id: Int,
    @SerializedName("owner_id") val ownerId: Int? = null,
    @SerializedName("owner_name") val ownerName: String? = null,
    val area: String? = null,
    val street: String? = null,
    @SerializedName("building_no") val buildingNo: Int? = null,
    val floor: Int? = null,
    @SerializedName("unit_no") val unitNo: String? = null,
    @SerializedName("main_photo") val mainPhoto: String? = null,
    val type: String? = null,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class BookingRoomDto(
    val id: Int,
    @SerializedName("room_number") val roomNumber: Int? = null,
)

data class BookingBedDto(
    val id: Int,
    @SerializedName("bed_number") val bedNumber: Int? = null,
    val price: Double? = null,
)

data class StatsDto(
    @SerializedName("users") val users: Int? = null,
    val owners: Int? = null,
    val students: Int? = null,
    @SerializedName("units_total") val unitsTotal: Int? = null,
    @SerializedName("units_pending") val unitsPending: Int? = null,
    @SerializedName("units_approved") val unitsApproved: Int? = null,
    @SerializedName("bookings_total") val bookingsTotal: Int? = null,
    @SerializedName("bookings_pending") val bookingsPending: Int? = null,
    @SerializedName("bookings_approved") val bookingsApproved: Int? = null,
)

data class OwnerStatsDto(
    @SerializedName("units_total") val unitsTotal: Int? = null,
    @SerializedName("units_pending") val unitsPending: Int? = null,
    @SerializedName("units_approved") val unitsApproved: Int? = null,
    @SerializedName("bookings_total") val bookingsTotal: Int? = null,
    @SerializedName("bookings_pending") val bookingsPending: Int? = null,
    @SerializedName("bookings_approved") val bookingsApproved: Int? = null,
    @SerializedName("total_beds") val totalBeds: Int? = null,
    @SerializedName("available_beds") val availableBeds: Int? = null,
    @SerializedName("booked_beds") val bookedBeds: Int? = null,
    val totalViews: Int? = null,
    @SerializedName("weekly_views") val weeklyViews: List<Int>? = null,
    @SerializedName("reviews_total") val reviewsTotal: Int? = null,
)

data class StudentStatsDto(
    @SerializedName("bookings_total") val bookingsTotal: Int? = null,
    @SerializedName("reviews_total") val reviewsTotal: Int? = null,
)

data class StatsEnvelope(
    val status: Boolean? = null,
    val data: StatsDto? = null,
)

data class OwnerStatsEnvelope(
    val status: Boolean? = null,
    val data: OwnerStatsDto? = null,
)

data class StudentStatsEnvelope(
    val status: Boolean? = null,
    val data: StudentStatsDto? = null,
)
