<div align="center">

<img src="docs/logo.png" alt="InExpo logo" width="96">

# InExpo

**Smart Expense Tracking. Better Financial Control.**

An offline expense and income tracker for Android. No account, no login, no internet permission. Your money data never leaves your phone.

[![Stars](https://img.shields.io/github/stars/ideagrapher/InExpo?style=for-the-badge&color=6a3fd1)](https://github.com/ideagrapher/InExpo/stargazers)
[![Latest release](https://img.shields.io/github/v/release/ideagrapher/InExpo?style=for-the-badge&color=177a45)](https://github.com/ideagrapher/InExpo/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/ideagrapher/InExpo/total?style=for-the-badge&color=2f9e8f)](https://github.com/ideagrapher/InExpo/releases)
[![Issues](https://img.shields.io/github/issues/ideagrapher/InExpo?style=for-the-badge&color=c2333f)](https://github.com/ideagrapher/InExpo/issues)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=for-the-badge)

[**Download**](https://github.com/ideagrapher/InExpo/releases/latest) · [Report a bug](https://github.com/ideagrapher/InExpo/issues/new?template=bug.yml) · [Request a feature](https://github.com/ideagrapher/InExpo/issues/new?template=feature.yml) · [Write a review](https://github.com/ideagrapher/InExpo/discussions/categories/reviews)

</div>

## Why InExpo?

Most expense apps ask you to sign in, sync to a server and allow internet access. InExpo does the opposite. It is built for people who want a simple, private record of where their money goes.

- **Private by design.** Everything is stored on the device. The app has no internet permission, so it cannot send your data anywhere.
- **Less typing.** InExpo reads bank SMS (with your permission) and proposes the entry. You tap Agree or Cancel.
- **Clear picture.** See income, spending, balance and category breakdowns at a glance.
- **Yours to keep.** Export to CSV, Excel or PDF, or back up to a file.

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-home.png" width="23%" alt="Home">
  <img src="docs/screenshots/02-add-entry.png" width="23%" alt="Add entry">
  <img src="docs/screenshots/03-sms-income.png" width="23%" alt="SMS detection">
  <img src="docs/screenshots/04-collection.png" width="23%" alt="Collection">
</p>
<p align="center">
  <img src="docs/screenshots/05-analysis-expense.png" width="23%" alt="Expense analysis">
  <img src="docs/screenshots/06-analysis-income.png" width="23%" alt="Income analysis">
  <img src="docs/screenshots/07-history.png" width="23%" alt="History">
  <img src="docs/screenshots/08-export-pdf.png" width="23%" alt="Export">
</p>

## Features

| Area | What you get |
|---|---|
| **Home** | Add expenses and income with category icons. Balance, income and expense totals for 1D, 1W, 1M, 6M, 1Y |
| **Collection** | Separate folders (a trip, a event, a project) with their own income, expense and balance |
| **Analysis** | Switch between Expense and Income. Month-wise bars, category or source donut, month comparison |
| **History** | Every entry by day, with search and From / To date filters |
| **SMS detection** | Finds debit and credit bank SMS and asks Agree / Cancel before saving. Promotional, OTP, failed and loan messages are ignored |
| **Export** | CSV, Excel (.xlsx) and PDF through the phone's Save dialog |
| **Backup** | Save and restore everything as a single file |
| **Look** | Light, dark or system theme, three font sizes, One UI style floating navigation |

## Install

1. Open [Releases](https://github.com/ideagrapher/InExpo/releases/latest) on your phone.
2. Download `InExpo.apk`.
3. Open the file and allow installing from that source when Android asks.
4. On first launch, allow SMS and notification permission if you want automatic detection. The app works without them.

> If Google Play Protect blocks an app with SMS permission that was installed from a browser, install it with a USB cable from Android Studio, or ask for an SMS-free build in an issue.

## Privacy

- No internet permission, no account, no ads, no analytics.
- SMS: only the amount, payee name and time of a detected transaction are kept. The message text is not stored.
- Backup and export files are not encrypted. Keep them somewhere safe.
- Details: [SECURITY.md](SECURITY.md).

## Reviews

InExpo is not on an app store, so reviews live here on GitHub.

- **Rate it:** click **Star** at the top of this page.
- **Review it:** [write a review](https://github.com/ideagrapher/InExpo/discussions/categories/reviews) in Discussions. Say what you liked, what to improve, and give 1 to 5 stars.
- **Read reviews:** [see all reviews](https://github.com/ideagrapher/InExpo/discussions/categories/reviews)

### What people say

> Be the first to review InExpo.

<!-- Add featured reviews here as:
> "Review text" — @github-username, ★★★★★
-->

## Build from source

1. Install Android Studio and JDK 17.
2. Clone: `git clone https://github.com/ideagrapher/InExpo.git`
3. Open the folder in Android Studio, wait for Gradle sync, press Run.

Stack: Java 17, XML layouts, SQLite, Material 3. Android 8.0 (API 26) and above. Update steps for each version: [docs/UPDATE_STEPS.md](docs/UPDATE_STEPS.md).

## Contributing

Bug reports and ideas are welcome through [Issues](https://github.com/ideagrapher/InExpo/issues). Do not paste real bank SMS or account numbers. Mask them first.

## Credits

Created by [ideagrapher](https://github.com/ideagrapher). Built with the help of Claude, an AI assistant by Anthropic.
