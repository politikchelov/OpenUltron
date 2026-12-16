from openultron.agent import SYSTEM_PROMPT, build_plan_messages


def test_plan_messages_include_task_and_context() -> None:
    messages = build_plan_messages("Add login", "FastAPI backend")
    assert messages[0].role == "system"
    assert messages[1].role == "user"
    assert "Add login" in messages[1].content
    assert "FastAPI backend" in messages[1].content


def test_agent_is_planning_only_and_requires_approval() -> None:
    assert "Keep this as a plan only" in SYSTEM_PROMPT
    assert "explicit user approval" in SYSTEM_PROMPT
    assert "covert monitoring" in SYSTEM_PROMPT


def test_diff_messages_request_reviewable_patch_and_require_approval() -> None:
    from openultron.agent import DIFF_SYSTEM_PROMPT, build_diff_messages

    messages = build_diff_messages("Add a health endpoint test", "FILE: tests/test_api.py")
    assert messages[0].role == "system"
    assert messages[1].role == "user"
    assert "unified diff" in DIFF_SYSTEM_PROMPT
    assert "separate explicit user confirmation" in DIFF_SYSTEM_PROMPT
    assert "Add a health endpoint test" in messages[1].content
