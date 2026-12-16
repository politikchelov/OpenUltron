import base64
import re
import secrets
from typing import Any

import httpx

from openultron.github_inspector import (
    GitHubInspectionError,
    is_inspectable_path,
    validate_repository_name,
)

_APPROVAL_PHRASE = "APPLY TO NEW BRANCH"
_SHA_RE = re.compile(r"^[0-9a-f]{40}$")


class GitHubWriteError(Exception):
    pass


def validate_approved_changes(changes: list[dict[str, Any]], confirmation: str) -> None:
    if confirmation != _APPROVAL_PHRASE:
        raise ValueError(f"Explicit confirmation required: type '{_APPROVAL_PHRASE}'.")
    if not changes or len(changes) > 5:
        raise ValueError("Submit between 1 and 5 file changes.")
    seen: set[str] = set()
    for change in changes:
        path = change.get("path", "").strip().lstrip("/")
        if not path or "\\\\" in path or ".." in path.split("/") or not is_inspectable_path(path):
            raise ValueError(f"File path is not allowed: {path or '(empty)'}")
        if path in seen:
            raise ValueError(f"Duplicate file path: {path}")
        seen.add(path)
        if not isinstance(change.get("content"), str) or len(change["content"]) > 100_000:
            raise ValueError(f"Invalid or oversized file content: {path}")
        if not isinstance(change.get("base_sha"), str) or not _SHA_RE.fullmatch(change["base_sha"]):
            raise ValueError(f"A valid base blob SHA is required for: {path}")


async def apply_changes_as_pull_request(
    repository: str,
    base_branch: str,
    changes: list[dict[str, Any]],
    confirmation: str,
    token: str | None,
) -> dict[str, Any]:
    repository = validate_repository_name(repository)
    validate_approved_changes(changes, confirmation)
    if not token:
        raise GitHubWriteError("GitHub write access is not configured. Set GITHUB_TOKEN with Contents and Pull requests permissions.")

    headers = {
        "Accept": "application/vnd.github+json",
        "Authorization": f"Bearer {token}",
        "X-GitHub-Api-Version": "2022-11-28",
    }
    branch = f"openultron/approved-{secrets.token_hex(4)}"

    async with httpx.AsyncClient(
        base_url="https://api.github.com",
        headers=headers,
        timeout=30.0,
        follow_redirects=False,
    ) as client:
        try:
            repo_response = await client.get(f"/repos/{repository}")
            repo_response.raise_for_status()
            metadata = repo_response.json()
            if metadata.get("archived"):
                raise GitHubWriteError("Archived repositories cannot receive changes.")
            if base_branch != metadata.get("default_branch"):
                raise GitHubWriteError("Only the current default branch can be used as the PR base.")
            ref_response = await client.get(f"/repos/{repository}/git/ref/heads/{base_branch}")
            ref_response.raise_for_status()
            base_sha = ref_response.json()["object"]["sha"]

            # Check every expected blob SHA before creating the branch or writing anything.
            for change in changes:
                path = change["path"].strip().lstrip("/")
                file_response = await client.get(
                    f"/repos/{repository}/contents/{path}", params={"ref": base_branch}
                )
                file_response.raise_for_status()
                current = file_response.json()
                if current.get("type") != "file" or current.get("sha") != change["base_sha"]:
                    raise GitHubWriteError(f"Base file changed since proposal: {path}. Generate a fresh proposal.")

            branch_response = await client.post(
                f"/repos/{repository}/git/refs",
                json={"ref": f"refs/heads/{branch}", "sha": base_sha},
            )
            branch_response.raise_for_status()

            for change in changes:
                path = change["path"].strip().lstrip("/")
                current_response = await client.get(
                    f"/repos/{repository}/contents/{path}", params={"ref": branch}
                )
                current_response.raise_for_status()
                current = current_response.json()
                payload = {
                    "message": f"OpenUltron: approved change to {path}",
                    "content": base64.b64encode(change["content"].encode("utf-8")).decode("ascii"),
                    "sha": current["sha"],
                    "branch": branch,
                }
                update_response = await client.put(
                    f"/repos/{repository}/contents/{path}", json=payload
                )
                update_response.raise_for_status()

            pr_response = await client.post(
                f"/repos/{repository}/pulls",
                json={
                    "title": "OpenUltron: approved code changes",
                    "body": (
                        "This pull request was created by OpenUltron after an explicit "
                        "approval request. It targets a separate branch and has not been merged.\n\n"
                        "Please review the diff and run the project's checks before merging."
                    ),
                    "head": branch,
                    "base": base_branch,
                    "draft": True,
                },
            )
            pr_response.raise_for_status()
            pr = pr_response.json()
            return {
                "repository": repository,
                "branch": branch,
                "pull_request_number": pr["number"],
                "pull_request_url": pr["html_url"],
                "state": pr["state"],
                "merged": bool(pr.get("merged", False)),
                "changed_files": len(changes),
            }
        except GitHubWriteError:
            raise
        except httpx.HTTPStatusError as exc:
            status = exc.response.status_code
            if status in (401, 403):
                raise GitHubWriteError("GitHub denied the write. Check token permissions and repository rules.") from exc
            if status == 404:
                raise GitHubWriteError("Repository, branch, or file was not found, or access is not permitted.") from exc
            raise GitHubWriteError(f"GitHub API rejected the operation (HTTP {status}).") from exc
        except (httpx.HTTPError, KeyError, ValueError) as exc:
            raise GitHubWriteError("GitHub request failed; no pull request was confirmed.") from exc
