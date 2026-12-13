# Publishing a signed Ice APK

[Docs](README.md) / [Automation](CI_CD.md) / Releases

**Release from a reviewed `main` commit.** A tag uses the workflow in that commit. Check that the intended publishing changes have reached `main` before tagging.

## Nightly signing

1. Merge [Ice Nightly](../.github/workflows/nightly.yml) into `main` and make sure `dev` contains the Nightly build type. Protect both branches. The scheduled workflow runs from `main` and checks out a pinned `dev` commit in an unprivileged build job.
2. Create a dedicated Android signing keystore for `com.savagetomato.ice.nightly`. Back it up offline. Never reuse production or debug keys. Configure a GitHub Actions environment named `nightly` restricted to the `main` branch. For unattended publication, allow deployments from that branch without manual approval.
3. Set **environment** secrets `NIGHTLY_KEYSTORE_BASE64`, `NIGHTLY_KEYSTORE_PASSWORD`, `NIGHTLY_KEY_ALIAS` and `NIGHTLY_KEY_PASSWORD`. Use the PowerShell conversion below with the nightly keystore path. Allow the workflow to maintain the rolling `nightly` tag and mutable prerelease; keep production `v*` tags protected separately.
4. Run **Ice Nightly** manually on `main` to bootstrap. Check the [nightly prerelease](https://github.com/sidd-exe/Ice/releases/tag/nightly), certificate, `SHA256SUMS.txt` and `nightly.json`. Rerun without **force** to check that unchanged source is skipped. Select **force** for an intentional rebuild.

The daily 00:00 UTC check compares the full `dev` SHA to the last published lightweight `nightly` tag. GitHub may delay the start. Failed tests, builds or signing leave the prior release intact. After a publication interruption, inspect the assets and rerun on `main`. The workflow groups commit subjects since the previous tag. It uses UTC seconds since Unix timestamp `1700000000` for a separately increasing Android code, including same-day rebuilds. Keep the matching mapping from that workflow run for crash analysis.

Local `debug` builds remain Ice Dev with their own data and no self-updates.

## One-time GitHub setup

1. Merge these workflows into the default branch (`main`) to enable **Run workflow**.
   Run **Android CI** manually on `dev` or `main` to rebuild without a commit.
2. Under **Settings → Rules → Rulesets**, protect `main`: require a PR, require
   the `verify` check, prevent deletion and force pushes. Restrict creation,
   updates and deletion of `v*` tags to release maintainers.
3. In **Settings → Actions → General** allow GitHub Actions to create PRs.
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
3. Review the generated PR. Edit `CHANGELOG.md` to consolidate generated and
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
