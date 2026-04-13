# Ghosted Authenticator

Ghosted Authenticator is a RuneLite plugin for linking the currently logged-in Old School RuneScape account to a Ghosted profile with a browser pairing flow.

The plugin is designed to be safe for Plugin Hub review:

- It uses the RuneLite `accountHash` as the account key instead of trusting only the visible username.
- It never asks for Jagex or Discord credentials inside RuneLite.
- It uses user-initiated browser pairing instead of storing a web session inside the plugin.
- It uses RuneLite-provided `OkHttpClient`, `Gson`, and browser helpers instead of custom account/session hooks.

## Features

- Detects the currently logged-in RuneLite account and character name.
- Starts a short-lived Ghosted pairing request from inside RuneLite.
- Opens the Ghosted verification page in the system browser.
- Polls Ghosted for approval status until the link succeeds, expires, or conflicts.
- Shows the resulting linked state inside a sidebar panel.

## How Linking Works

1. Log into Old School RuneScape in RuneLite.
2. Open `Ghosted Authenticator` from the sidebar.
3. Click `Link Current Account`.
4. Approve the request in the browser after signing into Ghosted.
5. Return to RuneLite and wait for the plugin to confirm the link.

## Requirements

- RuneLite
- A Ghosted account
- Membership in the configured Ghosted Wise Old Man group
- Access to the Ghosted web app at `https://ghosted.smirkhub.com`

## Configuration

The plugin exposes a very small config surface:

- `Open browser automatically`
- `Show chat confirmation`
- `API base URL (advanced)`

The advanced API base URL should normally stay at the production default:

```text
https://ghosted.smirkhub.com
```

For local development against a local Ghosted app, use only the site origin:

```text
http://127.0.0.1:3000
```

Do not append `/api` to the configured base URL. The plugin adds the API routes itself.

## Privacy

When you choose `Link Current Account`, the plugin sends the following data to Ghosted:

- RuneScape account hash
- Current in-game username
- Optional launcher display name
- Plugin version

The plugin does not collect Discord credentials, Jagex credentials, or a reusable Ghosted login token.

## Development

This project targets Java 11 and `latest.release` of RuneLite.

Run the development client:

```bash
./gradlew run
```

Run tests:

```bash
./gradlew test
```

Build the slim jar:

```bash
./gradlew jar
```

## License

This project is licensed under the BSD 2-Clause License. See [LICENSE](LICENSE).
