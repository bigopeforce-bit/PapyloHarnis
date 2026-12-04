---
name: o2oagent-self
description: Change O2OAgent's own source, prompts, skills or branding, then rebuild and install the APK. Use when the user asks to change the app itself, fix a bug in it, add a feature to it, make it write its own code, or make it work/fix itself.
category: repo
---

# O2OAgent self-build / self-fix

O2OAgent can edit its own source, test it, rebuild it, install it, and fix regressions. Treat the user's request as permission to edit the source, but confirm before pushing, triggering CI, or installing.

## When to use
- The user asks to change O2OAgent itself: features, prompts, skills, branding, update behavior, or a bug in the app
- The user says "write your own code", "improve yourself", "change your own behavior", "fix yourself", or "make it work"

## When not to use
- Ordinary code in the user's workspace — use the normal coding flow instead
- Only a UI mockup or concept — use create_artifact

## 1. Get a checkout
1. `env_status`. If the Linux environment is not ready, ask the user to install it with the card the app offers; do not pretend a checkout is possible without shell.
2. In a shell-backed workspace, check whether `o2oagent-source` already exists first (`list_dir` or `git_status` inside it) and reuse it if so; never clone twice. Otherwise clone the source (public anonymous HTTPS works):
   `git clone https://github.com/bigopeforce-bit/PapyloHarnis.git o2oagent-source`
   Then work only inside `o2oagent-source`. Save its path in workspace memory (or a short note) so later runs find the same checkout.
3. If the workspace cannot run shell at all, use `github_file` / `github_api` to read files and `write_file` for edits, but say plainly that rebuilding still needs a shell-backed workspace.

## 2. Edit carefully
- Explore with `list_dir`, `grep`, `read_file` before editing. Prefer `edit_file` for targeted changes.
- Keep these unless the user explicitly asks to change them: package IDs `com.androidharness.app` / `com.androidharness.app.debug`, the committed stable key `signing-keys/debug.keystore`, external release/update URLs, and protocol identifiers such as the OAuth `agent_name_hint` = `AndroidHarness`.
- Keep the O2OAgent label, icon and user-facing strings O2OAgent. Update `app/build.gradle.kts` `versionCode` / `versionName` for every source change.
- Add or update unit tests for behavior changes. For self-fixes, reproduce the failure first (test, log, or build error), then patch the smallest real cause.

## 3. Verify locally when possible
- Run targeted checks first when feasible (JVM unit tests/compile) before pushing. On-device full Gradle can OOM; if it does, report that and use CI.
- For runtime/app bugs, inspect `o2o_crash_log`, `read_logcat`, and `device_screen` before changing code. Load `o2oagent-self-debug` when the failure is inside O2OAgent itself.

## 4. Rebuild with CI
Local Gradle on this phone can run out of memory. GitHub Actions is the reliable route.
1. `git_status`, `git_diff`, then `git_commit` with a sentence explaining why.
2. Confirm with the user before `git_push` (outward-facing). Work on a feature branch unless they asked for `main` directly.
3. A GitHub token must be configured in Settings → GitHub for `gh` in shell to work; `env_status` reports it. If missing, ask the user to sign in there.
4. Trigger the debug build explicitly: `gh workflow run nightly.yml --repo bigopeforce-bit/PapyloHarnis --ref <branch>`. Use `workflow_dispatch` — a push-triggered run can be auto-cancelled by concurrency. If the `gh` CLI is unavailable, call `http_request` with method `POST`, url `https://api.github.com/repos/bigopeforce-bit/PapyloHarnis/actions/workflows/nightly.yml/dispatches`, and body `{"ref":"<branch>"}`; the GitHub token is attached automatically for api.github.com. A 204 means it started.
5. Watch it: `gh run watch <run-id> --repo bigopeforce-bit/PapyloHarnis --interval 30 --exit-status`. Without `gh`, poll `/repos/bigopeforce-bit/PapyloHarnis/actions/runs/<run-id>` with `github_api` until `status` is `completed` and `conclusion` is `success`. Only proceed on success.
6. Download the APK with `gh run download <run-id> --repo bigopeforce-bit/PapyloHarnis`. If that fails, get the artifact id from `gh api repos/bigopeforce-bit/PapyloHarnis/actions/runs/<run-id>/artifacts`, then request `gh api repos/bigopeforce-bit/PapyloHarnis/actions/artifacts/<id>/zip --verbose` and grab the `Location:` header as a fresh SAS URL; download it immediately with `curl -L` and unzip. Without `gh`, use `http_request` GET on that `/actions/artifacts/<id>/zip` path and read the `Location` header the same way. SAS URLs expire fast.

## 5. Verify before installing
1. `aapt dump badging <apk>`: check package `com.androidharness.app.debug`, the new versionCode/versionName, and label `O2OAgent`.
2. `apksigner verify --print-certs <apk> | grep SHA-256` must match `keytool -list -v -keystore signing-keys/debug.keystore -storepass android | grep SHA256`. A different key means the install will need an uninstall; stop and tell the user.
3. Install only after confirmation. With Shizuku/root use `pm install -r <apk>` and check for `Success`. Otherwise copy the APK into Downloads and ask the user to tap Install; never claim it is installed until they confirm.
4. Launch it and check that the change works. If it crashes or a tool fails, load the o2oagent-self-debug skill immediately and fix that too. For a change to the app's own configuration rather than its source, use app_settings_list / app_settings_find and app_settings_change instead of editing DataStore keys by hand; verify the result with app_settings_list.

## Pitfalls
- Never trigger CI twice for the same commit "just in case" — check the run status first.
- Never replace the committed debug keystore or invent a different signature.
- Never push without asking, and never install an unverified APK.
- If a build or download fails, report the real error instead of claiming the app updated itself.

## Verification
A committed source change, a successful CI run, an APK with the expected version/label/signature, and a confirmed install/launch.
