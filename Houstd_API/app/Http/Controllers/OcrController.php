<?php

namespace App\Http\Controllers;

use App\Http\Requests\OcrRequest;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;

class OcrController extends Controller
{
    public function scan(OcrRequest $request)
    {
        try {
            $file = $request->file('image');

            $response = Http::attach(
                'file',
                file_get_contents($file->getRealPath()),
                $file->getClientOriginalName()
            )->post('https://api.ocr.space/parse/image', [
                'apikey' => config('services.ocr.key', 'helloworld'),
                'language' => 'ara',
            ]);

            if ($response->successful()) {
                $json = $response->json();
                $text = '';

                if (! empty($json['IsErroredOnProcessing'])) {
                    return response()->json([
                        'status' => false,
                        'message' => $json['ErrorMessage'][0] ?? 'OCR processing error',
                    ], 500);
                }

                if (isset($json['ParsedResults'])) {
                    foreach ($json['ParsedResults'] as $result) {
                        if (isset($result['ParsedText'])) {
                            $text .= $result['ParsedText']." \n ";
                        }
                    }
                }

                return response()->json([
                    'status' => true,
                    'text' => trim($text),
                ]);
            }

            return response()->json([
                'status' => false,
                'message' => 'Failed to connect to OCR service',
            ], 500);

        } catch (\Exception $e) {
            Log::error('OCR Exception: '.$e->getMessage());

            return response()->json([
                'status' => false,
                'message' => 'OCR Error: '.$e->getMessage(),
            ], 500);
        }
    }
}
