# Hermes Remote — VPS Adapter

## Overview

This is a minimal HTTP adapter that receives audio recordings from the Hermes Remote Android app, transcribes them using Faster-Whisper, submits the transcript to Hermes, and returns task status.

## Architecture

```
Android App -> POST /v1/voice-tasks (audio) -> Transcribe -> Submit to Hermes -> Return task_id
Android App <- GET /v1/voice-tasks/{task_id} <- Status/Result
```

## Configuration

### Environment Variables

```bash
# Required
HERMES_REMOTE_SECRET=your_shared_secret_here
HERMES_API_URL=http://localhost:8080  # Or your Hermes bridge URL
HERMES_API_KEY=your_hermes_api_key      # If authentication required

# Optional
PORT=8081
WHISPER_MODEL=base.en                 # Faster-Whisper model name
MAX_AUDIO_DURATION=60                 # Seconds
MAX_AUDIO_SIZE_MB=10                  # Megabytes
AUDIO_CACHE_DIR=./audio_cache         # Temporary audio storage
```

### Running

```bash
# Install dependencies
pip install fastapi uvicorn python-multipart faster-whisper pydantic requests

# Start server
uvicorn main:app --host 0.0.0.0 --port 8081
```

## API Endpoints

### POST /v1/voice-tasks

Submit a new voice command for processing.

**Request:**
```
Content-Type: multipart/form-data
Authorization: Bearer {device_secret}

Form fields:
- audio: binary audio file (WAV format preferred)
- client_request_id: unique ID from client for deduplication
- profile_hint: optional Hermes profile name (e.g., "Maya", "Ziggy")
```

**Response (202 Accepted):**
```json
{
  "task_id": "task_abc123",
  "status": "accepted",
  "client_request_id": "client_xyz"
}
```

**Response (400 Bad Request):**
```json
{
  "error": "invalid_audio_format",
  "message": "Only WAV format is supported"
}
```

### GET /v1/voice-tasks/{task_id}

Get status and result of a voice task.

**Request:**
```
Authorization: Bearer {device_secret}
```

**Response (200 OK):**
```json
{
  "task_id": "task_abc123",
  "status": "completed",
  "client_request_id": "client_xyz",
  "transcript": "What is the weather today?",
  "hermes_session_id": "session_123",
  "hermes_session_url": "hermes://session/session_123",
  "result_summary": "Weather: 72°F and sunny",
  "created_at": "2026-11-29T17:00:00Z",
  "completed_at": "2026-11-29T17:00:05Z",
  "error": null
}
```

**Status values:** `uploading`, `accepted`, `transcribing`, `running`, `approval_required`, `completed`, `failed`, `cancelled`

### POST /v1/devices/push-token

Register a device push token for notifications.

**Request:**
```json
{
  "device_id": "device_abc123",
  "push_token": "fcm_token_xyz",
  "platform": "android"
}
```

**Response (200 OK):**
```json
{
  "status": "registered",
  "device_id": "device_abc123"
}
```

## Implementation

See `main.py` for the FastAPI implementation.
