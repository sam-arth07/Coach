# Review learnings

What past pull requests taught the reviewer. Every review reads this list, and it is
updated when a pull request closes. You can edit, add or delete lines by hand.

- **L1** Ranked lists: check that no later filter or sort step re-sorts a list that already comes in ranked order, because that silently discards the ranking. (PR #4)
- **L2** Compose screens: a missing rating is `null` and shows as "not yet rated". Do not turn it into `0.0`, which shows a false zero. (PR #5)
- **L3** View models: an index sent by the UI can be stale after a fast second tap. Guard it before `removeAt` or a direct lookup. (PR #3)
- **L4** Repositories: a read made for a statistic or a badge must not have side effects, such as marking messages as read. (PR #6)
- **L5** Accessibility: an icon next to text that says the same thing takes `contentDescription = null`, or screen readers announce it twice. (PR #6)
- **L6** CI review workflow (`.github/workflows/claude-review.yml`): a same-repository pull request that edits workflows can set the `Claude review` status itself. This is a known, accepted limit, because only people with push access can do it and they can also merge, so do not report it unless a change opens it to someone without push access. (PR #10)
- **L7** CI review workflow (`.github/workflows/claude-review.yml`): `allowed_bots` is deliberately left empty, so a bot's push to a person's pull request gets no review until the workflow is run by hand. Do not report this while it fails safe (no green status) and no bot pushes to the pull request branches. (PR #10)
