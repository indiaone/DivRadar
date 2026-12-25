# F-Droid submission

Status: **prepared, not yet submitted** (needs a GitLab account to open the merge
request at https://gitlab.com/fdroid/fdroiddata).

The app-side listing assets (title, short/full description, changelog, icon)
are in `fastlane/metadata/android/en-US/`.

To submit:

1. Fork https://gitlab.com/fdroid/fdroiddata on GitLab.
2. Copy `fdroid/metadata/in.divradar.yml` to `metadata/in.divradar.yml` in the fork
   (on a new branch, not `master`).
3. Push the branch and open a merge request against `fdroid/fdroiddata`.
   Use the merge request template and mention that you are the upstream author.
4. Wait for F-Droid review and CI. F-Droid builds and signs its own APK from the
   `v1.0` source tag; the GitHub release APK is separate.

Alternatively, if you only want to request packaging, open an RFP issue at
https://gitlab.com/fdroid/rfp/-/issues using the issue template and link
https://github.com/indiaone/DivRadar.

Notes for reviewers:
- All dependencies are free/open-source (AndroidX, Jetpack Compose, WorkManager, Kotlin).
- No Firebase, Google Play services, ads, analytics, or tracking.
- Data sources: NSE public market endpoints and Google News RSS.
- Network is user-triggered for scans and periodic weekday background scans;
  no account or personal data collection. Local data stays in SharedPreferences.
