# GitHub APK Release Guide

This repository includes a GitHub Actions workflow (`.github/workflows/release-apk.yml`) that runs unit tests, builds the Android APK, generates a SHA-256 checksum, and publishes both files to **GitHub Releases**.

## 1. (Optional) Configure Signed Release Keystore Secrets

If you want production-signed **release** APKs, generate a keystore with the `upload` alias (matching `app/build.gradle.kts`) and add three repository secrets in GitHub under **Settings → Secrets and variables → Actions**:

### Generate a keystore locally
```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

### Base64-encode the keystore
```bash
base64 -w 0 my-upload-key.jks
```
*(On macOS use `base64 -i my-upload-key.jks | pbcopy`.)*

### Add GitHub Repository Secrets
| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded contents of `my-upload-key.jks` |
| `STORE_PASSWORD` | Keystore password you set above |
| `KEY_PASSWORD` | Key password for the `upload` alias |

> Never commit `my-upload-key.jks` to Git (it is ignored in `.gitignore`). If these secrets are not configured yet, the `auto` mode will build and publish a `debug`-signed pre-release APK instead so you can test immediately.

## 2. Publish a GitHub Release

### Option A: Push a version tag
```bash
git tag v1.0.0
git push origin v1.0.0
```

### Option B: Run manually from GitHub
1. Open your repository's **Actions** tab on GitHub.
2. Select **Release Android APK**.
3. Click **Run workflow**, enter a tag name (e.g., `v1.0.0`), pick `auto`, `release`, or `debug`, and run.

Once finished, the `.apk` and `.sha256` files will appear under **Releases** and as downloadable workflow artifacts.
