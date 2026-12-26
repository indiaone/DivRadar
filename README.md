# DivRadar

DivRadar is an Android app that scans Indian stock dividends and highlights
high dividend-yield picks, with a watchlist, income calculator, news keywords,
and weekday background alerts.

**Not investment advice.** Data comes from unofficial NSE endpoints and Google
News RSS; verify everything with official sources before making decisions.

## Download

- **GitHub Releases:** https://github.com/indiaone/DivRadar/releases/latest
  — download `DivRadar-1.0.2.apk` and open it on an Android 8.0+ device.
- **F-Droid:** not yet available. F-Droid submission is deferred until at
  least **June 2027** because F-Droid's inclusion policy requires six months
  of public maintenance. The initial submission
  [!64162](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/64162) was
  closed for this reason and the submission branch was removed. The metadata
  is kept in `fdroid/` for resubmission after the maintenance period.

Release APK signing certificate SHA-256:
`7D:D3:A5:CE:59:70:95:84:A5:6B:DF:5A:C2:E0:C5:97:20:23:79:98:84:74:05:42:2A:E4:7A:15:52:49:CF:CF`

## Features

- Dividend yield radar from NSE prices and corporate dividend actions
- Upcoming ex-dates, special-dividend flags, and unusual-yield warnings
- Minimum yield filter (3%–20%) and income calculator
- Watchlist with local storage
- Google News RSS headlines with simple positive/negative keyword tags
- Weekday hourly background scans during market hours with notifications
- Share picks to WhatsApp or any app

## Build

Requires JDK 17+ and Android SDK platform 35. The Gradle wrapper is included.

```sh
./gradlew assembleDebug
```

For a signed release build, create a `keystore.properties` in the repo root
(ignored by git):

```properties
storeFile=/path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Then run `./gradlew assembleRelease`; the APK is written to
`app/build/outputs/apk/release/app-release.apk`.

## Data sources

- Prices: NSE market data (`mcp.nseindia.in/cmmkt/mcp`)
- Dividends: `nseindia.com` corporate actions endpoint (unofficial)
- News: Google News RSS search

The bhavcopy MCP is not used yet. News tags are keyword matches, not analysis.

## License

MIT — see [LICENSE](LICENSE).
