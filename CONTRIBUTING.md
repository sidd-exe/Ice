# Contributing to Ice

You can help without building the app. Reproduce an [open issue](https://github.com/sidd-exe/Ice/issues), check a guide against your phone or suggest a clearer explanation for a confusing setting. Please follow the [code of conduct](CODE_OF_CONDUCT.md).

## Pick the right place

- **Question or bug?** Start with [support](SUPPORT.md). For a security concern, use the [private reporting process](SECURITY.md).
- **Update or crash issue?** Include the installed version, Release or Pre-release preference and failed step. For a crash, review **Settings → Diagnostics** and use the prefilled issue draft.
- **New feature?** [Describe the problem](https://github.com/sidd-exe/Ice/issues/new/choose) before a large change. Include an example of how you would use it between contests.
- **Ready to contribute?** Check the [roadmap](ROADMAP.md) and existing PRs. Leave a comment on the issue to coordinate. Maintainers can assign a milestone.

## Open your first pull request

1. Fork Ice. Clone your fork, replacing `YOUR-USERNAME` below. Use `dev` as the base for normal changes.

   ```sh
   git clone https://github.com/YOUR-USERNAME/Ice.git
   cd Ice
   git remote add upstream https://github.com/sidd-exe/Ice.git
   git fetch upstream
   git switch -c fix/reminder-time upstream/dev
   ```

2. Follow the [setup guide](docs/SETUP.md) and [find the relevant implementation](docs/PROJECT_STRUCTURE.md). Keep the change focused. Explain new behavior in the relevant guide. Put user-visible changes under `## Unreleased` in [CHANGELOG.md](CHANGELOG.md); leave version fields to release preparation.
3. [Verify your change](docs/TESTING.md). For a documentation-only change, check the rendered Markdown, relative links and accurate menu labels. For UI changes include before/after screenshots with personal details removed.
4. Review `git status` and `git diff`. Stage only intended files. Never include keystores, `local.properties`, backups, build outputs or unrelated IDE settings.

   ```sh
   git add -p
   git diff --cached --check
   git commit -m "fix(notifications): respect the selected reminder time"
   git push -u origin HEAD
   ```

   `git add -p` covers tracked files. Add new files explicitly with `git add path/to/file`.
5. Open a PR from your branch to **`sidd-exe/Ice:dev`**. State the observed problem, why the change works, what you tested and what remains untested. Use `Refs #123` on `dev`. GitHub's `Closes #123` takes effect on the default branch, so include it in the integration PR into `main`.

## Code review checklist

### Reusable GitHub templates

Once merged into the default branch (`main`), issue forms appear under [New issue](https://github.com/sidd-exe/Ice/issues/new/choose): bugs, crashes, feature requests, documentation corrections and build/automation failures. Security reports must use the private process instead. The default PR checklist loads automatically for ordinary changes; GitHub does not automatically choose different PR templates based on the base branch.

Use these links when starting a maintainer PR:

- [Integrate dev into main](https://github.com/sidd-exe/Ice/compare/main...dev?expand=1&template=integration.md).
- [Release preparation template](.github/PULL_REQUEST_TEMPLATE/release.md): the **Prepare release** workflow inserts this automatically. For a manual release PR, append `&template=release.md` to its compare URL (after `?expand=1`).

Open these links before entering a PR description. Templates are reusable checklists, not evidence that tests passed; fill in results and leave unperformed checks unchecked. Existing PR descriptions are not changed automatically.

| Area | What reviewers look for |
| --- | --- |
| UI | Material 3 Expressive controls, light/dark contrast, readable text at larger font sizes, reduced motion and haptic preferences |
| State | Collect flows in the active destination. Keep work out of composition and preserve each tab's back stack. |
| Data | Keep network calls outside transactions. Preserve cancellation and distinguish failed requests from valid empty responses. |
| Storage | Register and test explicit Room migrations. Keep settings exports backward compatible. |
| Background work | Check permission denial, late and duplicate work, and local time changes. |

Use short subjects like `feat(practice): …`, `fix(sync): …`, `perf: …`, `docs: …` or `ci: …`. The [release script](.github/scripts/release.py) groups these into reviewable notes. Other prefixes, including `test:` and `refactor:`, fall under **Changed**.

Read [Architecture](docs/ARCHITECTURE.md) for the design and [AGENTS.md](AGENTS.md) for detailed engineering constraints. Contributions are licensed under the project's [GNU GPL v3](LICENSE).
