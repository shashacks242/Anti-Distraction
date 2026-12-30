# Anti-Distraction
app for improve discipline

# StudyLock

## Android
1. Install Android Studio, choose **Open**, and select the `android` folder. Wait for the sync to finish.
2. On your phone, turn on Developer options and USB debugging, connect it, and press **Run**.
3. In the app tap **Allow app blocking** and **Allow notification blocking**, and switch StudyLock on.
   If Android says "Restricted setting": phone Settings > Apps > StudyLock > menu (three dots) > Allow restricted settings.
4. Tick the apps, enter the minutes, tap **Start studying**.

No computer powerful enough for Android Studio? Upload this whole folder (including `.github`) to a
GitHub repository. Open the **Actions** tab, run **Build APK**, and download the APK from the finished run.

## Windows
1. Install Python from python.org.
2. Double-click `windows/studylock.py` (or run `python studylock.py`) and click **Yes** on the admin prompt.
3. Restart your browser after starting a session so already open pages are blocked too.
4. Turn on **Do not disturb** in Windows for notifications; the program does not do this itself.

## Limits
- There is no stop button, but a determined user can still get around it (turn off the permission on
  Android, or end the program in Task Manager on Windows).
- On Windows, if the program is ended during a session, websites stay blocked until you open it again
  after the time is over.
- Android hides notifications only from the apps you tick. A sound may still play briefly.
- Websites opened in a phone browser are not blocked. Tick the browser too if you need that.
