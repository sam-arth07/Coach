# Review learnings

What past pull requests taught the reviewer. Every review reads this list, and it is
updated when a pull request closes. You can edit, add or delete lines by hand.

- **L1** Ranked lists: check that no later filter or sort step re-sorts a list that already comes in ranked order, because that silently discards the ranking. (PR #4)
- **L2** Compose screens: a missing rating is `null` and shows as "not yet rated". Do not turn it into `0.0`, which shows a false zero. (PR #5)
- **L3** View models: an index sent by the UI can be stale after a fast second tap. Guard it before `removeAt` or a direct lookup. (PR #3)
- **L4** Repositories: a read made for a statistic or a badge must not have side effects, such as marking messages as read. (PR #6)
- **L5** Accessibility: an icon, photo or avatar next to text that already says the same thing, such as a coach's photo above their name on a card, takes `contentDescription = null`, or TalkBack and VoiceOver announce it twice.
- **L7** CI review workflows (`.github/workflows/claude-review*.yml`): `allowed_bots` deliberately lists only `github-actions[bot]`, so that `claude-review-bots.yml` can start reviews of bot-authored pull requests from the default branch; another bot's push to a person's pull request gets no review until the workflow is run by hand. Do not report this while it fails safe (no green status) and no bot pushes to people's pull request branches.
- **L8** Repositories and cached account data: a failed fetch must not count as loaded, and a save built by copying the cached object must wait for, or refuse without, a successful fetch for the current person (`AccountScoped` does this). Otherwise one offline launch lets a later save overwrite the server profile with blank defaults. (PR #7)
- **L9** Navigation and view models: a screen still on the back stack keeps its ViewModel, including through `resetTo` to the same route, so session-derived state such as guest or role must be collected from `SessionManager.state`, not read once at creation. A guest who signed in otherwise stayed on a guest home with no way to reach their profile. (PR #7)
- **L10** Repositories and screen loading states: when a flow is keyed on `SessionManager.userIdAs(role)`, the null case must give an empty or signed-out result, not loading, because guests can open screens such as Queries and would otherwise see a loading shimmer that never ends. (PR #22)
- **L11** Compose screens: when a view model ignores an intent while a request is in flight, such as Cancel on a dialog that is submitting, disable the matching button (`enabled = !isSubmitting`). Otherwise it looks active and does nothing on a slow connection. (PR #24)
- **L12** Navigation and view models: `App.kt` collects a screen's `effect` only while that screen is shown, and the flow has no replay, so an effect emitted after a suspend call is lost if the user has opened another screen meanwhile. When a result must not be missed, announce it from a process-lived owner that buffers it and is followed from the navigation root (as `SessionManager.roleSwitches` is), or stop the user leaving until the call finishes. (PR #28)
