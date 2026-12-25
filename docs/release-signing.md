# Release Keystore Signing (GitHub Actions)

`app/build.gradle.kts` and `.github/workflows/release.yml` automatically sign release APKs with your private keystore when the four GitHub Secrets below are configured. Until they are added, CI safely falls back to the debug key so builds never break.

> **Important:** Back up your `.jks` keystore and passwords safely. Switching signing keys later requires uninstalling the old APK (always export a `.zip` backup from **Settings** first).

## 1. Generate a Keystore (once, on your own computer)
```bash
keytool -genkeypair -v \
  -keystore karkhana-release.jks \
  -alias karkhana \
  -keyalg RSA -keysize 2048 -validity 10000
```

## 2. Base64-encode the Keystore
- **Linux / macOS:**
  ```bash
  base64 -w 0 karkhana-release.jks
  ```
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("karkhana-release.jks"))
  ```

## 3. Add 4 GitHub Repository Secrets
Open **GitHub → Repo → Settings → Secrets and variables → Actions → New repository secret**:

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Single-line base64 string from Step 2 |
| `KEYSTORE_PASSWORD` | Password entered when creating the `.jks` |
| `KEY_ALIAS` | `karkhana` (or the alias you chose) |
| `KEY_PASSWORD` | Key password for that alias |

Every subsequent `v*` tag push will automatically sign `karkhana-vX.Y.Z.apk` with your private release keystore and delete the temporary keystore file when the job ends.
