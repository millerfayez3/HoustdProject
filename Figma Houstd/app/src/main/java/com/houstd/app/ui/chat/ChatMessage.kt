package com.houstd.app.ui.chat

data class ChatMessage(
    val id: String,
    val senderId: String,        // "student", "owner", "admin", "bot"
    val senderName: String,
    val text: String,
    val timestamp: String,
    val type: MessageType = MessageType.TEXT,
    val isRead: Boolean = false
)

enum class MessageType { TEXT, SYSTEM }

enum class ChatMode { BOT, ADMIN }

// ── Static bot Q&A pairs ──────────────────────────────────────────────────────
object BotResponses {
    val pairs = listOf(
        Pair("hello|hi|hey|salam|مرحبا",           "Hello! 👋 Welcome to Houstd. How can I help you today?"),
        Pair("price|cost|rent|fee|how much",        "Our properties range from EGP 220 to EGP 500/month. You can browse the full list on the Home screen!"),
        Pair("book|booking|reserve|request",        "To book a property, open the property detail page and tap **Book Now**. Your request goes directly to the owner for approval."),
        Pair("cancel|cancellation",                 "To cancel a booking, go to **My Bookings** and contact the owner via chat. Cancellations are subject to the owner's policy."),
        Pair("location|where|area|minya|cairo|giza","We currently have properties in Minya, Cairo, and Giza. Use the filter chips on the Home screen to browse by city!"),
        Pair("owner|landlord|contact owner",        "You can contact the property owner directly from the property detail screen. Tap the owner card to start a chat."),
        Pair("payment|pay|method|card",             "Payments are handled directly with the property owner. We support bank transfer and cash payment upon agreement."),
        Pair("register|sign up|account|create",     "Tap **Sign Up** on the login screen. Fill in your name, email, phone, and password. You'll receive a 6-digit OTP to verify your email."),
        Pair("otp|verify|verification|code",        "Check your email for the 6-digit verification code. It expires in 60 seconds — tap **Resend** if needed."),
        Pair("password|forgot|reset",               "On the Sign In screen tap **Forgot Password?** to reset your password via email."),
        Pair("admin|support|help|human|agent|call center|agent|staff", "TRANSFER_TO_ADMIN"),
        Pair("thank|thanks|شكرا|thx",               "You're welcome! 😊 Is there anything else I can help you with?"),
        Pair("bye|goodbye|exit|quit",               "Goodbye! Have a great day! 🏠 Come back anytime."),
        Pair("apartment|studio|house|type|kind",    "We offer Apartments, Houses, and Studios. Use the filter chips on the Home screen to search by type!"),
        Pair("beds|bathroom|bath|room|furnished",   "Each property listing shows the number of beds and bathrooms. Tap any property for full details."),
        Pair("review|rating|stars",                 "You can view reviews from other students on any property detail page. Real reviews from real tenants!"),
        Pair("notification|alert|message",          "Check the 🔔 bell icon at the top of your Home screen for all your notifications.")
    )

    fun getReply(input: String): String {
        val lower = input.lowercase().trim()
        for ((keywords, response) in pairs) {
            if (keywords.split("|").any { lower.contains(it) }) {
                return response
            }
        }
        return "I'm not sure I understood that. 🤔 Try asking about **bookings**, **prices**, **locations**, or type **'talk to agent'** to connect with our support team!"
    }
}
