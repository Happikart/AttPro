# Attendance Pro — Android app (one app, both roles)

First launch asks Staff or Supervisor, then auto-finds the shop server over
Wi-Fi (no IP typing) and loads the right screen. Camera works for IN/OUT/BRK/LBRK.

## Get the APK without Android Studio (GitHub builds it for you)
1. Create a free GitHub account + a new repo (e.g. "attendance-apk").
2. Upload the CONTENTS of this folder to the repo (drag-drop in the web UI,
   or `git push`). Keep the folder structure.
3. GitHub → the repo → **Actions** tab → the "Build APK" run → when green,
   open it → **Artifacts** → download **AttendancePro-APK** (app-debug.apk).
4. Copy the APK to the phones, enable "Install unknown apps", install.
   Pick Staff on shop phones, Supervisor on supervisors' phones.

Re-run anytime from Actions → Build APK → "Run workflow".

## Or build in Android Studio
Open this folder as a project → Build → Build APK(s). Output in
app/build/outputs/apk/debug/.

Both staff and supervisor use the SAME apk; the role is chosen per phone on
first launch (clear app data to change it).
