import pytest

from openultron.github_writer import validate_approved_changes

VALID_SHA = "a" * 40


def test_approved_changes_require_exact_confirmation() -> None:
    with pytest.raises(ValueError, match="Explicit confirmation"):
        validate_approved_changes(
            [{"path": "src/app.py", "base_sha": VALID_SHA, "content": "print('ok')"}],
            "yes",
        )


def test_approved_changes_reject_secrets_and_traversal() -> None:
    for path in (".env", "../secret.py", "src/../secret.py", ".github/workflows/test.yml", "src\\\\app.py"):
        with pytest.raises(ValueError):
            validate_approved_changes(
                [{"path": path, "base_sha": VALID_SHA, "content": "x"}],
                "APPLY TO NEW BRANCH",
            )


def test_approved_changes_require_valid_sha_and_unique_paths() -> None:
    with pytest.raises(ValueError, match="valid base blob SHA"):
        validate_approved_changes(
            [{"path": "src/app.py", "base_sha": "bad", "content": "x"}],
            "APPLY TO NEW BRANCH",
        )
    duplicate = [
        {"path": "src/app.py", "base_sha": VALID_SHA, "content": "x"},
        {"path": "src/app.py", "base_sha": VALID_SHA, "content": "y"},
    ]
    with pytest.raises(ValueError, match="Duplicate"):
        validate_approved_changes(duplicate, "APPLY TO NEW BRANCH")


def test_approved_changes_accept_safe_file() -> None:
    validate_approved_changes(
        [{"path": "src/app.py", "base_sha": VALID_SHA, "content": "print('ok')"}],
        "APPLY TO NEW BRANCH",
    )
