# OpenUltron backend

## Requirements

- Python 3.11+

## Run locally

From the `backend/` directory:

```bash
python -m venv .venv
# Activate the virtual environment for your operating system.
pip install -e ".[dev]"
cp .env.example .env
uvicorn openultron.main:app --reload
```

Open `/health` to check the service.

Do not commit real API keys or database credentials.
