# Builds and releases

## Daily development

Push to `dev` or open a PR to run checks. Pushes to `dev` and `main` also
produce **Ice Dev** (`com.savagetomato.ice.debug`, Android 16+). Open
[Android CI](https://github.com/sidd-exe/Ice/actions/workflows/android-ci.yml),
select a run and unzip `Ice-Dev-…` to install the APK. Unzip `debug-unit-tests`
and open `index.html` to inspect tests. Downloads expire after 14 days.
Local commits, pulls and fetches don't start workflows. A new push supersedes
an in-progress build of the same branch.

For updateable debug builds, set repository Actions secret `ICE_DEBUG_KEYSTORE_BASE64`
to a dedicated Android debug keystore (alias `androiddebugkey`, both passwords
`android`). Otherwise each fresh runner may use a different certificate and
require uninstalling Ice Dev, which clears its data. Never use a release key here.
Ice Dev has its own data; older debug installs under the production ID aren't migrated.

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
   This pipeline uses the same key for both outputs. A distinct Play upload
   key requires separate configuration before Play distribution.

## Quality checks

**Android quality** runs Mondays at 04:23 UTC on the default branch and on
manual request. Download `android-quality` for lint, unit and coverage reports;
`api-36-results` includes instrumentation results and startup samples. The
emulator times are a smoke test, not a device benchmark. Optional repository
Actions variables: set `ICE_STARTUP_LIMIT_MS` to fail a slow median after
establishing a baseline, and `ICE_DEBUG_APK_BYTES` to compare each CI APK
to a reference size from the summary. Release lint always gates publication.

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
   runs tests and release lint, builds unsigned outputs, then signs and verifies
   them in `production`. Approve the deployment if required. Check the APK,
   AAB and `SHA256SUMS.txt` on [Releases](https://github.com/sidd-exe/Ice/releases).
   Numbered prereleases aren't marked latest. The AAB isn't directly installable.
   For missing secrets, correct the configuration and rerun the workflow;
   for source changes prepare a new version. Keep mapping files for crash analysis.
6. Close the milestone and merge `main` back into `dev` to carry the version forward.
