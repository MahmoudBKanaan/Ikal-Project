# USB Android development

The local backend uses cleartext HTTP only for local testing. Debug Android builds intentionally allow cleartext traffic; the local release configuration is restricted to the BlueStacks host alias `10.0.2.2` and USB-reversed loopback `127.0.0.1`.

For a physical Android phone connected with USB debugging, the app uses the configured default API URL `http://127.0.0.1:8080`. Forward the device ports to the computer before launching:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices
& $adb reverse tcp:8080 tcp:8080
& $adb reverse tcp:8081 tcp:8081
& $adb reverse --list
npm run start:debug
# In a second terminal:
npm run android
```

Prefer `npm run android:usb` for normal development. It starts Metro in Windows
dual-stack mode, clears stale React Native debug-host overrides, recreates both ADB
reverse rules, and verifies that Luqma actually loads its bundle through the phone.
The manual commands above are intended only for troubleshooting.

To build a release APK, install it directly on the single connected phone, create the backend port reversal, and launch the app:

```powershell
.\Build-AndroidApk.ps1 -Configuration Release -LocalTarget UsbDevice -Install
```

For BlueStacks or another Android emulator, configure `EXPO_PUBLIC_API_URL=http://10.0.2.2:8080` when starting or building the app. Do not use either local HTTP configuration for a distributed production build; production must use HTTPS.
