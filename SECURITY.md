# Security Policy

## Reporting a Security Issue

If you find a security problem, leaked credential, or unexpected behavior in Deen Space, please report it privately before posting publicly so it can be fixed quickly.

- Use GitHub's **Security → Report a vulnerability** button on this repository if enabled, or open an issue without including sensitive details and request a private contact.

## How Deen Space Protects Users

- **Minimal permissions:** Only `INTERNET` and `VIBRATE` are requested.
- **HTTPS only:** Android cleartext (`http://`) traffic is disabled app-wide via `network_security_config.xml`.
- **Verified updates:** In-app update checks and downloads only accept HTTPS URLs from trusted GitHub hosts and verify the APK SHA-256 checksum published on the release page.
- **Private storage:** Downloaded audio stays inside app-private storage, and cached update files are excluded from cloud backups.
- **No dynamic code execution:** The app does not load external executable code or embed WebViews.

## Supported Versions

Only the latest release on the [**Releases**](https://github.com/linux070/deen-space-app-/releases/latest) page receives fixes and updates.
