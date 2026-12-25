# Fundamentals Web

A separate plugin that serves Fundamentals data, and Essentials warps when Essentials is installed, over HTTP through [JWebAPI](https://github.com/retromcorg/JWebAPI). Install it next to Fundamentals and JWebAPI 1.2.0 or later; without it, Fundamentals has no web endpoints.

Every endpoint is a read-only GET that returns JSON.

| Path | Who can call it | Returns |
|---|---|---|
| `/api/v1/fundamentals/homes` | Signed-in player | That player's homes. |
| `/api/v1/fundamentals/account` | Signed-in player | That player's username, nickname, balance, last seen and home count. |
| `/api/v1/fundamentals/banks` | Signed-in player | The banks that player owns or is a member of, with balances. |
| `/api/v1/fundamentals/balancetop` | Anyone | The richest players, as `/balancetop` shows in game. |
| `/api/v1/essentials/warps` | Anyone | Every Essentials warp and its location. Only registered when Essentials is enabled. |

## Signed-in endpoints

These use JWebAPI's player session (see JWebAPI's `docs/SESSIONS.md`). The player is always the one who is signed in: there is no parameter to ask about someone else. From a website, call them with `fetch(url, { credentials: 'include' })`.

Besides JWebAPI's own errors (401 not signed in, 403 wrong website, 503 sign-in disabled), `homes` and `account` answer 404 `{"error":true,"error_message":"No player data"}` for a player who has never joined the server.

`homes`:

```json
{
  "uuid": "2cfc6452-a6b4-4c49-982e-492eaa3a14ec",
  "homes": [
    {"name": "base", "world_loaded": true, "world": "world", "x": 120, "y": 64, "z": -340},
    {"name": "oldworld", "world_loaded": false}
  ]
}
```

A home in a world that isn't loaded is listed without a location.

`account`:

```json
{
  "uuid": "2cfc6452-a6b4-4c49-982e-492eaa3a14ec",
  "username": "JohnyMuffin",
  "nickname": null,
  "balance": 1520.5,
  "online": false,
  "last_seen": 1798156800,
  "home_count": 2
}
```

`last_seen` is in Unix seconds.

`banks`:

```json
{
  "uuid": "2cfc6452-a6b4-4c49-982e-492eaa3a14ec",
  "banks": [
    {"name": "TownFund", "access": "OWNER", "balance": 50000.0},
    {"name": "Shop", "access": "MEMBER", "balance": 1200.0}
  ]
}
```

## Balance top

`/api/v1/fundamentals/balancetop?page=1&limit=10`. `limit` is at most 100.

```json
{
  "page": 1,
  "limit": 10,
  "total": 1834,
  "economy_size": 9120443.0,
  "updated_at": 1798156800,
  "entries": [
    {"rank": 1, "uuid": "2cfc6452-a6b4-4c49-982e-492eaa3a14ec", "username": "JohnyMuffin", "balance": 250000}
  ]
}
```

Balances are whole numbers and include the banks a player owns. Players with $1 or less aren't listed. The list is rebuilt at most once a minute, and any website may read it.

## Warps

`/api/v1/essentials/warps` exists only when the Essentials plugin is enabled on the server.

```json
{
  "updated_at": 1798156800,
  "warps": [
    {"name": "market", "world_loaded": true, "world": "world", "x": 15, "y": 70, "z": 220},
    {"name": "oldspawn", "world_loaded": false}
  ]
}
```

The list is public and re-read at most once a minute. If Essentials has `per-warp-permission` turned on, not every player may use every warp, so the endpoint answers 403 `{"error":true,"error_message":"Warps are not public on this server"}` instead of listing them.

## Adding routes

Routes for each data source sit in their own package under `routes` and are registered in `FundamentalsWeb.onEnable` under `/api/v1/<source>/`. Read anything from Fundamentals or Bukkit inside `callOnMainThread`.
