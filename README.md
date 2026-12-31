<p align="center">
  <img src="images/icon/preview.png" width="128" alt="Ralysnd" />
</p>

<h1 align="center">Ralysnd</h1>

<p align="center"><b>A multi-protocol VPN & Cloudflare control client for Android, Windows and Linux.</b><br/>
Dark-first, fast, private — no account, no ads, no tracking.</p>

> **Ralysnd is based on [MiliConfig VPN](https://github.com/miladjahani/Milinovpn) by Milad Jahani (GPL-3.0).**
> It keeps every feature of the original and adds its own name, identity and design system.
> See [NOTICE](NOTICE) for the full credits.

## Features

- **One-tap Cloudflare deployment** — a guided setup wizard deploys private Workers & Pages from your own Cloudflare account (Domain Fronting, ECH and Tor fallback included).
- **Multi-engine core** — Xray Core+ (Xray-core with kernel SNI-Spoofing), Mihomo (Clash.Meta), Concord, Aether, Psiphon, Tor + lyrebird, WARP, MASQUE, Serverless and the Swarm 0-RTT engine, each with live status and node selection.
- **Protocols** — VLESS (Reality, TLS, WebSocket, gRPC, XHTTP), VMess, Trojan, Shadowsocks, WireGuard, Hysteria2 and chain proxies.
- **Mihomo routes** — one node per purpose (AI, streaming, development, social…), picked by hand or by the Smart picker; per-route exit IPs on the dashboard.
- **Ralysnd Hub** — a bundled Clean IP pool with country filters, one-tap TCP Fragment presets (`Ralysnd Balanced`, `Ralysnd Aggressive DPI Bypass`, `Ralysnd Stealth`, `Ralysnd High-Speed`), WARP OBF profiles, DNS / anti-sanction presets and live Panel IP sync.
- **Real scanner** — live Cloudflare IPs and WARP/MASQUE endpoints tuned to your ISP.
- **Everyday tools** — per-app proxy, routing rules, DNS/FakeDNS, LAN sharing, live logs, speed test, config import/export.

## Design: Ralysnd Aurora

Ralysnd ships its own design system, distinct from the upstream app:

- **Dark-first deep-navy surfaces** with a single electric accent per palette, and a refined light theme.
- **Brand gradient** — indigo-violet `#6C5CE7` → cyan `#00D1FF` — on the circular power orb, the connected hero card, the active tab and the logo.
- **Eight palettes:** Ralysnd Aurora (default), Glacier, Nebula, Verdant, Solar Flare, Crimson, Midnight Gold, Graphite.
- **Typography:** Manrope (with Vazirmatn for Persian), a full type scale from display to label.
- **One radius & spacing scale** (hero 32 · card 20 · small 14 · dialog 26 · input 14; 4-pt spacing), pill buttons and chips, hairline borders instead of heavy shadows.
- **Geometric "R" monogram** for the launcher, adaptive/monochrome icons, splash, status bar, Windows and Linux. Regenerate every size with `python3 scripts/make_brand_assets.py`.

## Downloads

Each release carries:

| Platform | Asset |
| --- | --- |
| Android (per ABI) | `ralysnd-<version>-<abi>.apk` (`arm64-v8a`, `armeabi-v7a`, `x86_64`) |
| Android (all ABIs) | `ralysnd-<version>-universal.apk` |
| Windows x64 | `ralysnd-<version>-windows-x64-setup.exe` (installer) and `ralysnd-<version>-windows-x64-portable.zip` |
| Linux x64 | `ralysnd-<version>-linux-x64.tar.gz` — unpack and run `./ralysnd` |

Android application id: `com.ralysnd.vpn`. The in-app updater checks
`https://github.com/Raalysnd/ralysnd/releases` — change `UpdateChecker.repository` in
`lib/services/updates.dart` if you publish from a different repository.

## Building an APK with GitHub Actions

1. Push this source to your GitHub repository (for example `Raalysnd/ralysnd`).
2. Create a release keystore **once** and keep two offline backups:
   ```bash
   keytool -genkeypair -v -keystore release.p12 -storetype PKCS12 \
     -alias ralysnd -keyalg RSA -keysize 4096 -validity 10000
   base64 -w0 release.p12 > release.p12.b64
   ```
3. Add four repository secrets under **Settings → Secrets and variables → Actions**:

   | Secret | Value |
   | --- | --- |
   | `KEYSTORE_BASE64` | contents of `release.p12.b64` |
   | `KEYSTORE_PASSWORD` | keystore password |
   | `KEY_ALIAS` | `ralysnd` (the alias you chose) |
   | `KEY_PASSWORD` | key password (for PKCS12 usually the same as the store password) |

4. Make sure `version:` in `pubspec.yaml` and `kAppVersion` in `lib/version.dart` match, then push a matching tag:
   ```bash
   git tag v4.9.11 && git push origin v4.9.11
   ```
   (or run **Actions → Release → Run workflow**, or push a `release/v4.9.11` branch).
5. `.github/workflows/release.yml` builds the Go/NDK cores (Xray, Psiphon), fetches Tor, Aether and geo data, runs `flutter analyze` and `flutter test`, signs split + universal APKs, then builds the Windows installer and Linux archive and attaches everything to the GitHub release.

Never change the keystore after users install a release: Android refuses updates signed with a different key. Never commit `release.p12`, `android/key.properties` or `android/keystore/` (all git-ignored).

### Local desktop builds

```bash
sudo apt-get install ninja-build libgtk-3-dev libx11-dev libxi-dev libsecret-1-dev libjsoncpp-dev
bash scripts/fetch_tor_bridges.sh
(cd worker && npm install --no-package-lock && npm run minify)
flutter pub get
flutter build linux --release     # build/linux/x64/release/bundle
flutter build windows --release   # on Windows: build/windows/x64/runner/Release
```

## Credits & license

Ralysnd is free software under the [GNU GPL v3.0](LICENSE). It is a fork of
[MiliConfig VPN](https://github.com/miladjahani/Milinovpn) by **Milad Jahani**, also GPL-3.0;
the engines it downloads at build time (MiLi-Core, MiLi-Mihomo, Xray-core, Mihomo, Psiphon,
Tor, Concord, Aether) keep their own licenses. Fonts: Manrope and Vazirmatn (SIL OFL 1.1,
`assets/fonts/OFL-*.txt`). Full list in [NOTICE](NOTICE).
