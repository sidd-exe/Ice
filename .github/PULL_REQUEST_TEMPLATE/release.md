## Release

<!-- The Prepare release workflow fills in the intended tag above this template. For manual PRs, specify it here. -->

## Scope and related work

<!-- Link the milestone and integration PRs. Verify that the changelog covers this release. -->

## Verification

- [ ] Intended version and release channel are correct.
- [ ] Android version code increases over previous official releases.
- [ ] Reviewed and consolidated the generated `CHANGELOG.md` entry.
- [ ] Kotlin compilation and unit tests passed; record the command/result below.
- [ ] Reviewed outstanding bugs and recorded device checks or untested behavior below.
- [ ] Production signing environment and credentials are configured.

### Commands, results and device checks

<!-- Include device/API/build variant where tested. CI does not automatically run connected emulator tests. -->

## Publication checklist

<!-- Complete these after merging; this PR does not itself publish an APK. -->

- [ ] Merge into `main` and wait for checks.
- [ ] Create the intended annotated `v*` tag on the reviewed merged main commit.
- [ ] Verify Publish Ice, APK certificate and SHA-256 checksum.
- [ ] Test an in-place upgrade from the previous signed release.
- [ ] Retain mapping files and merge `main` back into `dev`.

## Known limitations and recovery

<!-- List anything untested. Follow docs/RELEASING.md; do not replace an existing official version with different source. -->
