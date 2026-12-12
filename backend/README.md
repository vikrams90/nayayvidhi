# FOLIO // PRESS Backend & Desktop / Mac Web Studio

Zero-dependency Node.js server providing:
1. **Desktop & Mac Web Magazine Studio** with live cover & article preview, Frame/Background/Media Frame design dock, inline image/video/PDF uploads, and instant publish to all Android devices.
2. **Shared Magazine Catalog & Media Streaming API** (`GET /api/issues`, `POST /api/issues`, `POST /api/media/upload`, byte-range MP4 video & PDF streaming).

## Start the Server

```bash
cd backend
node server.js
```

The server prints its connection URLs:
- **Desktop / Mac Studio**: `http://localhost:8787`
- **Android Emulator**: `http://10.0.2.2:8787`
- **Android Phone on the same Wi-Fi**: `http://<YOUR_PC_LAN_IP>:8787`

Plain HTTP is intended for temporary testing on a trusted local network only. Do not expose this
server or send sensitive data over the public internet. The Studio's admin routes remain blocked
over remote HTTP. Before deploying to a cloud provider, use HTTPS and configure the app and server
for the provider's secure endpoint.

## Configure the Studio Admin

The server does not create a default admin account. Set a unique username and a passcode of at
least 12 characters before the first start.

PowerShell:

```powershell
$env:ADMIN_USER = "studio-admin"
$env:ADMIN_PASSCODE = Read-Host "Enter a unique passcode of at least 12 characters"
node .\server.js
```

For an existing installation with the old built-in `admin` / `FOLIO2026` account, set both
environment variables before restarting. The server will replace that known default credential.
Passcodes are stored using salted scrypt; older password hashes are upgraded after a successful
sign-in. Failed sign-ins are rate-limited, and passcode changes require at least 12 characters.

## Run Integration Tests

```bash
node test-server.js
```
