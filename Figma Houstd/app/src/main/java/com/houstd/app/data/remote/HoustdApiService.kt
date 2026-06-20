package com.houstd.app.data.remote

import com.houstd.app.data.remote.dto.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface HoustdApiService {

    @POST("register")
    suspend fun register(@Body body: RegisterBody): Response<MessageResponse>

    @Multipart
    @POST("register")
    suspend fun registerMultipart(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part signature: MultipartBody.Part?,
        @Part idFront: MultipartBody.Part? = null,
        @Part idBack: MultipartBody.Part? = null
    ): Response<MessageResponse>

    @POST("login")
    suspend fun login(@Body body: LoginBody): Response<LoginResponse>

    @POST("verifyOtp")
    suspend fun verifyOtp(@Body body: VerifyOtpBody): Response<LoginResponse>

    @Multipart
    @POST("ocr")
    suspend fun scanOcr(
        @Part image: MultipartBody.Part,
        @Part("lang") lang: RequestBody? = null,
    ): Response<OcrEnvelope>

    @Multipart
    @POST("verifications")
    suspend fun submitVerification(
        @Part("type") type: RequestBody,
        @Part photo: MultipartBody.Part,
    ): Response<ApiObjectEnvelope<UserVerificationDto>>

    @GET("verifications")
    suspend fun myVerifications(): Response<ApiListEnvelope<List<UserVerificationDto>>>

    @POST("student/logout")
    suspend fun studentLogout(): Response<MessageResponse>

    @POST("owner/logout")
    suspend fun ownerLogout(): Response<MessageResponse>

    @POST("admin/logout")
    suspend fun adminLogout(): Response<MessageResponse>

    @GET("student/apartments")
    suspend fun studentApartments(): Response<ApiListEnvelope<List<UnitDto>>>

    @POST("student/apartments/ai-search")
    suspend fun studentAiSearch(@Body body: Map<String, String>): Response<ApiListEnvelope<List<UnitDto>>>

    @GET("student/stats")
    suspend fun studentStats(): Response<StudentStatsEnvelope>

    @GET("student/apartments/{id}")
    suspend fun studentApartment(@Path("id") id: Int): Response<UnitDetailEnvelope>

    @GET("student/bookings")
    suspend fun studentBookings(): Response<ApiListEnvelope<List<BookingDto>>>

    @POST("student/book")
    suspend fun createBooking(@Body body: CreateBookingBody): Response<BookingCreateEnvelope>

    @Multipart
    @POST("student/book")
    suspend fun createBookingMultipart(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part signature: MultipartBody.Part? = null,
        @Part idFront: MultipartBody.Part? = null,
        @Part idBack: MultipartBody.Part? = null,
    ): Response<BookingCreateEnvelope>

    @DELETE("student/book/{id}")
    suspend fun cancelStudentBooking(@Path("id") id: Int): Response<MessageResponse>

    @POST("student/rate/{unit}")
    suspend fun rateStudentUnit(
        @Path("unit") unitId: Int,
        @Body body: ReviewBody,
    ): Response<ApiObjectEnvelope<ReviewDto>>

    @POST("student/bookings/{booking}/pay")
    suspend fun payStudentBooking(
        @Path("booking") bookingId: Int,
        @Body body: BookingPaymentBody,
    ): Response<BookingUpdateEnvelope>

    @GET("student/favorites")
    suspend fun getFavorites(): Response<ApiListEnvelope<List<UnitDto>>>

    @POST("student/favorites/{unit}")
    suspend fun toggleFavorite(@Path("unit") unitId: Int): Response<MessageResponse>

    // Chat Endpoints
    @GET("chat/threads")
    suspend fun getChatThreads(): Response<ChatThreadListEnvelope>

    @GET("chat/threads/{id}/messages")
    suspend fun getChatMessages(@Path("id") threadId: Int): Response<ChatMessageListEnvelope>

    @POST("chat/threads/{id}/message")
    suspend fun sendChatMessage(@Path("id") threadId: Int, @Body body: ChatSendMessageBody): Response<ChatSendMessageEnvelope>

    @POST("chat/bot")
    suspend fun startBotChat(): Response<ChatThreadIdEnvelope>

    @POST("chat/direct")
    suspend fun startDirectChat(@Body body: Map<String, Int>): Response<ChatThreadIdEnvelope>

    @GET("chat/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountEnvelope>

    @GET("owner/stats")
    suspend fun ownerStats(): Response<OwnerStatsEnvelope>

    @GET("owner/units")
    suspend fun ownerUnits(): Response<ApiListEnvelope<List<UnitDto>>>

    @GET("owner/units/{id}")
    suspend fun ownerUnit(@Path("id") id: Int): Response<UnitDetailEnvelope>

    @POST("owner/units")
    suspend fun createOwnerUnit(@Body body: UnitWriteBody): Response<ApiObjectEnvelope<UnitDto>>

    @Multipart
    @POST("owner/units")
    suspend fun createOwnerUnitMultipart(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photos: List<MultipartBody.Part>,
    ): Response<ApiObjectEnvelope<UnitDto>>

    @PATCH("owner/units/{id}")
    suspend fun updateOwnerUnit(
        @Path("id") id: Int,
        @Body body: UnitWriteBody,
    ): Response<ApiObjectEnvelope<UnitDto>>

    @Multipart
    @PATCH("owner/units/{id}")
    suspend fun updateOwnerUnitMultipart(
        @Path("id") id: Int,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photos: List<MultipartBody.Part>,
    ): Response<ApiObjectEnvelope<UnitDto>>

    @POST("owner/units/{unit}/rooms")
    suspend fun createOwnerRoom(
        @Path("unit") unitId: Int,
        @Body body: RoomWriteBody,
    ): Response<ApiObjectEnvelope<RoomDto>>

    @PATCH("owner/rooms/{room}")
    suspend fun updateOwnerRoom(
        @Path("room") roomId: Int,
        @Body body: RoomWriteBody,
    ): Response<ApiObjectEnvelope<RoomDto>>

    @DELETE("owner/rooms/{room}")
    suspend fun deleteOwnerRoom(
        @Path("room") roomId: Int,
    ): Response<MessageResponse>

    @DELETE("owner/units/{id}")
    suspend fun deleteOwnerUnit(
        @Path("id") unitId: Int,
    ): Response<MessageResponse>

    @GET("owner/requests")
    suspend fun ownerRequests(): Response<ApiListEnvelope<List<BookingDto>>>

    @PATCH("owner/requests/{id}")
    suspend fun ownerUpdateBooking(
        @Path("id") id: Int,
        @Body body: BookingStatusBody,
    ): Response<BookingUpdateEnvelope>

    @GET("admin/stats")
    suspend fun adminStats(): Response<StatsEnvelope>

    @GET("admin/users")
    suspend fun adminUsers(): Response<ApiListEnvelope<List<UserDto>>>

    @PATCH("admin/users/{id}/status")
    suspend fun adminUpdateUserStatus(
        @Path("id") userId: Int,
        @Body body: UserStatusBody,
    ): Response<ApiObjectEnvelope<UserDto>>

    @DELETE("admin/users/{id}")
    suspend fun adminDeleteUser(
        @Path("id") userId: Int,
    ): Response<MessageResponse>

    @GET("admin/units")
    suspend fun adminUnits(@Query("status") status: String? = null): Response<ApiListEnvelope<List<UnitDto>>>

    @GET("admin/units/{id}")
    suspend fun adminApartment(@Path("id") id: Int): Response<ApiObjectEnvelope<UnitDto>>

    @PATCH("admin/units/{id}/status")
    suspend fun adminUpdateUnitStatus(
        @Path("id") id: Int,
        @Body body: BookingStatusBody,
    ): Response<ApiObjectEnvelope<UnitDto>>

    @DELETE("admin/units/{id}")
    suspend fun adminDeleteUnit(
        @Path("id") unitId: Int,
    ): Response<MessageResponse>

    @GET("admin/deletion-requests")
    suspend fun adminDeletionRequests(): Response<ApiListEnvelope<List<UnitDto>>>

    @PATCH("admin/units/{id}/delete-request")
    suspend fun adminUpdateDeletionRequest(
        @Path("id") id: Int,
        @Body body: BookingStatusBody,
    ): Response<ApiObjectEnvelope<UnitDto>>

    @GET("admin/verifications")
    suspend fun adminVerifications(): Response<ApiListEnvelope<List<UserVerificationDto>>>

    @PATCH("admin/verifications/{id}")
    suspend fun adminUpdateVerification(
        @Path("id") verificationId: Int,
        @Body body: UpdateUserVerificationBody,
    ): Response<ApiObjectEnvelope<UserVerificationDto>>

    @GET("admin/bookings")
    suspend fun adminBookings(): Response<ApiListEnvelope<List<BookingDto>>>

    @PATCH("admin/bookings/{id}/status")
    suspend fun adminUpdateBooking(
        @Path("id") id: Int,
        @Body body: BookingStatusBody,
    ): Response<BookingUpdateEnvelope>

    @GET("notifications")
    suspend fun notifications(): Response<ApiListEnvelope<List<NotificationDto>>>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") notificationId: Int,
    ): Response<MessageResponse>

    @PATCH("notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<MessageResponse>

    @DELETE("notifications/{id}")
    suspend fun deleteNotification(
        @Path("id") notificationId: Int,
    ): Response<MessageResponse>

    @POST("student/preferences")
    suspend fun updatePreferences(@Body body: Map<String, @JvmSuppressWildcards List<String>>): Response<MessageResponse>

    @POST("forgot-password")
    suspend fun forgotPassword(@Body body: Map<String, String>): Response<MessageResponse>

    @POST("reset-password")
    suspend fun resetPassword(@Body body: Map<String, String>): Response<MessageResponse>

    @POST("profile")
    suspend fun updateProfile(@Body body: Map<String, String>): Response<UpdateProfileResponse>

    @Multipart
    @POST("profile")
    suspend fun updateProfileMultipart(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photo: MultipartBody.Part? = null
    ): Response<UpdateProfileResponse>

    @POST("profile/password")
    suspend fun changePassword(@Body body: Map<String, String>): Response<MessageResponse>
}
