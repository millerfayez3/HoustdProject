<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

class RoleMiddleware
{
    public function handle(Request $request, Closure $next, string $role): Response
    {
        $user = $request->user();

        if (! $user) {
            return response()->json([
                'status' => false,
                'message' => 'Unauthorized: Not authenticated.',
                'data' => [],
            ], 401);
        }

        // The route group uses 'role:user' for students (DB stores role as 'user')
        if ($user->role !== $role) {
            return response()->json([
                'status' => false,
                'message' => 'Unauthorized: You do not have permission. Your role: '.$user->role.', Required: '.$role,
                'data' => [],
            ], 403);
        }

        return $next($request);
    }
}
