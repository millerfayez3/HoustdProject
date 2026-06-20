<?php

namespace App\Http\Controllers;

use App\Models\City;
use App\Models\Utility;

class GeneralController extends Controller
{
    public function cities()
    {
        return response()->json([
            'status' => true,
            'message' => 'Cities retrieved successfully',
            'data' => City::all(),
        ]);
    }

    public function utilities()
    {
        return response()->json([
            'status' => true,
            'message' => 'Utilities retrieved successfully',
            'data' => Utility::all(),
        ]);
    }
}
