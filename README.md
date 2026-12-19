# Flag Quiz

A small Android app for learning the flags of the world.
No ads, no tracking, no accounts, no internet permission. Everything works offline.
The only extra is a discreet "Leave a tip" button on the home screen (tips go through Google Play and unlock nothing).

Inspired by [flaglearn.eu](https://www.flaglearn.eu/play).

## The four modes

| Mode | What happens |
| --- | --- |
| **Pick the country** | A flag and 3 random country names. Tap the right one. |
| **Look-alikes** | A flag and 3 countries whose flags look similar (Ireland / Côte d'Ivoire / Italy, Chad / Romania, Indonesia / Monaco...). |
| **Type the name** | Type the country's name. Accents, capitals and small typos are forgiven, alternate names work ("Ivory Coast", "Holland", "Czech Republic"), but another real country's name never counts. If you type another country, its flag is shown next to the answer so you can compare. |
| **Colour mix** | No flag, only a pie chart of its colours and how much area each covers. Pick the country from 3; the flag is revealed after you answer. |

Each round shows every flag once in random order. At the end you see the flags you missed
and can practise just those. Your best streak per mode is saved on the phone.

## Which countries are included

- The **193 UN member states**.
- **Vatican City, Palestine, Kosovo and Taiwan**, which are not UN members (the first two are UN observer states).

In **Settings** you can choose which countries are in the quiz, by region (Africa, Asia, Europe,
North & Central America, South America, Oceania) or one by one. Settings also has the light/dark
appearance and how quickly the next flag appears after a correct answer.

The country lists live in
[`core/src/main/kotlin/.../core/Countries.kt`](core/src/main/kotlin/io/github/freeusfromadds/flagquiz/core/Countries.kt)
(`unMembers` and `nonMembers`), and the regions in `Regions.kt`.

## Project layout

```
app/                       The Android app (Jetpack Compose UI)
  src/main/java/.../       MainActivity, QuizViewModel, ui/ screens
  src/main/assets/flags/   197 flag images (WebP, real proportions, generated)
  src/main/java/.../TipJar.kt       Tips through Google Play billing
core/                      Plain Kotlin: countries, look-alike groups, quiz rules, answer checking
  src/test/                Tests for the above (run on your computer, no phone needed)
tools/render-flags.mjs     Regenerates the flag images (see Licences for the sources)
.github/workflows/         GitHub builds the app and runs the tests on every push
```

If you know Rust: Gradle is roughly Cargo, `build.gradle.kts` files are roughly `Cargo.toml`,
`gradle/libs.versions.toml` pins dependency versions, and `core` and `app` are like two crates in a workspace.
Kotlin will feel familiar: `val` is `let`, `var` is `let mut`, `?` types are `Option`.

---

## 1. Install the tools (one time)

1. Install **Android Studio** (free) from <https://developer.android.com/studio>.
   It includes everything else: the Java runtime, the Android SDK, the emulator and Gradle.
2. Start it once and click through the setup wizard with the default ("Standard") options.
   It downloads the Android SDK, which takes a while.

You do not need to install Java, Kotlin or Gradle separately.

## 2. Open the project

1. Clone the repository (see [section 6](#6-git-with-a-personal-and-a-work-github-account) if you have two GitHub accounts).
2. In Android Studio: **File > Open**, choose the `flag-quiz` folder (the one with `settings.gradle.kts`), click **Open**, and trust the project.
3. Wait for the "Gradle sync" at the bottom of the window to finish. The first time it downloads dependencies, a few minutes.
   If Android Studio offers to upgrade the Android Gradle Plugin, it is safe to accept.

## 3. Run it on the emulator

1. **Tools > Device Manager**, then **+ > Create Virtual Device**.
2. Pick a phone (for example *Pixel 8*), click **Next**, choose the newest system image (download it if asked), click **Finish**.
3. In the toolbar, make sure the run configuration says **app** and your new device is selected, then click the green ▶ **Run** button.

The emulator starts and the app opens. After you change code, press ▶ again.

## 4. Run it on your own phone

1. On the phone: **Settings > About phone**, tap **Build number** seven times to enable developer options.
2. **Settings > System > Developer options**, turn on **USB debugging** (or **Wireless debugging**).
3. Plug the phone in, accept the "Allow USB debugging?" prompt, pick the phone in Android Studio's device list, press ▶.

Or, without Android Studio: every push to GitHub builds a debug APK. Open the repository's **Actions** tab,
open the latest **Build** run and download **flag-quiz-debug-apk**. Copy the `.apk` to the phone and open it
(Android will ask you to allow installing from that app).

## 5. Build from the command line

From the project folder (Android Studio's bundled Java works; on macOS/Linux you may need
`export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` or the equivalent path):

```sh
./gradlew :core:test          # run the quiz logic tests (fast, no phone needed)
./gradlew :app:assembleDebug  # build app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug   # build and install on the connected phone or emulator
```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Publishing later (Google Play)

When you want to publish: **Build > Generate Signed App Bundle / APK** in Android Studio creates a signing key
and a release build. Keep the `.jks` key file and its passwords safe and **never commit them** (the `.gitignore`
already ignores `*.jks` and `*.keystore`). Google Play needs a one-time developer account fee.
Before publishing, change `applicationId` in `app/build.gradle.kts` if you want a different one: it can never change afterwards.

## Tips (Google Play in-app products)

The "Leave a tip" screen sells three **consumable in-app products** through Google Play. A tip unlocks
nothing, and the app consumes it right away, so people can tip more than once. Google keeps a service fee
(15% for most developers). Tips only work when the app was installed from Google Play: on the emulator
or a sideloaded APK the screen says tips aren't available, and the rest of the app works as normal.

To switch tips on once you publish:

1. Create a [Google Play Console](https://play.google.com/console) developer account (one-time fee) and
   set up a **payments profile** (Setup > Payments profile) so Google can pay you.
2. Create the app, then upload a signed release build (see "Publishing later" above) to the
   **Internal testing** track. Play only lets you create products after a build that uses billing is uploaded.
3. **Monetize > Products > In-app products > Create product**, three times, with these IDs
   (they must match exactly):

   | Product ID | Suggested name | Suggested price |
   | --- | --- | --- |
   | `tip_small` | Small tip | 0.99 |
   | `tip_medium` | Medium tip | 2.99 |
   | `tip_large` | Large tip | 4.99 |

   Set each product to **Active**. The app shows the names and local prices that Play sends, so you can
   change them later in the Console without a new app version.
4. To test without being charged, add your Google account under **Settings > License testing**, join
   your internal test, and install the app from the Play Store link. Test purchases show "Test card, always approves".

Under Google's [Payments policy](https://support.google.com/googleplay/android-developer/answer/10281818),
anything bought inside a Play app must use Play billing, which is why tips go through Google rather than
an outside link. If you also publish outside Play (for example F-Droid), that build would need another way to tip.

## Customising

- **Tip sizes:** the product IDs are in `TIP_PRODUCT_IDS` in `TipJar.kt`; names and prices are set in the Play Console (below).
- **Look-alike groups:** edit `lookalikeGroups` in `core/.../Lookalikes.kt`. Hard mode uses these first,
  then falls back to flags whose colours are closest (computed from the images into `AutoLookalikes.kt`).
- **Colour mix data:** `ColourCompositions.kt` is generated from the flag images by the same script
  (each flag's main colours and their share of the area; colours under 1% are left out).
- **Names and alternate names:** edit `Countries.kt`.
- **Add a country or update the flags:** add it to `Countries.kt`, then regenerate the images:

  ```sh
  npm install --no-save svg-country-flags@1.2.10 flag-icons@7.8.0 playwright
  npx playwright install chromium
  node tools/render-flags.mjs
  ./gradlew :core:test
  ```

---

## 6. Git with a personal and a work GitHub account

If your computer is already signed in to a work GitHub account, give this personal project its own SSH key
and identity so commits and pushes never go out as your work account.

### Create a personal SSH key (one time)

```sh
ssh-keygen -t ed25519 -C "personal github" -f ~/.ssh/id_ed25519_personal
```

Add the **public** key to your *personal* GitHub account: copy the output of
`cat ~/.ssh/id_ed25519_personal.pub`, then on GitHub go to **Settings > SSH and GPG keys > New SSH key** and paste it.

### Give it a host alias

Add this to `~/.ssh/config` (create the file if it doesn't exist):

```
Host github-personal
    HostName github.com
    User git
    IdentityFile ~/.ssh/id_ed25519_personal
    IdentitiesOnly yes
```

`IdentitiesOnly yes` makes SSH use only this key for this alias, so your work key is never offered.
Test it: `ssh -T git@github-personal` should greet you with your **personal** username.

### Clone with the alias and set the identity for this repo only

```sh
git clone git@github-personal:freeusfromadds/flag-quiz.git
cd flag-quiz
git config user.name  "Your Name"
git config user.email "your-personal-email@example.com"
```

`git config` without `--global` only affects this repository, so your work repositories keep their settings.
Check with `git config user.email` inside the folder, and `git remote -v` should show `git@github-personal:...`.

If you already cloned it with HTTPS or the plain `github.com` address, switch the remote:

```sh
git remote set-url origin git@github-personal:freeusfromadds/flag-quiz.git
```

**Optional, automatic:** if you keep all personal projects in one folder such as `~/personal/`, add this to
`~/.gitconfig` so every repository in there uses your personal identity and key:

```
[includeIf "gitdir:~/personal/"]
    path = ~/.gitconfig-personal
```

and in `~/.gitconfig-personal`:

```
[user]
    name = Your Name
    email = your-personal-email@example.com
[core]
    sshCommand = ssh -i ~/.ssh/id_ed25519_personal -o IdentitiesOnly=yes
```

Android Studio uses the same git settings, so commits made from its UI follow these rules too.

---

## Licences

- **Flag images:** shown in each flag's official proportions (Switzerland square, Nepal tall,
  Qatar long, most others 3:2 or 2:1). Most come from
  [svg-country-flags](https://github.com/hjnilsson/country-flags), which takes them from Wikipedia and is
  public domain. Flags that changed since that package was last updated (Syria 2025, Kyrgyzstan 2023) come
  from [flag-icons](https://github.com/lipis/flag-icons) by Panayiotis Lipiridis, MIT licence, fitted to the
  official proportions; its licence ships inside the app at `app/src/main/assets/licenses/flag-icons-LICENSE.txt`.
  When a flag changes in future, add it to `OVERRIDES` in `tools/render-flags.mjs`.
  National flags themselves are generally not protected by copyright, though some countries restrict
  commercial use of their flag or coat of arms; a non-commercial educational quiz is fine.
- **This app's code:** no licence chosen yet. Add a `LICENSE` file (for example MIT or GPL-3.0) when you decide.
