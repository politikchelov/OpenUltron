from openultron import memory_store


def test_memory_can_be_saved_listed_and_deleted(tmp_path, monkeypatch) -> None:
    from openultron.settings import settings

    monkeypatch.setattr(settings, "memory_db_path", str(tmp_path / "memory.sqlite3"))
    saved = memory_store.save_memory("preferred_language", "Russian")
    assert saved["key"] == "preferred_language"
    assert saved["value"] == "Russian"
    assert memory_store.list_memories()[0]["value"] == "Russian"
    assert memory_store.delete_memory("preferred_language") is True
    assert memory_store.delete_memory("preferred_language") is False
    assert memory_store.list_memories() == []


def test_memory_upsert_replaces_existing_value(tmp_path, monkeypatch) -> None:
    from openultron.settings import settings

    monkeypatch.setattr(settings, "memory_db_path", str(tmp_path / "memory.sqlite3"))
    memory_store.save_memory("project", "old")
    memory_store.save_memory("project", "OpenUltron")
    items = memory_store.list_memories()
    assert len(items) == 1
    assert items[0]["value"] == "OpenUltron"
