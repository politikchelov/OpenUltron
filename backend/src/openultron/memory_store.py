from __future__ import annotations

import sqlite3
from pathlib import Path

from openultron.settings import settings


def _connect() -> sqlite3.Connection:
    path = Path(settings.memory_db_path)
    path.parent.mkdir(parents=True, exist_ok=True)
    connection = sqlite3.connect(path, timeout=10)
    connection.row_factory = sqlite3.Row
    connection.execute(
        """
        CREATE TABLE IF NOT EXISTS memories (
            memory_key TEXT PRIMARY KEY,
            memory_value TEXT NOT NULL,
            updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
        )
        """
    )
    return connection


def list_memories(limit: int = 50) -> list[dict[str, str]]:
    with _connect() as connection:
        rows = connection.execute(
            "SELECT memory_key, memory_value, updated_at FROM memories "
            "ORDER BY updated_at DESC LIMIT ?",
            (limit,),
        ).fetchall()
    return [
        {"key": row["memory_key"], "value": row["memory_value"], "updated_at": row["updated_at"]}
        for row in rows
    ]


def save_memory(key: str, value: str) -> dict[str, str]:
    with _connect() as connection:
        connection.execute(
            """
            INSERT INTO memories (memory_key, memory_value, updated_at)
            VALUES (?, ?, CURRENT_TIMESTAMP)
            ON CONFLICT(memory_key) DO UPDATE SET
                memory_value = excluded.memory_value,
                updated_at = CURRENT_TIMESTAMP
            """,
            (key, value),
        )
        row = connection.execute(
            "SELECT memory_key, memory_value, updated_at FROM memories WHERE memory_key = ?",
            (key,),
        ).fetchone()
    return {"key": row["memory_key"], "value": row["memory_value"], "updated_at": row["updated_at"]}


def delete_memory(key: str) -> bool:
    with _connect() as connection:
        cursor = connection.execute("DELETE FROM memories WHERE memory_key = ?", (key,))
        return cursor.rowcount > 0
