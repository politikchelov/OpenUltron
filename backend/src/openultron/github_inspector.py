import base64
import re
from typing import Any

import httpx

_REPOSITORY_RE = re.compile(r"^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$")
_ALLOWED_SUFFIXES = {".py", ".md", ".toml", ".yml", ".yaml", ".json", ".ts", ".tsx", ".js", ".jsx", ".html", ".css"}
_BLOCKED_PARTS = {".git", ".github", "node_modules", ".venv", "venv", "__pycache__", "dist", "build"}


class GitHubInspectionError(Exception):
    pass


def validate_repository_name(repository: str) -> str:
    value = repository.strip()
    if not _REPOSITORY_RE.fullmatch(value) or ".." in value:
        raise ValueError("Repository must use the owner/name format.")
    return value


def is_inspectable_path(path: str) -> bool:
    parts = path.split("/")
    name = parts[-1].lower()
    if any(part.lower() in _BLOCKED_PARTS for part in parts):
        return False
    if name.startswith(".env") or name in {"id_rsa", "id_ed25519"}:
        return False
    return any(name.endswith(suffix) for suffix in _ALLOWED_SUFFIXES)


def _decode_content(payload: dict[str, Any]) -> str:
    if payload.get("encoding") != "base64" or not isinstance(payload.get("content"), str):
        return ""
    try:
        return base64.b64decode(payload["content"]).decode("utf-8", errors="replace")
    except (ValueError, TypeError):
        return ""


async def inspect_github_repository(
    repository: str,
    token: str | None = None,
    max_files: int = 12,
    max_context_chars: int = 36_000,
) -> dict[str, Any]:
    repository = validate_repository_name(repository)
    headers = {"Accept": "application/vnd.github+json", "X-GitHub-Api-Version": "2022-11-28"}
    if token:
        headers["Authorization"] = f"Bearer {token}"

    async with httpx.AsyncClient(
        base_url="https://api.github.com", headers=headers, timeout=20.0, follow_redirects=False
    ) as client:
        try:
            repo_response = await client.get(f"/repos/{repository}")
            repo_response.raise_for_status()
            metadata = repo_response.json()
            branch = metadata["default_branch"]
            tree_response = await client.get(
                f"/repos/{repository}/git/trees/{branch}", params={"recursive": "1"}
            )
            tree_response.raise_for_status()
            tree = tree_response.json()
        except (httpx.HTTPError, KeyError, ValueError) as exc:
            status = getattr(getattr(exc, "response", None), "status_code", None)
            if status == 404:
                raise GitHubInspectionError("Repository not found or access is not permitted.") from exc
            if status in (401, 403):
                raise GitHubInspectionError("GitHub access denied. Check repository permissions and rate limits.") from exc
            raise GitHubInspectionError("GitHub could not be reached or returned an invalid response.") from exc

        if tree.get("truncated"):
            raise GitHubInspectionError("Repository tree is too large for a complete inspection.")
        candidates = [
            item for item in tree.get("tree", [])
            if item.get("type") == "blob"
            and isinstance(item.get("path"), str)
            and is_inspectable_path(item["path"])
            and int(item.get("size") or 0) <= 24_000
        ]
        priority = ("README", "pyproject.toml", "package.json", "main.py", "settings.py", "agent.py")
        candidates.sort(key=lambda item: (
            0 if any(item["path"].lower().endswith(name.lower()) for name in priority) else 1,
            item["path"].count("/"),
            item["path"],
        ))

        selected = []
        remaining = max_context_chars
        for item in candidates[:max_files]:
            path = item["path"]
            try:
                response = await client.get(
                    f"/repos/{repository}/contents/{path}", params={"ref": branch}
                )
                response.raise_for_status()
                source = _decode_content(response.json())
            except (httpx.HTTPError, ValueError):
                continue
            if not source:
                continue
            source = source[:min(8_000, remaining)]
            if not source:
                break
            selected.append({"path": path, "content": source})
            remaining -= len(source)
            if remaining <= 0:
                break

    return {
        "repository": repository,
        "default_branch": branch,
        "description": metadata.get("description"),
        "private": bool(metadata.get("private")),
        "files_inspected": len(selected),
        "files": selected,
    }


async def fetch_selected_repository_files(
    repository: str,
    paths: list[str],
    token: str | None = None,
    max_files: int = 5,
    max_total_chars: int = 24_000,
) -> dict[str, Any]:
    repository = validate_repository_name(repository)
    if not paths or len(paths) > max_files:
        raise ValueError(f"Select between 1 and {max_files} files.")
    clean_paths = []
    for path in paths:
        normalized = path.strip().lstrip("/")
        if not normalized or "\\" in normalized or normalized.startswith("../") or "/../" in normalized:
            raise ValueError("Invalid repository file path.")
        if not is_inspectable_path(normalized):
            raise ValueError(f"File type or path is not allowed for inspection: {normalized}")
        if normalized not in clean_paths:
            clean_paths.append(normalized)

    headers = {"Accept": "application/vnd.github+json", "X-GitHub-Api-Version": "2022-11-28"}
    if token:
        headers["Authorization"] = f"Bearer {token}"

    files = []
    remaining = max_total_chars
    async with httpx.AsyncClient(
        base_url="https://api.github.com", headers=headers, timeout=20.0, follow_redirects=False
    ) as client:
        try:
            repo_response = await client.get(f"/repos/{repository}")
            repo_response.raise_for_status()
            metadata = repo_response.json()
            branch = metadata["default_branch"]
            for path in clean_paths:
                response = await client.get(
                    f"/repos/{repository}/contents/{path}", params={"ref": branch}
                )
                response.raise_for_status()
                payload = response.json()
                if payload.get("type") != "file" or int(payload.get("size") or 0) > 24_000:
                    raise GitHubInspectionError(f"File cannot be safely inspected: {path}")
                source = _decode_content(payload)
                if not source:
                    raise GitHubInspectionError(f"File content was unavailable: {path}")
                source = source[:min(12_000, remaining)]
                files.append({"path": path, "content": source, "sha": payload.get("sha")})
                remaining -= len(source)
                if remaining <= 0:
                    break
        except (httpx.HTTPError, KeyError, ValueError) as exc:
            status = getattr(getattr(exc, "response", None), "status_code", None)
            if status == 404:
                raise GitHubInspectionError("Repository or selected file was not found, or access is not permitted.") from exc
            if status in (401, 403):
                raise GitHubInspectionError("GitHub access denied. Check repository permissions and rate limits.") from exc
            if isinstance(exc, GitHubInspectionError):
                raise
            raise GitHubInspectionError("GitHub could not retrieve the selected files.") from exc

    return {
        "repository": repository,
        "default_branch": branch,
        "files": files,
    }
