# Contributing to OpenUltron

Thanks for considering a contribution.

## Ways to contribute

- Fork the repository and create a focused feature or fix branch.
- Open an issue describing bugs, ideas, or design proposals.
- Submit a pull request with a clear summary and verification notes.
- Adapt your own fork; the MIT License allows independent modifications.

## Development rules

- Never commit API keys, tokens, passwords, personal data, or real user conversation logs.
- Keep provider credentials in environment variables.
- Prefer small, reviewable changes with tests.
- Do not add hidden monitoring, covert device control, or actions that bypass Android permissions.
- Consequential operations (repository writes, deployments, device actions) must remain visible and require explicit user approval.
- Document new environment variables and API endpoints.
- Keep backend tests and Ruff checks passing. Android changes should build with `gradle :app:assembleDebug`.

## Pull requests

Include:
1. What changed and why.
2. How it was tested.
3. Any configuration or migration steps.
4. Known limitations.

By submitting a contribution, you agree that it is provided under the repository's MIT License.
