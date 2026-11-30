import os
import uuid
import asyncio
from datetime import datetime, timezone
from typing import Optional
from pathlib import Path

from fastapi import FastAPI, HTTPException, UploadFile, File, Form, Header
from pydantic import BaseModel
import requests


# =============================================================================
# Configuration
# =============================================================================

class Config:
    HERMES_REMOTE_SECRET = os.getenv("HERMES_REMOTE_SECRET", "")
    HERMES_API_URL = os.getenv("HERMES_API_URL", "http://localhost:8080")
    HERMES_API_KEY = os.getenv("HERMES_API_KEY", "")
    WHISPER_MODEL = os.getenv("WHISPER_MODEL", "base.en")
    MAX_AUDIO_DURATION = int(os.getenv("MAX_AUDIO_DURATION", "60"))
    MAX_AUDIO_SIZE_MB = int(os.getenv("MAX_AUDIO_SIZE_MB", "10"))
    AUDIO_CACHE_DIR = Path(os.getenv("AUDIO_CACHE_DIR", "./audio_cache"))
    PORT = int(os.getenv("PORT", "8081"))

    AUDIO_CACHE_DIR.mkdir(parents=True, exist_ok=True)


config = Config()


# =============================================================================
# Models
# =============================================================================

class TaskStatus:
    UPLOADING = "uploading"
    ACCEPTED = "accepted"
    TRANSCRIBING = "transcribing"
    RUNNING = "running"
    APPROVAL_REQUIRED = "approval_required"
    COMPLETED = "completed"
    FAILED = "failed"
    CANCELLED = "cancelled"


class VoiceTaskResponse(BaseModel):
    task_id: str
    status: str
    client_request_id: str
    created_at: str


class VoiceTaskDetail(VoiceTaskResponse):
    transcript: Optional[str] = None
    hermes_session_id: Optional[str] = None
    hermes_session_url: Optional[str] = None
    result_summary: Optional[str] = None
    completed_at: Optional[str] = None
    error: Optional[str] = None


class PushTokenRequest(BaseModel):
    device_id: str
    push_token: str
    platform: str = "android"


# =============================================================================
# State
# =============================================================================

class TaskStore:
    def __init__(self):
        self.tasks = {}
        self.lock = asyncio.Lock()

    async def create(self, task_id, data):
        async with self.lock:
            data["task_id"] = task_id
            data["created_at"] = datetime.now(timezone.utc).isoformat()
            self.tasks[task_id] = data
            return self.tasks[task_id]

    async def get(self, task_id):
        async with self.lock:
            return self.tasks.get(task_id)

    async def update(self, task_id, updates):
        async with self.lock:
            if task_id in self.tasks:
                self.tasks[task_id].update(updates)
                return self.tasks[task_id]
            return None


class DeviceStore:
    def __init__(self):
        self.devices = {}
        self.lock = asyncio.Lock()

    async def register(self, device_id, push_token, platform):
        async with self.lock:
            self.devices[device_id] = {
                "device_id": device_id,
                "push_token": push_token,
                "platform": platform,
                "registered_at": datetime.now(timezone.utc).isoformat()
            }
            return self.devices[device_id]


task_store = TaskStore()
device_store = DeviceStore()
_whisper_model = None


async def get_whisper_model():
    global _whisper_model
    if _whisper_model is None:
        from faster_whisper import WhisperModel
        _whisper_model = WhisperModel(
            config.WHISPER_MODEL,
            device="auto",
            compute_type="auto"
        )
    return _whisper_model


# =============================================================================
# Hermes Client
# =============================================================================

class HermesClient:
    @staticmethod
    async def submit_task(prompt, profile=None):
        headers = {
            "Content-Type": "application/json",
            "Authorization": f"Bearer {config.HERMES_API_KEY}"
        }
        payload = {"prompt": prompt, "profile": profile or "default"}
        try:
            response = requests.post(
                f"{config.HERMES_API_URL}/api/chat",
                json=payload,
                headers=headers,
                timeout=60
            )
            response.raise_for_status()
            return response.json()
        except requests.exceptions.RequestException as e:
            return {"error": str(e)}

    @staticmethod
    def get_session_url(session_id):
        return f"hermes://session/{session_id}"


# =============================================================================
# Background Processing
# =============================================================================

async def process_task(task_id):
    task = await task_store.get(task_id)
    if not task:
        return

    try:
        await task_store.update(task_id, {"status": TaskStatus.TRANSCRIBING})

        audio_path = task.get("audio_path")
        if not audio_path or not os.path.exists(audio_path):
            await task_store.update(task_id, {
                "status": TaskStatus.FAILED,
                "error": "Audio file not found",
                "completed_at": datetime.now(timezone.utc).isoformat()
            })
            return

        model = await get_whisper_model()
        segments, _ = model.transcribe(
            audio_path,
            beam_size=5,
            log_prob_threshold=-1.0,
            no_speech_threshold=0.6
        )
        transcript = "".join(s.text for s in segments)

        await task_store.update(task_id, {"transcript": transcript, "status": TaskStatus.RUNNING})

        profile = task.get("profile_hint", "default")
        hermes_response = await HermesClient.submit_task(transcript, profile)
        session_id = hermes_response.get("session_id") or hermes_response.get("id")
        session_url = HermesClient.get_session_url(session_id) if session_id else None

        if "error" in hermes_response:
            await task_store.update(task_id, {
                "status": TaskStatus.FAILED,
                "error": hermes_response.get("error", "Unknown error"),
                "hermes_session_id": session_id,
                "hermes_session_url": session_url,
                "completed_at": datetime.now(timezone.utc).isoformat()
            })
        else:
            result_summary = hermes_response.get("response") or hermes_response.get("result", "")
            if isinstance(result_summary, (list, dict)):
                result_summary = str(result_summary)

            await task_store.update(task_id, {
                "status": TaskStatus.COMPLETED,
                "transcript": transcript,
                "hermes_session_id": session_id,
                "hermes_session_url": session_url,
                "result_summary": str(result_summary)[:500],
                "completed_at": datetime.now(timezone.utc).isoformat()
            })

    except Exception as e:
        await task_store.update(task_id, {
            "status": TaskStatus.FAILED,
            "error": str(e),
            "completed_at": datetime.now(timezone.utc).isoformat()
        })
    finally:
        task = await task_store.get(task_id)
        if task and task.get("audio_path") and os.path.exists(task["audio_path"]):
            try:
                os.remove(task["audio_path"])
            except Exception:
                pass


# =============================================================================
# FastAPI App
# =============================================================================

app = FastAPI(title="Hermes Remote VPS Adapter", version="1.0.0")


def verify_secret(authorization: Optional[str] = Header(None)):
    if not config.HERMES_REMOTE_SECRET:
        return
    if not authorization:
        raise HTTPException(status_code=401, detail="Missing authorization")
    if not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Invalid authorization format")
    token = authorization[7:]
    if token != config.HERMES_REMOTE_SECRET:
        raise HTTPException(status_code=403, detail="Invalid secret")


@app.post("/v1/voice-tasks")
async def create_voice_task(
    audio: UploadFile = File(...),
    client_request_id: str = Form(...),
    profile_hint: Optional[str] = Form(None),
    authorization: Optional[str] = Header(None)
):
    verify_secret(authorization)

    if not audio.filename.lower().endswith((".wav", ".mp3", ".m4a", ".ogg")):
        raise HTTPException(
            status_code=400,
            detail={"error": "invalid_audio_format", "message": "Only WAV, MP3, M4A, OGG supported"}
        )

    max_size = config.MAX_AUDIO_SIZE_MB * 1024 * 1024
    if audio.size and audio.size > max_size:
        raise HTTPException(
            status_code=400,
            detail={"error": "audio_too_large", "message": f"Max {config.MAX_AUDIO_SIZE_MB}MB"}
        )

    task_id = f"task_{uuid.uuid4().hex[:12]}"
    audio_ext = audio.filename.split('.')[-1].lower()
    audio_path = config.AUDIO_CACHE_DIR / f"{task_id}.{audio_ext}"

    try:
        contents = await audio.read()
        with open(audio_path, "wb") as f:
            f.write(contents)
    except Exception as e:
        raise HTTPException(status_code=500, detail={"error": "save_failed", "message": str(e)})

    await task_store.create(task_id, {
        "client_request_id": client_request_id,
        "profile_hint": profile_hint,
        "audio_path": str(audio_path),
        "status": TaskStatus.ACCEPTED
    })

    asyncio.create_task(process_task(task_id))

    return {
        "task_id": task_id,
        "status": TaskStatus.ACCEPTED,
        "client_request_id": client_request_id,
        "created_at": datetime.now(timezone.utc).isoformat()
    }


@app.get("/v1/voice-tasks/{task_id}")
async def get_voice_task(task_id: str, authorization: Optional[str] = Header(None)):
    verify_secret(authorization)
    task = await task_store.get(task_id)
    if not task:
        raise HTTPException(status_code=404, detail="Task not found")
    return task


@app.post("/v1/devices/push-token")
async def register_push_token(
    request: PushTokenRequest,
    authorization: Optional[str] = Header(None)
):
    verify_secret(authorization)
    device = await device_store.register(
        request.device_id, request.push_token, request.platform
    )
    return {"status": "registered", "device_id": device["device_id"], "registered_at": device["registered_at"]}


@app.get("/health")
async def health_check():
    return {
        "status": "ok",
        "timestamp": datetime.now(timezone.utc).isoformat(),
        "whisper_loaded": _whisper_model is not None
    }


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=config.PORT)
