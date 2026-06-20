<?php

namespace App\Http\Controllers;

use App\Models\ChatMessage;
use App\Models\ChatThread;
use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class ChatController extends Controller
{
    // ── GET /api/chat/threads ────────────────────────────────────────────────
    public function getThreads(Request $request)
    {
        $userId = $request->user()->id;
        $role = $request->user()->role;

        if ($role === 'admin') {
            $threads = ChatThread::with(['participant1', 'participant2'])
                ->orderBy('updated_at', 'desc')
                ->get();
        } else {
            $threads = ChatThread::where('participant_1_id', $userId)
                ->orWhere('participant_2_id', $userId)
                ->with(['participant1', 'participant2'])
                ->orderBy('updated_at', 'desc')
                ->get();
        }

        return response()->json([
            'status' => true,
            'data' => $threads->map(function ($t) use ($userId) {
                $peer = ($t->participant_1_id == $userId) ? $t->participant2 : $t->participant1;

                return [
                    'id' => $t->id,
                    'type' => $t->type,
                    'peer_id' => $peer?->id,
                    'peer_name' => $peer?->name ?? 'Houstd Bot',
                    'peer_role' => $peer?->role ?? 'system',
                    'updated_at' => $t->updated_at->timestamp,
                ];
            }),
        ]);
    }

    // ── GET /api/chat/threads/{id}/messages ──────────────────────────────────
    public function getMessages(Request $request, $threadId)
    {
        $userId = $request->user()->id;
        $role = $request->user()->role;

        $thread = ChatThread::findOrFail($threadId);

        // Authorization: participant or admin
        if ($role !== 'admin'
            && $thread->participant_1_id !== $userId
            && $thread->participant_2_id !== $userId) {
            return response()->json(['status' => false, 'message' => 'Unauthorized'], 403);
        }

        // Mark messages from others as read
        ChatMessage::where('chat_thread_id', $threadId)
            ->where(function ($q) use ($userId) {
                $q->whereNull('sender_id')->orWhere('sender_id', '!=', $userId);
            })
            ->update(['is_read' => true]);

        $messages = ChatMessage::where('chat_thread_id', $threadId)
            ->orderBy('created_at', 'asc')
            ->get();

        return response()->json([
            'status' => true,
            'data' => $messages->map(function ($m) {
                return [
                    'id' => $m->id,
                    'sender_id' => $m->sender_id,   // int or null (null = bot)
                    'text' => $m->text,
                    'is_read' => (bool) $m->is_read,
                    'timestamp' => $m->created_at->format('h:i a'),
                ];
            }),
        ]);
    }

    // ── POST /api/chat/threads/{id}/message ──────────────────────────────────
    public function sendMessage(Request $request, $threadId)
    {
        $request->validate(['text' => 'required|string|max:2000']);

        $userId = $request->user()->id;
        $role = $request->user()->role;
        $text = trim($request->text);

        $thread = ChatThread::findOrFail($threadId);

        if ($role !== 'admin'
            && $thread->participant_1_id !== $userId
            && $thread->participant_2_id !== $userId) {
            return response()->json(['status' => false, 'message' => 'Unauthorized'], 403);
        }

        // Save user message
        $userMessage = ChatMessage::create([
            'chat_thread_id' => $threadId,
            'sender_id' => $userId,
            'text' => $text,
            'is_read' => false,
        ]);

        $thread->touch();

        // Bot thread logic — only for non-admin users/owners
        $botReply = null;
        $action = null;
        $newThreadId = null;

        if ($thread->type === 'bot' && $role !== 'admin') {
            $lower = mb_strtolower($text);

            // Check if user wants to be transferred to admin/support
            $callCenterKeywords = ['call center', 'callcenter', 'admin', 'support', 'agent', 'human', 'staff', 'مساعدة', 'دعم', 'اتصل'];
            $wantsAdmin = false;
            foreach ($callCenterKeywords as $kw) {
                if (str_contains($lower, $kw)) {
                    $wantsAdmin = true;
                    break;
                }
            }

            if ($wantsAdmin) {
                // Find any admin
                $admin = User::where('role', 'admin')->inRandomOrder()->first();

                if (! $admin) {
                    // No admin — send bot reply instead
                    $botReply = ChatMessage::create([
                        'chat_thread_id' => $threadId,
                        'sender_id' => null,
                        'text' => '⚠️ No support agents are available right now. Please try again later.',
                        'is_read' => false,
                    ]);
                } else {
                    // Find or create support thread with this admin
                    $supportThread = ChatThread::where('type', 'support')
                        ->where('participant_1_id', $userId)
                        ->where('participant_2_id', $admin->id)
                        ->first();

                    if (! $supportThread) {
                        $supportThread = ChatThread::create([
                            'participant_1_id' => $userId,
                            'participant_2_id' => $admin->id,
                            'type' => 'support',
                        ]);

                        // Auto welcome message
                        ChatMessage::create([
                            'chat_thread_id' => $supportThread->id,
                            'sender_id' => null,
                            'text' => '👋 You are now connected with Houstd Support. An agent will assist you shortly.',
                            'is_read' => false,
                        ]);
                    }

                    $action = 'TRANSFER_TO_ADMIN';
                    $newThreadId = $supportThread->id;
                }
            } else {
                // Normal bot reply
                $botText = $this->getBotResponse($lower);
                $botReply = ChatMessage::create([
                    'chat_thread_id' => $threadId,
                    'sender_id' => null,
                    'text' => $botText,
                    'is_read' => false,
                ]);
            }
        }

        return response()->json([
            'status' => true,
            'message' => 'Sent',
            'data' => [
                'id' => $userMessage->id,
                'sender_id' => $userId,
                'text' => $userMessage->text,
                'timestamp' => $userMessage->created_at->format('h:i a'),
            ],
            'bot_reply' => $botReply ? [
                'id' => $botReply->id,
                'sender_id' => null,
                'text' => $botReply->text,
                'timestamp' => $botReply->created_at->format('h:i a'),
            ] : null,
            'action' => $action,
            'new_thread_id' => $newThreadId,
        ]);
    }

    // ── POST /api/chat/bot ───────────────────────────────────────────────────
    public function startBotChat(Request $request)
    {
        $userId = $request->user()->id;
        $role = $request->user()->role;

        // Find existing bot thread for this user (participant_2_id is NULL for bot threads)
        $thread = ChatThread::where('participant_1_id', $userId)
            ->where('type', 'bot')
            ->whereNull('participant_2_id')
            ->first();

        if (! $thread) {
            $thread = ChatThread::create([
                'participant_1_id' => $userId,
                'participant_2_id' => null,
                'type' => 'bot',
            ]);

            // Create greeting
            $greeting = ($role === 'owner')
                ? "👋 Welcome, Owner! I can help you manage your listings, bookings and payments. Type 'call center' anytime to talk to a support agent!"
                : "👋 Welcome to Houstd! I can help you find apartments, manage bookings, and answer questions. Type 'call center' to reach our support team!";

            ChatMessage::create([
                'chat_thread_id' => $thread->id,
                'sender_id' => null,
                'text' => $greeting,
                'is_read' => false,
            ]);
        }

        return response()->json([
            'status' => true,
            'data' => ['thread_id' => $thread->id],
        ]);
    }

    // ── POST /api/chat/direct ────────────────────────────────────────────────
    public function startDirectChat(Request $request)
    {
        $request->validate(['peer_id' => 'required|integer|exists:users,id']);

        $userId = $request->user()->id;
        $peerId = (int) $request->peer_id;

        // Find existing thread in either direction
        $thread = ChatThread::where('type', 'direct')
            ->where(function ($q) use ($userId, $peerId) {
                $q->where('participant_1_id', $userId)->where('participant_2_id', $peerId);
            })
            ->orWhere(function ($q) use ($userId, $peerId) {
                $q->where('participant_1_id', $peerId)->where('participant_2_id', $userId);
            })
            ->first();

        if (! $thread) {
            $thread = ChatThread::create([
                'participant_1_id' => $userId,
                'participant_2_id' => $peerId,
                'type' => 'direct',
            ]);
        }

        return response()->json([
            'status' => true,
            'data' => ['thread_id' => $thread->id],
        ]);
    }

    // ── GET /api/chat/unread-count ───────────────────────────────────────────
    public function unreadCount(Request $request)
    {
        $userId = $request->user()->id;

        $count = DB::table('chat_messages')
            ->join('chat_threads', 'chat_messages.chat_thread_id', '=', 'chat_threads.id')
            ->where(function ($q) use ($userId) {
                $q->where('chat_threads.participant_1_id', $userId)
                    ->orWhere('chat_threads.participant_2_id', $userId);
            })
            ->where(function ($q) use ($userId) {
                $q->whereNull('chat_messages.sender_id')
                    ->orWhere('chat_messages.sender_id', '!=', $userId);
            })
            ->where('chat_messages.is_read', false)
            ->count();

        return response()->json([
            'status' => true,
            'data' => ['unread_count' => $count],
        ]);
    }

    // ── Bot Responses ─────────────────────────────────────────────────────────
    private function getBotResponse(string $input): string
    {
        $pairs = [
            'price|cost|rent|fee|how much|سعر|اسعار|كم' => 'Our properties range from EGP 220 to EGP 500/month. Browse the full list on the Home screen!',
            'book|booking|reserve|request|حجز|احجز' => 'To book: open the property detail page and tap **Book Now**. Your request goes to the owner for approval.',
            'cancel|cancellation|الغاء|الغ' => 'To cancel a booking, go to **My Bookings** and contact the owner via chat.',
            'location|where|area|minya|cairo|giza|المنيا|القاهرة|الجيزة|مكان|اين' => 'We have properties in Minya, Cairo, and Giza. Use the filter chips on the Home screen to search by city!',
            'owner|landlord|contact|صاحب|مالك' => 'You can contact the property owner directly from the property detail screen.',
            'payment|pay|method|card|دفع|فلوس' => 'Payments are handled with the property owner. We support bank transfer and cash.',
            'register|sign up|account|create|تسجيل|انشاء' => "Tap **Sign Up** on the login screen. You'll get a 6-digit OTP to verify your email.",
            'otp|verify|code|كود|تأكيد' => 'Check your email for the 6-digit code. Tap **Resend** if it expires.',
            'password|forgot|reset|كلمة|نسيت' => 'On the Sign In screen tap **Forgot Password?** to reset via email.',
            'thank|thanks|شكرا|thx' => "You're welcome! 😊 Anything else I can help with?",
            'bye|goodbye|مع السلامة|وداعا' => 'Goodbye! Have a great day! 🏠',
            'apartment|studio|house|type|شقة|استوديو|بيت|نوع' => 'We offer Apartments, Houses, and Studios. Use the filters on the Home screen!',
            'room|bed|bath|furnished|اوضة|سرير|حمام|مفروش' => 'Each listing shows beds, bathrooms, and furnishing details. Tap any property for full info.',
            'review|rating|stars|تقييم|نجوم' => 'View reviews on any property detail page — real ratings from real tenants!',
            'notification|alert|تنبيه|اشعار' => 'Check the 🔔 bell icon at the top of your Home screen for all notifications.',
        ];

        foreach ($pairs as $keywords => $response) {
            foreach (explode('|', $keywords) as $kw) {
                if (str_contains($input, trim($kw))) {
                    return $response;
                }
            }
        }

        return "I'm not sure I understood that 🤔. Try asking about bookings, prices, or locations — or type **'call center'** to talk to our support team!";
    }
}
