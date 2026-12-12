# Ikna Zero-Storage E2EE Relay

An optional HTTPS relay so two open Ikna devices can pair and sync across different networks, including when a VPN prevents a direct connection. No account or cloud database is required by the relay.

## Privacy and transport
- **No persistent message storage:** The bundled relays queue ciphertext in memory only. They remove queued chunks on pickup. Chunks expire after 30 seconds, are never delivered after expiry, and are pruned on subsequent queue activity.
- **End-to-end encryption (E2EE):** Ikna encrypts every frame locally with **AES-256-GCM** (fresh 96-bit CSPRNG nonce per frame, AAD bound to opaque channel ID + sender slot) before sending it to the relay.
- **Visible metadata:** The relay sees opaque routing IDs and ciphertext, not the plaintext of deck or review data. Its host or reverse proxy can see ordinary connection metadata such as IP addresses, request timing, and message sizes, and may log it. Use a host you trust.
- **LAN stays primary:** There is no default relay. Ikna tries a direct connection first; a configured relay can be used if that connection is unavailable.

## Option 1: Free Deploy on Cloudflare Workers (\$0/month)
Cloudflare Workers + Durable Objects Free Tier covers 100,000 requests/day at \$0.

```bash
cd tools/relay/cloudflare-worker
npx wrangler login
npx wrangler deploy
```

Wrangler prints your HTTPS URL (for example `https://ikna-e2ee-relay.<your-subdomain>.workers.dev`).

## Option 2: Self-Host Anywhere with Node.js 18+ (zero npm dependencies)
Put it behind any HTTPS reverse proxy (Caddy, Nginx, Fly.io, Render, etc.):

```bash
PORT=8787 node tools/relay/server.mjs
```

## Using in Ikna
1. Open **Settings → Data → Internet relay (VPN and different networks)** on one device and paste your `https://...` URL, then tap **Save relay**.
2. Create a new QR code or pairing code. It includes the relay URL for the second device.
3. Keep both apps open. They try a direct LAN connection first and can use the relay if that connection is unavailable. To remove the relay setting on a device, clear the URL and save.
