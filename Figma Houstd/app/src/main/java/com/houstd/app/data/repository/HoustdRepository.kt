package com.houstd.app.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.houstd.app.data.model.BookingRequest
import com.houstd.app.data.model.Property
import com.houstd.app.data.model.RequestStatus
import com.houstd.app.data.model.User
import com.houstd.app.data.model.UserRole
import com.houstd.app.data.remote.ApiClient
import com.houstd.app.data.remote.dto.BookingDto
import com.houstd.app.data.remote.dto.BookingPaymentBody
import com.houstd.app.data.remote.dto.BookingStatusBody
import com.houstd.app.data.remote.dto.CreateBookingBody
import com.houstd.app.data.remote.dto.LoginBody
import com.houstd.app.data.remote.dto.LoginResponse
import com.houstd.app.data.remote.dto.NotificationDto
import com.houstd.app.data.remote.dto.OcrEnvelope
import com.houstd.app.data.remote.dto.ReviewBody
import com.houstd.app.data.remote.dto.ReviewDto
import com.houstd.app.data.remote.dto.RegisterBody
import com.houstd.app.data.remote.dto.BedWriteBody
import com.houstd.app.data.remote.dto.RoomWriteBody
import com.houstd.app.data.remote.dto.UnitDto
import com.houstd.app.data.remote.dto.UnitWriteBody
import com.houstd.app.data.remote.dto.UserDto
import com.houstd.app.data.remote.dto.UserStatusBody
import com.houstd.app.data.remote.dto.UserVerificationDto
import com.houstd.app.data.remote.dto.UpdateUserVerificationBody
import com.houstd.app.data.remote.dto.VerifyOtpBody
import com.houstd.app.ui.auth.PreferencesFormActivity
import com.houstd.app.util.PrefsManager
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.Response
import java.io.File

object HoustdRepository {

    private val api get() = ApiClient.api

    private val bookingCache = mutableMapOf<String, BookingRequest>()

    private var lastStudentUnitDetail: UnitDto? = null

    fun lastLoadedStudentUnit(): UnitDto? = lastStudentUnitDetail

    fun persistSession(context: Context, body: LoginResponse) {
        val u = body.user ?: return
        PrefsManager.setAuthToken(context, body.token)
        PrefsManager.setLoggedIn(context, true)
        PrefsManager.setUserName(context, u.name)
        PrefsManager.setUserEmail(context, u.email)
        PrefsManager.setUserPhone(context, u.phone.orEmpty())
        PrefsManager.setUserId(context, u.id)
        PrefsManager.setUserRole(
            context,
            when (u.role) {
                "user" -> "student"
                else -> u.role
            },
        )
        PrefsManager.setUserGender(context, u.gender ?: "male")
        PrefsManager.setUserSignature(context, u.signature ?: "")
        PrefsManager.setUserIdFront(context, u.idFront ?: "")
        PrefsManager.setUserIdBack(context, u.idBack ?: "")
    }

    suspend fun login(context: Context, email: String, password: String): Result<UserDto> =
        withContext(Dispatchers.IO) {
            val r = api.login(LoginBody(email.trim(), password))
            if (r.isSuccessful) {
                val body = r.body()
                if (!body?.token.isNullOrBlank() && body?.user != null) {
                    persistSession(context, body)
                    return@withContext Result.success(body.user!!)
                }
            }
            Result.failure(Exception(parseError(r)))
        }

    suspend fun register(
        context: Context,
        role: UserRole,
        name: String,
        email: String,
        phone: String,
        password: String,
        gender: String,
        signatureUri: String? = null,
        idFrontUri: String? = null,
        idBackUri: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (role == UserRole.ADMIN) {
            return@withContext Result.failure(IllegalStateException("Admin accounts cannot be registered from the app."))
        }
        
        val signaturePart = signatureUri?.let { uriString ->
            uriString.toMultipartPart(context, "signature", "signature")
        }
        val idFrontPart = idFrontUri?.let { uriString ->
            uriString.toMultipartPart(context, "id_front", "id_front")
        }
        val idBackPart = idBackUri?.let { uriString ->
            uriString.toMultipartPart(context, "id_back", "id_back")
        }

        val apiRole = if (role == UserRole.OWNER) "owner" else "user"
        
        val r = if (signaturePart != null || idFrontPart != null || idBackPart != null) {
            val fields = mapOf(
                "role" to apiRole.toRequestBody("text/plain".toMediaType()),
                "name" to name.trim().toRequestBody("text/plain".toMediaType()),
                "email" to email.trim().toRequestBody("text/plain".toMediaType()),
                "password" to password.toRequestBody("text/plain".toMediaType()),
                "password_confirmation" to password.toRequestBody("text/plain".toMediaType()),
                "gender" to gender.toRequestBody("text/plain".toMediaType()),
                "phone" to phone.trim().toRequestBody("text/plain".toMediaType()),
            )
            api.registerMultipart(fields, signaturePart, idFrontPart, idBackPart)
        } else {
            val body = RegisterBody(
                role = apiRole,
                name = name.trim(),
                email = email.trim(),
                password = password,
                passwordConfirmation = password,
                gender = gender,
                phone = phone.trim(),
            )
            api.register(body)
        }
        
        if (r.isSuccessful) {
            Result.success(Unit)
        } else {
            val errorBody = r.errorBody()?.string()

            Log.e("API_ERROR", """
        Code: ${r.code()}
        Message: ${r.message()}
        Error Body: $errorBody
    """.trimIndent())

            Result.failure(
                Exception(
                    when (r.code()) {
                        404 -> "API endpoint not found"
                        401 -> "Unauthorized"
                        422 -> "Validation error"
                        500 -> "Server error"
                        else -> parseError(errorBody)
                    }
                )
            )
        }
    }

    private fun parseError(errorBody: String?): String {
        if (errorBody.isNullOrBlank()) {
            return "Unknown error"
        }

        return try {
            val json = JSONObject(errorBody)

            when {
                json.has("message") ->
                    json.getString("message")

                json.has("error") ->
                    json.getString("error")

                else ->
                    errorBody.take(150)
            }
        } catch (e: Exception) {
            // لو HTML زي <!DOCTYPE html>
            Log.e("RAW_ERROR", errorBody)

            "Server returned HTML instead of JSON"
        }
    }

    suspend fun verifyOtp(context: Context, email: String, otp: String): Result<UserDto> =
        withContext(Dispatchers.IO) {
            val r = api.verifyOtp(VerifyOtpBody(email.trim(), otp.trim()))
            if (r.isSuccessful) {
                val body = r.body()
                if (!body?.token.isNullOrBlank() && body?.user != null) {
                    persistSession(context, body)
                    return@withContext Result.success(body.user!!)
                }
            }
            Result.failure(Exception(parseError(r)))
        }

    suspend fun logout(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            when (PrefsManager.getUserRole(context)) {
                "owner" -> api.ownerLogout()
                "admin" -> api.adminLogout()
                else -> api.studentLogout()
            }
        }
        PrefsManager.logout(context)
    }

    suspend fun loadStudentUnits(): Result<List<Property>> = withContext(Dispatchers.IO) {
        val r = api.studentApartments()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val list = r.body()?.data ?: emptyList()
        Result.success(list.map { it.toProperty() })
    }

    suspend fun loadStudentUnit(id: Int): Result<Property> = withContext(Dispatchers.IO) {
        val r = api.studentApartment(id)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val u = r.body()?.data ?: return@withContext Result.failure(Exception("Empty response"))
        lastStudentUnitDetail = u
        Result.success(u.toProperty())
    }

    suspend fun loadStudentBookings(): Result<List<BookingRequest>> = withContext(Dispatchers.IO) {
        val r = api.studentBookings()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val list = r.body()?.data ?: emptyList()
        val mapped = list.map { it.toBookingRequest() }
        mapped.forEach { bookingCache[it.id] = it }
        Result.success(mapped)
    }

    fun cachedBooking(id: String): BookingRequest? = bookingCache[id]

    suspend fun createStudentBooking(
        context: Context,
        unitId: Int,
        roomId: Int,
        bedId: Int,
        startDate: String,
        endDate: String,
        signatureUri: String? = null,
        idFrontUri: String? = null,
        idBackUri: String? = null,
    ): Result<BookingRequest> = withContext(Dispatchers.IO) {
        val signaturePart = signatureUri?.let { uriString ->
            uriString.toMultipartPart(context, "signature", "signature")
        }
        val idFrontPart = idFrontUri?.let { uriString ->
            uriString.toMultipartPart(context, "id_front", "id_front")
        }
        val idBackPart = idBackUri?.let { uriString ->
            uriString.toMultipartPart(context, "id_back", "id_back")
        }

        val fields = mapOf(
            "unit_id" to unitId.toString().toRequestBody("text/plain".toMediaType()),
            "room_id" to roomId.toString().toRequestBody("text/plain".toMediaType()),
            "bed_id" to bedId.toString().toRequestBody("text/plain".toMediaType()),
            "start_date" to startDate.toRequestBody("text/plain".toMediaType()),
            "end_date" to endDate.toRequestBody("text/plain".toMediaType()),
            "agreement" to "true".toRequestBody("text/plain".toMediaType()),
        )

        val r = if (signaturePart != null || idFrontPart != null || idBackPart != null) {
            api.createBookingMultipart(fields, signaturePart, idFrontPart, idBackPart)
        } else {
            api.createBooking(
                CreateBookingBody(
                    unitId = unitId,
                    roomId = roomId,
                    bedId = bedId,
                    startDate = startDate,
                    endDate = endDate,
                    agreement = true,
                ),
            )
        }
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty booking response"))
        val mapped = dto.toBookingRequest()
        bookingCache[mapped.id] = mapped
        Result.success(mapped)
    }

    suspend fun rateStudentUnit(
        unitId: Int,
        rating: Int,
        comment: String? = null,
    ): Result<ReviewDto> = withContext(Dispatchers.IO) {
        val r = api.rateStudentUnit(unitId, ReviewBody(rating = rating, comment = comment))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty review response"))
        Result.success(dto)
    }

    suspend fun payForStudentBooking(
        bookingId: Int,
        paymentMethod: String,
        transactionId: String? = null,
    ): Result<BookingRequest> = withContext(Dispatchers.IO) {
        val r = api.payStudentBooking(
            bookingId,
            BookingPaymentBody(
                paymentMethod = normalizePaymentMethod(paymentMethod),
                transactionId = transactionId,
            ),
        )
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty payment response"))
        val mapped = dto.toBookingRequest()
        bookingCache[mapped.id] = mapped
        Result.success(mapped)
    }

    suspend fun cancelStudentBooking(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.cancelStudentBooking(id)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun loadOwnerUnits(): Result<List<Property>> = withContext(Dispatchers.IO) {
        val r = api.ownerUnits()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.data.orEmpty().map { it.toProperty() })
    }

    suspend fun loadOwnerUnit(id: Int): Result<Property> = withContext(Dispatchers.IO) {
        val r = api.ownerUnit(id)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty unit response"))
        Result.success(dto.toProperty())
    }

    suspend fun saveOwnerUnit(
        context: Context,
        existingUnitId: Int?,
        propertyName: String,
        propertyType: String,
        location: String,
        price: Double,
        description: String,
        termsConditions: String?,
        latitude: Double? = null,
        longitude: Double? = null,
        allowedGender: String = "male",
        buildingNo: String = "1",
        floor: Int = 1,
        unitNo: String,
        roomsCount: Int,
        bathroomsCount: Int,
        city: String,
        rooms: List<com.houstd.app.data.remote.dto.RoomWizardDto>,
        utilityIds: List<Int>? = null,
        imageUris: List<String> = emptyList(),
        thumbnailIndex: Int = 0,
    ): Result<Property> = withContext(Dispatchers.IO) {
        val body = UnitWriteBody(
            type = propertyType.lowercase(java.util.Locale.ROOT),
            city = city,
            area = propertyName.ifBlank { location }.take(255),
            street = location.ifBlank { "Main Street" }.take(255),
            latitude = latitude,
            longitude = longitude,
            buildingNo = buildingNo,
            floor = floor,
            unitNo = unitNo,
            roomsCount = roomsCount,
            bathroomsCount = bathroomsCount,
            description = description.ifBlank { "Student housing unit" },
            termsConditions = termsConditions?.takeIf { it.isNotBlank() },
            allowedGender = allowedGender.lowercase(java.util.Locale.ROOT),
            pricePerMonth = price,
            pricePerTerm = price * 6,
            rooms = rooms,
            utilityIds = utilityIds

        )
        val orderedImages = imageUris.toMutableList().also { items ->
            if (items.isNotEmpty() && thumbnailIndex in items.indices && thumbnailIndex != 0) {
                val thumbnail = items.removeAt(thumbnailIndex)
                items.add(0, thumbnail)
            }
        }
        val imageParts = orderedImages.mapIndexedNotNull { index, uri ->
            uri.toMultipartPart(context, "photos[$index]", "photo_$index")
        }
        val fields = mutableMapOf(
            "type" to body.type.toRequestBody("text/plain".toMediaType()),
            "city" to body.city.toRequestBody("text/plain".toMediaType()),
            "area" to body.area.toRequestBody("text/plain".toMediaType()),
            "street" to body.street.toRequestBody("text/plain".toMediaType()),
            "building_no" to body.buildingNo.toRequestBody("text/plain".toMediaType()),
            "floor" to body.floor.toString().toRequestBody("text/plain".toMediaType()),
            "unit_no" to body.unitNo.toRequestBody("text/plain".toMediaType()),
            "rooms_count" to body.roomsCount.toString().toRequestBody("text/plain".toMediaType()),
            "bathrooms_count" to body.bathroomsCount.toString().toRequestBody("text/plain".toMediaType()),
            "description" to body.description.toRequestBody("text/plain".toMediaType()),
            "price_per_month" to body.pricePerMonth.toString().toRequestBody("text/plain".toMediaType()),
            "price_per_term" to body.pricePerTerm.toString().toRequestBody("text/plain".toMediaType()),
            "terms_conditions" to (body.termsConditions ?: "").toRequestBody("text/plain".toMediaType()),
            "allowed_gender" to body.allowedGender.toRequestBody("text/plain".toMediaType()),
        )
        body.utilityIds?.forEachIndexed { index, id ->
            fields["utility_ids[$index]"] = id.toString().toRequestBody("text/plain".toMediaType())
        }
        body.rooms?.forEachIndexed { index, room ->
            fields["rooms[$index][beds_count]"] = room.bedsCount.toString().toRequestBody("text/plain".toMediaType())
            fields["rooms[$index][AC]"] = (if (room.hasAc) "1" else "0").toRequestBody("text/plain".toMediaType())
        }
        val r = if (existingUnitId == null && imageParts.isNotEmpty()) {
            api.createOwnerUnitMultipart(fields, imageParts)
        } else if (existingUnitId != null && imageParts.isNotEmpty()) {
            api.updateOwnerUnitMultipart(existingUnitId, fields, imageParts)
        } else if (existingUnitId == null) {
            api.createOwnerUnit(body)
        } else {
            api.updateOwnerUnit(existingUnitId, body)
        }
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty unit response"))

        if (existingUnitId == null) {
            val room = api.createOwnerRoom(
                dto.id,
                RoomWriteBody(
                    roomNumber = 1,
                    bedsCount = 1,
                    beds = listOf(BedWriteBody(bedNumber = 1, price = price)),
                ),
            )
            if (!room.isSuccessful) return@withContext Result.failure(Exception(parseError(room)))
        }

        Result.success(dto.toProperty())
    }

    suspend fun deleteOwnerUnit(unitId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.deleteOwnerUnit(unitId)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun updateOwnerRoom(
        roomId: Int,
        roomNumber: Int,
        bedsCount: Int,
        hasAc: Boolean,
        beds: List<BedWriteBody>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.updateOwnerRoom(
            roomId,
            RoomWriteBody(
                roomNumber = roomNumber,
                bedsCount = bedsCount,
                hasAc = hasAc,
                beds = beds,
            ),
        )
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun deleteOwnerRoom(roomId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.deleteOwnerRoom(roomId)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun loadOwnerRequests(): Result<List<BookingRequest>> = withContext(Dispatchers.IO) {
        val r = api.ownerRequests()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val mapped = r.body()?.data.orEmpty().map { it.toBookingRequest() }
        mapped.forEach { bookingCache[it.id] = it }
        Result.success(mapped)
    }


    suspend fun ownerSetBookingStatus(id: Int, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.ownerUpdateBooking(id, BookingStatusBody(status))
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun loadAdminStats(): Result<Triple<Int, Int, Int>> = withContext(Dispatchers.IO) {
        val r = api.adminStats()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val d = r.body()?.data
        Result.success(
            Triple(
                d?.users ?: 0,
                d?.unitsTotal ?: 0,
                d?.bookingsPending ?: 0,
            ),
        )
    }

    suspend fun loadAdminUsers(): Result<List<UserDto>> = withContext(Dispatchers.IO) {
        val r = api.adminUsers()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.data.orEmpty())
    }

    suspend fun adminUpdateUserStatus(id: Int, status: String): Result<UserDto> = withContext(Dispatchers.IO) {
        val r = api.adminUpdateUserStatus(id, UserStatusBody(status))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty user response"))
        Result.success(dto)
    }

    suspend fun adminDeleteUser(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.adminDeleteUser(id)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun loadAdminBookings(): Result<List<BookingRequest>> = withContext(Dispatchers.IO) {
        val r = api.adminBookings()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val mapped = r.body()?.data.orEmpty().map { it.toBookingRequest() }
        mapped.forEach { bookingCache[it.id] = it }
        Result.success(mapped)
    }

    suspend fun adminSetBookingStatus(id: Int, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.adminUpdateBooking(id, BookingStatusBody(status))
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun adminDeleteUnit(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.adminDeleteUnit(id)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun loadAdminVerifications(): Result<List<UserVerificationDto>> = withContext(Dispatchers.IO) {
        val r = api.adminVerifications()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.data.orEmpty())
    }

    suspend fun adminUpdateVerification(id: Int, status: String): Result<UserVerificationDto> = withContext(Dispatchers.IO) {
        val r = api.adminUpdateVerification(id, UpdateUserVerificationBody(status))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty verification response"))
        Result.success(dto)
    }

    suspend fun loadNotifications(): Result<List<NotificationDto>> = withContext(Dispatchers.IO) {
        val r = api.notifications()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.data.orEmpty())
    }

    suspend fun markAllNotificationsRead(): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.markAllNotificationsRead()
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun markNotificationRead(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.markNotificationRead(id)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun deleteNotification(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.deleteNotification(id)
        if (r.isSuccessful) Result.success(Unit) else Result.failure(Exception(parseError(r)))
    }

    suspend fun scanOcr(
        image: MultipartBody.Part,
        lang: String? = null,
    ): Result<OcrEnvelope> = withContext(Dispatchers.IO) {
        val langBody = lang?.toRequestBody("text/plain".toMediaType())
        val r = api.scanOcr(image, langBody)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val body = r.body() ?: return@withContext Result.failure(Exception("Empty OCR response"))
        Result.success(body)
    }

    suspend fun loadAdminUnit(id: Int): Result<Property> = withContext(Dispatchers.IO) {
        val r = api.adminApartment(id)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty admin unit response"))
        Result.success(dto.toProperty())
    }

    suspend fun updateAdminUnitStatus(unitId: Int, action: String): Result<Property> = withContext(Dispatchers.IO) {
        val r = api.adminUpdateUnitStatus(unitId, BookingStatusBody(action))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty status response"))
        Result.success(dto.toProperty())
    }

    suspend fun toggleFavorite(unitId: Int): Result<String> = withContext(Dispatchers.IO) {
        val r = api.toggleFavorite(unitId)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.message ?: "Success")
    }

    suspend fun startDirectChat(userId: Int): Result<Int> = withContext(Dispatchers.IO) {
        val r = api.startDirectChat(mapOf("peer_id" to userId))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty chat response"))
        Result.success(dto["id"] ?: dto["thread_id"] ?: 0)
    }

    suspend fun getChatThreads(): Result<List<com.houstd.app.data.remote.dto.ChatThreadDto>> = withContext(Dispatchers.IO) {
        val r = api.getChatThreads()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty chat threads response"))
        Result.success(dto)
    }

    suspend fun studentAiSearch(query: String): Result<List<Property>> = withContext(Dispatchers.IO) {
        val r = api.studentAiSearch(mapOf("query" to query))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty search response"))
        Result.success(dto.map { it.toProperty() })
    }

    suspend fun getAdminUnits(status: String? = null): Result<List<Property>> = withContext(Dispatchers.IO) {
        val r = api.adminUnits(status)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty admin units"))
        Result.success(dto.map { it.toProperty() })
    }

    suspend fun loadAdminDeletionRequests(): Result<List<Property>> = withContext(Dispatchers.IO) {
        val r = api.adminDeletionRequests()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty deletion requests"))
        Result.success(dto.map { it.toProperty() })
    }

    suspend fun handleAdminDeletionRequest(unitId: Int, action: String): Result<Property> = withContext(Dispatchers.IO) {
        val r = api.adminUpdateDeletionRequest(unitId, com.houstd.app.data.remote.dto.BookingStatusBody(action))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.success(Property("", "", "", "", 0.0, 0.0, 0.0, 0f, null, 1, 1, 1, "", "", "", null, true, null, null, emptyList(), null, null, null, false, null, emptyList(), emptyList(), false))
        Result.success(dto.toProperty())
    }

    suspend fun loadOwnerStats(): Result<com.houstd.app.data.remote.dto.OwnerStatsDto> = withContext(Dispatchers.IO) {
        val r = api.ownerStats()
        if (r.isSuccessful && r.body()?.status == true) {
            Result.success(r.body()!!.data!!)
        } else {
            Result.failure(Exception("Failed to load owner stats"))
        }
    }

    suspend fun loadStudentStats(): Result<com.houstd.app.data.remote.dto.StudentStatsDto> = withContext(Dispatchers.IO) {
        val r = api.studentStats()
        if (r.isSuccessful && r.body()?.status == true) {
            Result.success(r.body()!!.data!!)
        } else {
            Result.failure(Exception("Failed to load student stats"))
        }
    }

    suspend fun loadFavorites(): Result<List<Property>> = withContext(Dispatchers.IO) {
        val r = api.getFavorites()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty favorites"))
        Result.success(dto.map { it.toProperty() })
    }

    suspend fun getUnreadCount(): Result<Int> = withContext(Dispatchers.IO) {
        val r = api.getUnreadCount()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val count = r.body()?.data?.get("unread_count") ?: 0
        Result.success(count)
    }

    suspend fun startBotChat(): Result<Int> = withContext(Dispatchers.IO) {
        val r = api.startBotChat()
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty chat response"))
        Result.success(dto["id"] ?: dto["thread_id"] ?: 0)
    }

    suspend fun sendChatMessage(threadId: Int, message: String): Result<com.houstd.app.data.remote.dto.ChatSendMessageEnvelope> = withContext(Dispatchers.IO) {
        val r = api.sendChatMessage(threadId, com.houstd.app.data.remote.dto.ChatSendMessageBody(message))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val body = r.body() ?: return@withContext Result.failure(Exception("Empty chat send response"))
        Result.success(body)
    }

    suspend fun getChatMessages(threadId: Int): Result<List<com.houstd.app.data.remote.dto.ChatMessageDto>> = withContext(Dispatchers.IO) {
        val r = api.getChatMessages(threadId)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        val dto = r.body()?.data ?: return@withContext Result.failure(Exception("Empty chat messages"))
        Result.success(dto)
    }

    suspend fun scanOcrDocument(context: Context, uri: String): Result<String> = withContext(Dispatchers.IO) {
        val part = uri.toMultipartPart(context, "image", "ocr_image") ?: return@withContext Result.failure(Exception("Failed to read image"))
        val r = api.scanOcr(part)
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.text ?: "")
    }

    suspend fun updatePreferences(categories1: PreferencesFormActivity, categories: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.updatePreferences(mapOf("preferences" to categories))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(Unit)
    }

    suspend fun forgotPassword(email: String): Result<String> = withContext(Dispatchers.IO) {
        val r = api.forgotPassword(mapOf("email" to email))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(r.body()?.message ?: "Success")
    }

    suspend fun resetPassword(email: String, code: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.resetPassword(mapOf("email" to email, "code" to code, "password" to password, "password_confirmation" to password))
        if (!r.isSuccessful) return@withContext Result.failure(Exception(parseError(r)))
        Result.success(Unit)
    }

    suspend fun updateProfile(
        context: Context,
        name: String,
        email: String,
        phone: String,
        photoUri: String? = null
    ): Result<UserDto> = withContext(Dispatchers.IO) {
        val photoPart = photoUri?.let { uriString ->
            uriString.toMultipartPart(context, "photo", "avatar")
        }

        val r = if (photoPart != null) {
            val fields = mapOf(
                "name" to name.trim().toRequestBody("text/plain".toMediaType()),
                "email" to email.trim().toRequestBody("text/plain".toMediaType()),
                "phone" to phone.trim().toRequestBody("text/plain".toMediaType()),
            )
            api.updateProfileMultipart(fields, photoPart)
        } else {
            api.updateProfile(mapOf("name" to name, "email" to email, "phone" to phone))
        }

        if (r.isSuccessful && r.body()?.status == true) {
            val user = r.body()?.user ?: return@withContext Result.failure(Exception("Empty user in profile response"))
            Result.success(user)
        } else {
            Result.failure(Exception(r.body()?.message ?: "Update profile failed"))
        }
    }

    suspend fun changePassword(current: String, new: String): Result<Unit> = withContext(Dispatchers.IO) {
        val r = api.changePassword(mapOf("current_password" to current, "new_password" to new))
        if (r.isSuccessful && r.body()?.status == true) Result.success(Unit)
        else Result.failure(Exception(parseError(r)))
    }

    private fun com.houstd.app.data.remote.dto.ReviewDto.toReview(propId: String): com.houstd.app.data.model.Review {
        return com.houstd.app.data.model.Review(
            id = id.toString(),
            propertyId = propId,
            userId = (userId ?: 0).toString(),
            userName = user?.name ?: "Student",
            rating = rating.toFloat(),
            comment = comment.orEmpty(),
            date = "Just now"
        )
    }

    private fun UnitDto.toProperty(): Property {
        val titleSafe = title.ifBlank { "Unit $id" }
        return Property(
            id = id.toString(),
            name = titleSafe,
            type = type.toDisplayUnitType(),
            location = address.ifBlank { "Egypt" },
            price = pricePerMonth ?: pricePerTerm ?: 0.0,
            rating = rating ?: 0f,
            beds = beds ?: 1,
            rooms = rooms?.size ?: 1,
            baths = bathroomsCount ?: 1,
            description = description.orEmpty(),
            ownerId = ownerId.orEmpty(),
            ownerName = ownerName.orEmpty(),
            ownerSignature = ownerSignature,
            isVisible = true,
            licenseAgreement = termsConditions,
            thumbnailUrl = imageUrl,
            images = images ?: emptyList(),
            termsConditions = termsConditions,
            reviews = reviews.orEmpty().map { it.toReview(id.toString()) },
            deleteRequested = deleteRequested ?: false,
            utilities = utilities ?: emptyList(),
            allowedGender = allowedGender,
            isFavorite = isFavorite ?: false,
            roomsWithAc = rooms?.count { it.hasAc } ?: 0
        )
    }

    private fun BookingDto.toBookingRequest(): BookingRequest {
        val unitDto = unit
        val title = listOfNotNull(unitDto?.area, unitDto?.street).joinToString(", ").ifBlank { "Unit ${unitDto?.id}" }
        val prop = Property(
            id = unitDto?.id?.toString() ?: "0",
            name = title,
            type = "Apartment",
            location = title,
            price = bed?.price ?: totalPrice ?: 0.0,
            rating = 0f,
            beds = 1,
            baths = 1,
            description = "",
            ownerId = unitDto?.ownerId?.toString().orEmpty(),
            ownerName = unitDto?.ownerName.orEmpty(),
            isVisible = true,
            thumbnailUrl = unitDto?.mainPhoto,
            selectedRoomId = room?.id,
            selectedBedId = bed?.id,
        )
        val u = user
        val student = User(
            id = u?.id?.toString() ?: "0",
            name = u?.name.orEmpty(),
            email = u?.email.orEmpty(),
            phone = u?.phone.orEmpty(),
            role = when (u?.role) {
                "owner" -> UserRole.OWNER
                "admin" -> UserRole.ADMIN
                else -> UserRole.STUDENT
            },
        )
        val st = status?.uppercase().orEmpty()
        val rs = when (st) {
            "APPROVED" -> RequestStatus.APPROVED
            "REJECTED" -> RequestStatus.REJECTED
            else -> RequestStatus.PENDING
        }
        return BookingRequest(
            id = id.toString(),
            property = prop,
            student = student,
            bookingDate = startDate.orEmpty(),
            totalPayment = totalPrice ?: 0.0,
            numBeds = 1,
            status = rs,
            paymentMethod = payment?.paymentMethod,
            transactionId = payment?.transactionId,
        )
    }

    private fun normalizePaymentMethod(paymentMethod: String): String {
        return when (paymentMethod.trim().lowercase()) {
            "e-wallet", "wallet", "ewallet" -> "wallet"
            "instapay", "insta pay" -> "instapay"
            else -> paymentMethod.trim().lowercase()
        }
    }

    private fun String.toApiUnitType(): String {
        return when (trim().lowercase()) {
            "house", "villa" -> "villa"
            "studio", "roof" -> "roof"
            else -> "apartment"
        }
    }

    private fun String?.toDisplayUnitType(): String {
        return when (this?.trim()?.lowercase()) {
            "villa" -> "House"
            "roof" -> "Studio"
            else -> "Apartment"
        }
    }

    private fun String.toMultipartPart(
        context: Context,
        fieldName: String,
        fileNamePrefix: String,
    ): MultipartBody.Part? {
        return runCatching {
            val file = when {
                startsWith("content://") -> {
                    val uri = Uri.parse(this)
                    val inputStream = context.contentResolver.openInputStream(uri) ?: return null
                    val ext = context.contentResolver.getType(uri)?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "jpg"
                    val target = File(context.cacheDir, "${fileNamePrefix}_${System.currentTimeMillis()}.$ext")
                    inputStream.use { input ->
                        target.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    target
                }
                startsWith("file://") -> File(Uri.parse(this).path ?: return null)
                else -> File(this)
            }

            if (!file.exists()) return null
            val mediaType = context.contentResolver.getType(Uri.parse(this))
                ?.toMediaTypeOrNull()
                ?: "application/octet-stream".toMediaTypeOrNull()
            val requestBody = file.asRequestBody(mediaType)
            MultipartBody.Part.createFormData(fieldName, file.name, requestBody)
        }.getOrNull()
    }

    private fun parseError(response: Response<*>): String {
        val raw = response.errorBody()?.string().orEmpty()
        if (raw.isBlank()) {
            return "Request failed (${response.code()})"
        }
        return try {
            val obj = JSONObject(raw)
            obj.optString("message").takeIf { it.isNotBlank() }
                ?: obj.optJSONObject("errors")?.let { err ->
                    err.keys().asSequence().firstOrNull()?.let { key ->
                        err.getJSONArray(key).optString(0)
                    }
                }
                ?: raw
        } catch (_: Exception) {
            raw
        }
    }
}
