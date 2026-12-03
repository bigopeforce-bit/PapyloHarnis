# Device tips (BestBuddy patterns merged)

These are practical patterns for reliable Android device control. Treat them as heuristics, not commands; verify on the live screen.

## Observe-act-verify loop
- Read the screen before acting; after every tap/swipe/type, read the screen again before the next step. Element coordinates and UI change after each action.
- Prefer `device_screen` (UI hierarchy/text) over `device_screenshot`. Use screenshots for images, maps, games, canvas or when text is insufficient.
- If an action appears to do nothing, do not repeat it blindly. Read/screenshot, try a different path (different element, scroll, close overlay), and after two failed attempts report what you see. For sends/posts/payments, check whether it already went through before retrying.

## UI state cues
- "covered by..." / overlays: close keyboard (`device_input key back`) or dismiss dialog before tapping underneath.
- Disabled buttons usually mean a required field or prerequisite is missing; fix the cause first.
- Error text/toasts explain failures; read them and adjust instead of retrying the same action.
- To type: tap the field first, then `device_input action=text`. Use the app's send/submit button unless you have verified Enter submits.

## Safety and confirmations
- Confirm before outward-facing or hard-to-undo actions: sending, posting, commenting, emailing, buying, paying, deleting, changing settings. Confirm the whole plan, not just the last step (e.g., cancel then rebook).
- Never send/post/pay twice. Before retrying after timeout/failure, check the screen/history/confirmation. If uncertain, ask the user.
- Never enter passwords, one-time codes, or payment details. Ask the user to do it; `device_wait`/`device_screen` can confirm when done.
- Stop and ask if unexpected login/payment/permission/secure screens appear.

## Waiting and recovery
- Use `device_wait` for fixed pauses or for text appear/disappear; prefer condition waits over long guesses.
- Use `device_find` when you know the label but not coordinates; scroll direction narrows search.
- After opening URLs/apps, verify with `device_screen` before claiming success. `device_input open_app` already verifies foreground; still read screen for the expected UI.
- If the user took over the phone, paused, or denied an action, do not work around it; wait or ask.

## O2OAgent-specific notes
- Device tools prefer the AccessibilityService when connected; `device_screenshot` still needs a privileged shell. Report backend limitations plainly.
- `read_logcat`/`o2o_crash_log` are for diagnosing O2OAgent itself; load `o2oagent-self-debug` on self-tool failures.
