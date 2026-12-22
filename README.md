# HORIC VPN ULTRA

Android WireGuard client with a dark custom interface.

## Build
GitHub Actions runs on every push to `main`. Open **Actions → Build HORIC VPN ULTRA APK** and download the `HORIC-VPN-ULTRA-debug` artifact after a successful run.

## Use
1. Create a WireGuard server and generate a client `.conf` file.
2. Install the APK and paste the full client configuration into the app.
3. Tap **ПОДКЛЮЧИТЬСЯ** and approve Android's VPN permission prompt.

The app uses the official WireGuard Android tunnel library. It can connect over Wi-Fi or mobile data when a reachable WireGuard server is configured.

## Important
- This repository does not include a VPN server. A server must be provisioned and configured separately.
- Do not commit or share client configuration files: they contain private keys.
- This app is a general privacy/networking client; it does not guarantee access to any third-party service or prevent account restrictions.
