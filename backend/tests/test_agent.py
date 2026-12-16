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
