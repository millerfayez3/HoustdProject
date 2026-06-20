package com.houstd.app.data.model

data class User(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val avatarRes: Int? = null,
    val isBlocked: Boolean = false,
    val idFront: String? = null,
    val idBack: String? = null,
    val signatureUrl: String? = null,
    val photoUrl: String? = null,
    val status: String? = null
)

enum class UserRole {
    STUDENT, OWNER, ADMIN
}

data class Property(
    val id: String,
    val name: String,
    val type: String,
    val location: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val price: Double,
    val rating: Float,
    val imageRes: Int? = null,
    val beds: Int = 1,
    val rooms: Int = 1,
    val baths: Int = 1,
    val description: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerSignature: String? = null,
    val isVisible: Boolean = true,
    val licenseAgreement: String? = null,
    /** Remote listing image (full URL) when loaded from API */
    val thumbnailUrl: String? = null,
    val images: List<String> = emptyList(),
    val termsConditions: String? = null,
    /** Selected bed for booking flow (API unit / room / bed) */
    val selectedRoomId: Int? = null,
    val selectedBedId: Int? = null,
    val isFavorite: Boolean = false,
    val allowedGender: String? = null,
    val utilities: List<String> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val deleteRequested: Boolean = false,
    val roomsWithAc: Int = 0
)

data class BookingRequest(
    val id: String,
    val property: Property,
    val student: User,
    val bookingDate: String,
    val totalPayment: Double,
    val numBeds: Int,
    val status: RequestStatus = RequestStatus.PENDING,
    val signatureUri: String? = null,
    val idFrontUri: String? = null,
    val idBackUri: String? = null,
    val paymentMethod: String? = null,
    val transactionId: String? = null
)

enum class RequestStatus {
    PENDING, APPROVED, REJECTED
}

data class Review(
    val id: String,
    val propertyId: String,
    val userId: String,
    val userName: String,
    val rating: Float,
    val comment: String,
    val date: String
)

data class Transaction(
    val id: String,
    val property: Property,
    val amount: Double,
    val date: String,
    val status: String
)

data class Notification(
    val id: String,
    val title: String,
    val message: String,
    val time: String,
    val isRead: Boolean = false,
    val type: String? = null,
    val data: String? = null
)

data class AppActivity(
    val id: String,
    val title: String,
    val description: String,
    val timestamp: Long
)
