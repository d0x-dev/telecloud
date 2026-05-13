import asyncio
import json
import os
import threading
import traceback
from typing import Optional

from telethon import TelegramClient, types, utils
from telethon.errors import SessionPasswordNeededError
import telethon.sync  # noqa: F401 – registers synchronous variants on client

# ── Module-level state ────────────────────────────────────────────────────────
_base_dir: Optional[str] = None
_client: Optional[TelegramClient] = None
_api_id: Optional[int] = None
_api_hash: Optional[str] = None
_phone: Optional[str] = None

_loop = asyncio.new_event_loop()
_lock = threading.RLock()


# ── Helpers ───────────────────────────────────────────────────────────────────

def _reply(**kwargs) -> str:
    return json.dumps(kwargs, ensure_ascii=False)


def _error(exc: Exception) -> str:
    return _reply(ok=False, error=str(exc), traceback=traceback.format_exc())


def _bind_loop() -> None:
    """
    Attach our dedicated event loop to the current thread.
    Must be called at the top of EVERY public function because Chaquopy
    dispatches calls on a pool thread ('Dummy-N') that has no loop by default.
    """
    asyncio.set_event_loop(_loop)


def _session_path() -> str:
    if not _base_dir:
        raise RuntimeError("Python bridge is not configured – call configure() first")
    return os.path.join(_base_dir, "telegram_user")


def _media_dir() -> str:
    if not _base_dir:
        raise RuntimeError("Python bridge is not configured")
    path = os.path.join(_base_dir, "telegram_media")
    os.makedirs(path, exist_ok=True)
    return path


def _profile_dir() -> str:
    if not _base_dir:
        raise RuntimeError("Python bridge is not configured")
    path = os.path.join(_base_dir, "telegram_profiles")
    os.makedirs(path, exist_ok=True)
    return path


def _ensure_client(api_id=None, api_hash=None) -> TelegramClient:
    global _client, _api_id, _api_hash
    _bind_loop()
    if api_id is not None:
        _api_id = int(api_id)
    if api_hash is not None:
        _api_hash = str(api_hash)
    if not _api_id or not _api_hash:
        raise RuntimeError("Telegram API ID and API hash are required")
    if _client is None:
        _client = TelegramClient(_session_path(), _api_id, _api_hash, loop=_loop)
    if not _client.is_connected():
        _client.connect()
    return _client


def _entity_from_marked_id(peer_id: str):
    real_id, peer_type = utils.resolve_id(int(peer_id))
    return _ensure_client().get_entity(peer_type(real_id))


def _safe_profile_photo(client, entity, name: str) -> str:
    try:
        safe = "".join(ch if ch.isalnum() else "_" for ch in str(utils.get_peer_id(entity)))
        return client.download_profile_photo(entity, file=os.path.join(_profile_dir(), safe)) or ""
    except Exception:
        return ""


def _can_send(entity) -> bool:
    if isinstance(entity, types.ChatForbidden):
        return False
    if isinstance(entity, types.ChannelForbidden):
        return False
    if isinstance(entity, types.User):
        return not getattr(entity, "bot", False)
    if isinstance(entity, types.Chat):
        return True
    if isinstance(entity, types.Channel):
        if getattr(entity, "broadcast", False):
            rights = getattr(entity, "admin_rights", None)
            return bool(getattr(entity, "creator", False) or getattr(rights, "post_messages", False))
        banned = getattr(entity, "default_banned_rights", None)
        return not bool(getattr(banned, "send_messages", False))
    return True


def _thumb_dir() -> str:
    path = os.path.join(_base_dir, "thumbs")
    os.makedirs(path, exist_ok=True)
    return path


def _media_type(message) -> str:
    if not message.media:
        return ""
    if message.photo:
        return "photo"
    document = getattr(message, "document", None)
    if document:
        for attr in document.attributes:
            if isinstance(attr, types.DocumentAttributeSticker):
                return "sticker"
            if isinstance(attr, types.DocumentAttributeVideo):
                return "video"
            if isinstance(attr, types.DocumentAttributeAudio):
                return "audio"
        mime = getattr(document, "mime_type", "") or ""
        if mime.startswith("image/"):
            return "photo"
        if mime.startswith("video/"):
            return "video"
        if mime.startswith("audio/"):
            return "audio"
        return "document"
    return "document"


def _download_message_media(client, message) -> str:
    if not message.media:
        return ""
    try:
        return client.download_media(message, file=_media_dir()) or ""
    except Exception:
        return ""


def _file_name(path: str) -> str:
    return os.path.basename(path) if path else ""


def _document_name(message) -> str:
    document = getattr(message, "document", None)
    if document:
        for attr in document.attributes:
            if isinstance(attr, types.DocumentAttributeFilename):
                return attr.file_name
    if message.file and message.file.name:
        return message.file.name
    if message.photo:
        return "Photo"
    return "Cloud item"


def _document_size(message) -> int:
    try:
        if message.file and message.file.size:
            return int(message.file.size)
    except Exception:
        pass
    document = getattr(message, "document", None)
    if document:
        return int(getattr(document, "size", 0) or 0)
    return 0


def _download_thumb(client, message) -> str:
    """Downloads the largest available thumbnail for a photo or video message.
    Returns the local path, or empty string on failure. Results are cached by
    message ID so repeated list calls do not re-download."""
    try:
        msg_id = int(message.id)
        cached = os.path.join(_thumb_dir(), f"thumb_{msg_id}_v2.jpg")
        if os.path.exists(cached):
            return cached
        if message.photo:
            # thumb=-1 = largest available thumbnail
            path = client.download_media(
                message,
                file=cached,
                thumb=-1,
            )
            return path or ""
        doc = getattr(message, "document", None)
        if doc:
            thumbs = getattr(doc, "thumbs", None) or []
            if thumbs:
                path = client.download_media(
                    message,
                    file=cached,
                    thumb=-1,
                )
                return path or ""
    except Exception:
        pass
    return ""


def _cloud_item(message) -> dict:
    media_type = _media_type(message)
    return {
        "id": int(message.id),
        "name": _document_name(message),
        "caption": message.message or "",
        "media_type": media_type or "note",
        "size": _document_size(message),
        "date": message.date.isoformat() if message.date else "",
        "thumb_path": "",
    }


# ── Public API ─────────────────────────────────────────────────────────────────

def configure(base_dir: str) -> str:
    """Must be called once at startup with the app's files directory."""
    with _lock:
        global _base_dir
        _bind_loop()
        _base_dir = base_dir
        os.makedirs(_base_dir, exist_ok=True)
        return _reply(ok=True)


def is_authorized(api_id: str, api_hash: str) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client(api_id, api_hash)
            return _reply(ok=True, authorized=client.is_user_authorized())
        except Exception as exc:
            return _error(exc)


def start_login(api_id: str, api_hash: str, phone: str) -> str:
    with _lock:
        global _phone
        _bind_loop()
        try:
            _phone = phone.strip()
            client = _ensure_client(api_id, api_hash)
            if client.is_user_authorized():
                return _reply(ok=True, status="authorized")
            client.send_code_request(_phone)
            return _reply(ok=True, status="code_sent")
        except Exception as exc:
            return _error(exc)


def complete_login(code: str, password: str = "") -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            try:
                client.sign_in(_phone, code.strip())
            except SessionPasswordNeededError:
                if not password:
                    return _reply(ok=True, status="password_required")
                client.sign_in(password=password)
            return _reply(ok=True, status="authorized")
        except Exception as exc:
            return _error(exc)


def load_dialogs(limit: int = 40) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            dialogs = []
            for dialog in client.get_dialogs(limit=int(limit)):
                entity = dialog.entity
                marked_id = utils.get_peer_id(entity)
                last_msg = (
                    dialog.message.message
                    if dialog.message and dialog.message.message
                    else ""
                )
                dialogs.append({
                    "id":           str(marked_id),
                    "title":        dialog.name or "Unknown",
                    "last_message": last_msg,
                    "unread":       int(dialog.unread_count or 0),
                    "kind":         entity.__class__.__name__,
                    "photo_path":   "",
                    "can_send":     _can_send(entity),
                })
            return _reply(ok=True, dialogs=dialogs)
        except Exception as exc:
            return _error(exc)


def load_messages(peer_id: str, limit: int = 50) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            entity = _entity_from_marked_id(peer_id)
            messages = []
            downloaded_media = 0
            for msg in reversed(client.get_messages(entity, limit=int(limit))):
                sender_name = ""
                if msg.sender:
                    sender_name = (
                            getattr(msg.sender, "first_name", None)
                            or getattr(msg.sender, "title", None)
                            or getattr(msg.sender, "username", None)
                            or ""
                    )
                media_type = _media_type(msg)
                media_path = ""
                if media_type in ("photo", "sticker") and downloaded_media < 8:
                    media_path = _download_message_media(client, msg)
                    if media_path:
                        downloaded_media += 1
                text = msg.message or ""
                if not text and media_type == "document":
                    text = _file_name(media_path)
                messages.append({
                    "id":                int(msg.id),
                    "text":              text,
                    "out":               bool(msg.out),
                    "sender":            sender_name,
                    "date":              msg.date.isoformat() if msg.date else "",
                    "media_type":        media_type,
                    "media_path":        media_path,
                    "sender_photo_path": _safe_profile_photo(client, msg.sender, sender_name) if msg.sender else "",
                })
            return _reply(ok=True, messages=messages)
        except Exception as exc:
            return _error(exc)


def send_message(peer_id: str, text: str) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            entity = _entity_from_marked_id(peer_id)
            msg = client.send_message(entity, text)
            return _reply(ok=True, message_id=int(msg.id))
        except Exception as exc:
            return _error(exc)


def send_file(peer_id: str, file_path: str, caption: str = "") -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            entity = _entity_from_marked_id(peer_id)
            msg = client.send_file(entity, file_path, caption=caption or None)
            return _reply(ok=True, message_id=int(msg.id))
        except Exception as exc:
            return _error(exc)


def upload_cloud_file(file_path: str, caption: str = "", progress_callback=None) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            _last_pct = [-1]  # mutable container for closure
            def cb(current, total):
                if progress_callback is not None and total > 0:
                    pct = int(current * 100 / total)
                    # Fire callback only when percentage changes by >=5% to reduce JNI overhead
                    if pct >= _last_pct[0] + 5 or pct >= 100:
                        _last_pct[0] = pct
                        try:
                            progress_callback(int(current), int(total))
                        except Exception:
                            pass
            msg = client.send_file("me", file_path, caption=caption or None, progress_callback=cb)
            return _reply(ok=True, item=_cloud_item(msg))
        except Exception as exc:
            return _error(exc)


def upload_cloud_note(text: str) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            msg = client.send_message("me", text)
            return _reply(ok=True, item=_cloud_item(msg))
        except Exception as exc:
            return _error(exc)


def list_cloud_files(limit: int = 200) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            items = []
            total_size = 0
            photos = videos = documents = audio = notes = 0
            for msg in client.get_messages("me", limit=int(limit)):
                item = _cloud_item(msg)  # no thumb here – fast
                if item["media_type"] in ("note", "sticker"):
                    continue
                items.append(item)
                total_size += item["size"]
                if item["media_type"] == "photo":
                    photos += 1
                elif item["media_type"] == "video":
                    videos += 1
                elif item["media_type"] == "audio":
                    audio += 1
                elif item["media_type"] == "note":
                    notes += 1
                else:
                    documents += 1
            return _reply(
                ok=True,
                items=items,
                stats={
                    "count": len(items),
                    "total_size": total_size,
                    "photos": photos,
                    "videos": videos,
                    "documents": documents,
                    "audio": audio,
                    "notes": notes,
                },
            )
        except Exception as exc:
            return _error(exc)


def search_cloud_file(name: str) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            # Search for messages with the exact name in caption
            msgs = client.get_messages("me", search=name)
            for msg in msgs:
                if msg.message == name: # message is the caption for media
                    return _reply(ok=True, exists=True)
            return _reply(ok=True, exists=False)
        except Exception as exc:
            return _error(exc)


def get_all_cloud_captions() -> str:
    """Fetch ALL captions from Saved Messages in one batch.
    Returns a set of caption strings so the caller can do instant local dedup."""
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            captions = []
            # Fetch up to 2000 messages from Saved Messages
            for msg in client.get_messages("me", limit=2000):
                cap = msg.message or ""
                if cap:
                    captions.append(cap)
            return _reply(ok=True, captions=captions)
        except Exception as exc:
            return _error(exc)


def delete_cloud_files(message_ids_json) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            ids = json.loads(message_ids_json)
            ids = [int(mid) for mid in ids]
            client.delete_messages("me", ids)
            return _reply(ok=True)
        except Exception as exc:
            return _error(exc)


def delete_all_cloud_files() -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            deleted_count = 0
            while True:
                msgs = client.get_messages("me", limit=100)
                if not msgs:
                    break
                ids = [msg.id for msg in msgs]
                client.delete_messages("me", ids)
                deleted_count += len(ids)
                if len(msgs) < 100:
                    break
            return _reply(ok=True, deleted_count=deleted_count)
        except Exception as exc:
            return _error(exc)

def download_cloud_file(message_id: str, progress_callback=None) -> str:
    # Phase 1: fetch message metadata (needs lock + loop)
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            msg = client.get_messages("me", ids=int(message_id))
            if not msg:
                raise RuntimeError("Cloud item not found")
        except Exception as exc:
            return _error(exc)

    # Phase 2: handle text notes (fast, no lock needed)
    if not msg.media:
        try:
            name = f"note_{message_id}.txt"
            path = os.path.join(_media_dir(), name)
            with open(path, "w", encoding="utf-8") as fh:
                fh.write(msg.message or "")
            return _reply(ok=True, path=path)
        except Exception as exc:
            return _error(exc)

    # Phase 3: check cache — skip re-downloading already saved files
    try:
        cached_prefix = os.path.join(_media_dir(), f"dl_{message_id}_")
        for fname in os.listdir(_media_dir()):
            if fname.startswith(f"dl_{message_id}_"):
                cached_path = os.path.join(_media_dir(), fname)
                if os.path.exists(cached_path) and os.path.getsize(cached_path) > 0:
                    return _reply(ok=True, path=cached_path)
    except Exception:
        pass

    # Phase 4: actual download — acquire lock again for Telethon I/O
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            dest_dir = _media_dir()
            _last_dl_pct = [-1]
            def cb(current, total):
                if progress_callback is not None and total > 0:
                    pct = int(current * 100 / total)
                    if pct > _last_dl_pct[0]:
                        _last_dl_pct[0] = pct
                        try:
                            progress_callback(int(current), int(total))
                        except Exception:
                            pass
            # Download to a temp path, then rename with message_id prefix for caching
            raw_path = client.download_media(
                msg,
                file=dest_dir,
                progress_callback=cb,
            )
            if raw_path:
                # Rename to include message_id so we can cache-check next time
                ext = os.path.splitext(raw_path)[1]
                cached_path = os.path.join(dest_dir, f"dl_{message_id}_{os.path.basename(raw_path)}")
                if raw_path != cached_path:
                    try:
                        os.rename(raw_path, cached_path)
                        raw_path = cached_path
                    except Exception:
                        pass
            return _reply(ok=True, path=raw_path or "")
        except Exception as exc:
            return _error(exc)


def get_thumb(message_id: str) -> str:
    """Download thumbnail for a single message on demand. Returns path or empty."""
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            msg = client.get_messages("me", ids=int(message_id))
            if not msg:
                return _reply(ok=True, path="")
            path = _download_thumb(client, msg)
            return _reply(ok=True, path=path or "")
        except Exception as exc:
            return _error(exc)


def load_profile(peer_id: str) -> str:
    with _lock:
        _bind_loop()
        try:
            client = _ensure_client()
            entity = _entity_from_marked_id(peer_id)
            full = client.get_entity(entity)
            username = getattr(full, "username", "") or ""
            phone = getattr(full, "phone", "") or ""
            first = getattr(full, "first_name", "") or ""
            last = getattr(full, "last_name", "") or ""
            title = getattr(full, "title", "") or (" ".join(x for x in [first, last] if x).strip())
            about = getattr(full, "about", "") or ""
            participants = getattr(full, "participants_count", 0) or 0
            return _reply(
                ok=True,
                profile={
                    "id": str(utils.get_peer_id(full)),
                    "title": title or username or "Unknown",
                    "username": username,
                    "phone": phone,
                    "about": about,
                    "kind": full.__class__.__name__,
                    "participants": int(participants),
                    "photo_path": _safe_profile_photo(client, full, title or username),
                    "can_send": _can_send(full),
                },
            )
        except Exception as exc:
            return _error(exc)


def logout() -> str:
    with _lock:
        global _client
        _bind_loop()
        try:
            if _client is not None:
                _client.log_out()
                _client.disconnect()
                _client = None
            return _reply(ok=True)
        except Exception as exc:
            return _error(exc)
