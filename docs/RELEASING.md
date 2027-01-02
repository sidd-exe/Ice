# Publishing a signed Ice APK

[Docs](README.md) / [Automation](CI_CD.md) / Releases

**Release from a reviewed `main` commit.** A tag uses the workflow in that commit. Check that the intended publishing changes have reached `main` before tagging.

## Build variants and channels

The GitHub workflow publishes only the GitHub variant. See [F-Droid builds](FDROID.md) for the separate catalog submission. All GitHub releases use the `release` build type, `com.savagetomato.ice` application ID and production signing key. Use a reviewed `main` commit and version tag. **Release** follows GitHub releases with the pre-release checkbox off. **Pre-release** accepts both. The workflow marks alpha, beta and RC tags as prereleases automatically. Check that flag after publishing: the app uses GitHub’s classification, not the suffix, to filter offers.
Local `debug` builds remain Ice Dev with their own data and no self-updates. After publishing, sync the released version name, version code and changelog back to `dev`. Keep new work under Unreleased. Gradle appends `-dev` automatically, so release `0.1.0` produces `0.1.0-dev` with the same build number.

## One-time GitHub setup

1. Merge these workflows into the default branch (`main`) to enable **Run workflow**.
   Run **Android CI** manually on `dev` or `main` to rebuild without a commit.
2. Under **Settings → Rules → Rulesets**, protect `main`: require a PR, require
   the `verify` check, prevent deletion and force pushes. Restrict creation,
   updates and deletion of `v*` tags to release maintainers.
3. For automatic release PRs, go to **Settings → Actions → General → Workflow permissions**,
   select **Allow GitHub Actions to create and approve pull requests** and save.
   If this is disabled or locked by policy, use the manual link in the run summary.
   Under **Settings → Environments**, create `production`, restrict deployments
   to tags `v*` only and configure a trusted reviewer where available.
4. Add environment secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
   `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` there. Use the existing signing
   key for updates, keep an offline backup and check its fingerprint against
   the previous APK. To copy a keystore to the clipboard in PowerShell:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes('C:\private\ice.jks')) | Set-Clipboard
   ```

   Paste only into the corresponding GitHub secret. Clear the clipboard afterward.

## Version and notes contract

- [release.py](../.github/scripts/release.py) accepts stable `vX.Y.Z` and numbered `-alpha.N`, `-beta.N` or `-rc.N` tags. The next version must exceed both the current build and the highest recognized tag. Preparation increments the larger Android version code.
- Keep exactly one `## Unreleased` heading in [CHANGELOG.md](../CHANGELOG.md). Preparation combines that section with grouped non-merge commit subjects since the previous tag. Keep the dated heading `## [X.Y.Z] - YYYY-MM-DD` and use `###` subheadings within it. Verification extracts that section for publication.
- [GitHub's generated notes](../.github/release.yml) group labeled PRs when using **Generate release notes** manually. The publishing workflow uses the reviewed changelog instead.

## Plan and publish

1. Run **Plan milestone** on `main` with a version and goal. It adds missing
   labels and a milestone. Assign issues and PRs to it; use `Closes #123` in
   PRs merging into `main`. Under **Projects → New project → Board**, enable
   auto-add for `repo:sidd-exe/Ice is:open`, group by Status and filter by milestone.
2. Merge tested work from `dev` to `main`. Run **Prepare release** on `main`
   with the **full** intended tag. Example progression: `v0.1.0-alpha.1`,
   `v0.1.0-beta.1`, `v0.1.0-rc.1`, `v0.1.0`. Each increments the Android code.
   Use a complete tag history; don't use a shallow clone for local preparation.
3. If GitHub blocked PR creation after the push, open the comparison from the
   run summary or select `main` as base and `release/<tag>` as compare in
   **Pull requests → New pull request**. Reuse the pushed branch; rerunning
   preparation can conflict with the existing commit.
   Review the PR. Edit `CHANGELOG.md` to consolidate generated and
   curated entries before merging. If a bot-created PR lacks checks, push
   your edits to its branch or approve pending checks in GitHub. Alternatively
   run `python3 .github/scripts/release.py prepare v0.1.0-alpha.1` on a new
   branch from current `main`, commit the two files and open the PR yourself.
4. After the merged `main` checks pass, verify the commit and push its tag:

   ```sh
   git fetch origin main --tags
   git log -1 origin/main
   git tag -a v0.1.0-alpha.1 origin/main -m "Ice 0.1.0 Alpha 1"
   git push origin v0.1.0-alpha.1
   ```

5. **Publish Ice** validates ancestry, version, notes and increasing code,
   runs tests and release lint, builds an unsigned APK, then signs and verifies
   it in `production`. Approve the deployment if required. Check the APK
   and `SHA256SUMS.txt` on [Releases](https://github.com/sidd-exe/Ice/releases).
   Numbered prereleases aren't marked latest.
   For missing secrets, correct the configuration and rerun the workflow;
   for source changes prepare a new version. Keep mapping files for crash analysis.
6. Close the milestone and merge `main` back into `dev` to carry the version forward.
