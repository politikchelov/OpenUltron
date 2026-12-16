import pytest

from openultron.github_inspector import (
    is_inspectable_path,
    validate_repository_name,
)


def test_validate_repository_name() -> None:
    assert validate_repository_name("octocat/hello-world") == "octocat/hello-world"


@pytest.mark.parametrize("value", ["", "octocat", "../secret/repo", "owner/name/extra", "owner/.."])
def test_reject_invalid_repository_name(value: str) -> None:
    with pytest.raises(ValueError):
        validate_repository_name(value)


def test_secret_and_dependency_paths_are_excluded() -> None:
    assert not is_inspectable_path(".env")
    assert not is_inspectable_path("backend/.env.production")
    assert not is_inspectable_path("node_modules/pkg/index.js")
    assert not is_inspectable_path(".github/workflows/deploy.yml")


def test_source_and_documentation_files_are_allowed() -> None:
    assert is_inspectable_path("backend/main.py")
    assert is_inspectable_path("README.md")
    assert is_inspectable_path("src/App.tsx")
