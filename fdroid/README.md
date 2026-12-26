# F-Droid submission

Status: **deferred until at least June 2027** (not submitted).

The initial merge request
[!64162](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/64162) was
closed because DivRadar was first published on 2026-12-25 and does not yet
meet F-Droid's requirement of six months of public maintenance. The submission
branch `in.divradar` in https://gitlab.com/indiaone1/fdroiddata was deleted.

DivRadar is **not available on F-Droid**. Do not resubmit before **2027-06-25**.

The metadata and listing assets are kept ready for resubmission:
- `fdroid/metadata/in.divradar.yml` — F-Droid build recipe
- `fastlane/metadata/android/en-US/` — title, descriptions, changelogs, icon

To resubmit after the maintenance period:

1. Check that the tagged release and build recipe are current.
2. Fork https://gitlab.com/fdroid/fdroiddata on GitLab.
3. Copy `fdroid/metadata/in.divradar.yml` to `metadata/in.divradar.yml` in the
   fork on a new branch, not `master`.
4. Push the branch and open a merge request against `fdroid/fdroiddata` using
   the merge request template, noting the original author and the six-month
   maintenance history.

F-Droid builds and signs its own APK from the source tag; the GitHub release
APK is separate.

Notes for reviewers:
- All dependencies are free/open-source (AndroidX, Jetpack Compose, WorkManager, Kotlin).
- No Firebase, Google Play services, ads, analytics, or tracking.
- Data sources: NSE public market endpoints and Google News RSS.
- Network is user-triggered for scans and periodic weekday background scans;
  no account or personal data collection. Local data stays in SharedPreferences.
