# InExpo (offline, Android: Java + XML + SQL)

## Run panna
1. ZIP ah extract pannunga.
2. Android Studio > **Open** > `InExpo` folder.
3. Gradle sync mudiyura varaikum wait pannunga (first time internet venum).
4. Settings > Build Tools > Gradle > **Gradle JDK = 17 or 21**.
5. Phone la USB debugging on panni **Run**.
   APK: Build > Build App Bundle(s) / APK(s) > Build APK(s).

Gradle wrapper jar ZIP la illa. Android Studio `gradle-wrapper.properties` vachu download pannikkum.

## SMS detection
App la Account > SMS detection > **Allow permissions**. Status, recent-SMS check and message test are on the same page.
Block aana: Settings > Apps > InExpo > menu > **Allow restricted settings**.
Emulator test: Extended controls > Phone > send SMS:
`Rs.450.00 debited from A/c XX12 at SRI CAFE via UPI.`

Unga bank SMS detect aagalana `sms/SmsParser.java` la pattern maathunga.

## Folder map
| Path | Enna irukku |
|---|---|
| `data/` | SQL tables (DbHelper), queries (Repo), settings |
| `ui/` | screens, calendar, charts, forms |
| `sms/` | receiver, parser, Agree/Cancel notification |
| `backup/` | JSON export/restore |
| `util/` | money, date |
| `res/layout/` | XML screens |

## Rules
- Expense and Collection: separate tables, never mixed.
- Amounts stored in paise (integer).
- Future date/time not allowed.
- Data stays on the phone. No internet permission.

## Tests
`app/src/test` la parser, amount, date range tests irukku: `LogicTest` right click > Run.

## Version 2.1 (update over 2.0)
- New bottom-sheet design for Add expense / Add entry / New folder / Profile / Appearance.
- Category chips, Expense-Income switch, big amount box, date and time boxes.
- New calendar sheet (Today button, today ring, future days locked) and Material time picker.
- Options menu and delete confirmation redesigned.
- Same applicationId and database, so installing over 2.0 keeps all data.

### Update steps (Android Studio)
1. Close the old project in Android Studio (File > Close Project). Do NOT delete the old phone app.
2. Extract InExpo.zip into a NEW empty folder.
3. File > Open > select the new InExpo folder > wait for Gradle Sync.
4. Build > Clean Project, then Build > Rebuild Project.
5. Connect the phone by USB (USB debugging ON), pick it in the device list, press Run.
6. The app updates in place (versionCode 4 > 3). Do not uninstall first, or you lose your data.
7. For a release APK use the SAME keystore as before.

## Version 2.2 (update over 2.1 or 2.0)
- Income can now be added on Home. Add sheet has an Expense / Income switch; income has its own categories (Salary, Allowance, Gift, Refund, Other).
- Home card: only expense = red total, only income = green total, both = Balance with Income and Expense boxes (same rule as Collection).
- History shows income in green (+). Day total shows "In / Out" when both exist. Search "income" to find only income.
- Analysis charts stay expense-only. New boxes: Income this month, Left this month.
- Collection pages are unchanged and still separate from Home.
- Database upgrades 1 -> 2 automatically (adds a type column, old rows stay expenses). Old backup files still restore.
- Update steps are the same as 2.1 (new empty folder, Open, Clean + Rebuild, Run over the old app). Do not uninstall.

## Version 2.3 (update over 2.0, 2.1 or 2.2)
- Bottom navigation now shows icons only (Home, Collection, Analysis, History).
- Every category has an icon: Food, Travel, Shopping, Bills, Health, Education, Other, and income Salary, Allowance, Gift, Refund. Icons show in the Add sheet chips, in lists and in Analysis.
- SMS detection now also finds money coming in (credit SMS) and proposes it as income (Agree / Cancel). "salary" in the SMS suggests the Salary category.
- Credit card payments, loans, EMI, adverts, reversals and "will be credited" messages are ignored.
- SMS "Test a message" box shows whether a message is an expense or income.
- Database upgrades 2 -> 3 automatically (proposals get type and category). Existing data is kept.

### Update steps (Android Studio)
1. File > Close Project. Do NOT uninstall the app from the phone.
2. Extract InExpo.zip into a NEW empty folder.
3. File > Open > select the new InExpo folder, wait for Gradle Sync.
4. Build > Clean Project, then Build > Rebuild Project.
5. Connect the phone (USB debugging ON), select it, press Run. The app updates in place (versionCode 6).
6. Release APK: use the SAME keystore as before.

## Version 2.4 (update over 2.0 to 2.3)
- Data management > Export data: save everything as CSV, Excel (.xlsx, three sheets with formulas) or PDF (A4 report). Pick the format, period (1 month, 3 months, 1 year, All time) and source (Both, Home, Collections), tap Save file, and choose where in the phone's Save window. A Snackbar offers Open.
- Analysis has an Expense / Income switch. Income view shows earned, top source, spent and saved this month, month-wise bars and a source-wise chart.
- Splash screen: logo, then "from ideagrapher" at the bottom (Righteous font, optional, see below).
- About: Created by ideagrapher. Contact Support (bug report with app and Android version filled in, feature request, question), GitHub Repository, Rate InExpo (star and review) all open GitHub in the browser. Share App sends the GitHub link.
- Security: MainActivity is no longer exported, cleartext traffic is off, backup stays off, very long SMS texts are ignored by the parser, export files are written only to the place the person picks (no storage permission).
- No database change. Existing data and old backups keep working.

### Update steps (Android Studio)
1. File > Close Project. Do NOT uninstall the app from the phone.
2. Extract InExpo.zip into a NEW empty folder.
3. File > Open > select the new InExpo folder, wait for Gradle Sync.
4. Optional font for the splash: download Righteous from fonts.google.com/specimen/Righteous (Get font > Download all). Rename Righteous-Regular.ttf to righteous.ttf (all lowercase). In Android Studio right-click app/src/main/res > New > Android Resource Directory > Resource type "font" > OK. Copy righteous.ttf into the new font folder. Without it the app uses the normal font.
5. Build > Clean Project, then Build > Rebuild Project.
6. Connect the phone (USB debugging ON), select it, press Run. The app updates in place (versionCode 7).
7. Release APK: Build > Generate Signed App Bundle / APK > APK, with the SAME keystore as before. Upload it to GitHub Releases as InExpo.apk.

### Put the project on GitHub
1. Create the repository ideagrapher/InExpo (Private first, Public when ready).
2. Check no .jks, .keystore or keystore.properties file is inside the folder (.gitignore blocks them).
3. Android Studio: Git > Create Git Repository, Commit all, Git > Manage Remotes > https://github.com/ideagrapher/InExpo.git, Git > Push.
4. On GitHub: Settings > Features > Discussions ON. Create categories Q&A (Question / Answer) and Reviews (Open-ended).
