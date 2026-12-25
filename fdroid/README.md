# F-Droid submission

Status: **submitted for review** in merge request
[!64162](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/64162)
(branch `in.divradar` in https://gitlab.com/indiaone1/fdroiddata).

Note: F-Droid's inclusion policy normally requires six months of public
maintenance unless an exception applies. DivRadar was first published on
2026-12-25, so maintainers may defer review until then.

The app-side listing assets (title, short/full description, changelog, icon)
are in `fastlane/metadata/android/en-US/`.

To submit:

For future updates, use the existing branch/fork:

1. Fork https://gitlab.com/fdroid/fdroiddata on GitLab.
2. Copy `fdroid/metadata/in.divradar.yml` to `metadata/in.divradar.yml` in the fork
   (on a new branch, not `master`).
3. Push the branch and open a merge request against `fdroid/fdroiddata`.
   Use the merge request template and mention that you are the upstream author.
4. Wait for F-Droid review and CI. F-Droid builds and signs its own APK from the
   latest release tag; the GitHub release APK is separate.

Alternatively, if you only want to request packaging, open an RFP issue at
https://gitlab.com/fdroid/rfp/-/issues using the issue template and link
https://github.com/indiaone/DivRadar.

Notes for reviewers:
- All dependencies are free/open-source (AndroidX, Jetpack Compose, WorkManager, Kotlin).
- No Firebase, Google Play services, ads, analytics, or tracking.
- Data sources: NSE public market endpoints and Google News RSS.
- Network is user-triggered for scans and periodic weekday background scans;
  no account or personal data collection. Local data stays in SharedPreferences.
