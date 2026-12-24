# monogate

Registration steps for Keycloak (26.7+). Each step is a normal entry in your registration flow, and every app can have its own sign-up rules in the same realm.

## Steps

| Step | Where | Does |
|---|---|---|
| `monogate-scenario` | first in the registration flow | picks the settings per app |
| `monogate-guard` | registration flow | closes registration, limits sign-ups per IP and network |
| `monogate-email-start` | registration flow | asks for the email first, checks the domain, blocks throwaway mailboxes and simple bots |
| `monogate-email-otp` | registration flow | sends a code and checks it before the account exists |
| `monogate-invite` | registration flow | asks for an invite code |
| `monogate-profile-lock` | registration form | keeps the confirmed email and marks it verified |
| `monogate-terms` | registration form | asks for the terms and stores version and time |
| `monogate-rules` | registration form, last | sets groups, roles, attributes and required actions |
| `monogate-approval` | after the form | holds new users until an admin enables them |
| `monogate-broker-rules` | first broker login flow, last | the same rules for users from an identity provider |
| `monogate-access` | browser flow, after the login | lets a user into an app only when a condition matches |

`profile-lock`, `terms` and `rules` go after "Registration User Profile Creation". Every setting is explained on the step itself in the admin console.

[examples/multi-app-realm.json](examples/multi-app-realm.json) is a complete realm with four apps: a shop, a kiosk for guests, a partner portal with invite and approval, and an internal app without sign-up. Import it to try everything.

## Scenarios

One JSON object on `monogate-scenario`. A scenario lists its clients, and overrides or turns off steps by their short name:

```json
{
  "guest": {
    "clients": ["kiosk-*"],
    "email-otp": false,
    "rules": { "rules": [{ "if": "always", "then": ["join-group:/guests"] }] }
  },
  "partner": {
    "clients": ["partner-portal"],
    "email-start": { "allowedDomains": "partner.example" }
  },
  "default": { "invite": false, "approval": false }
}
```

The first match wins, `default` is used otherwise. A client can also name its scenario with the attribute `monogate.scenario`. Broken settings stop the sign-up and are logged, they never let anyone through.

Anyone can start a sign-up through any public app, and the account then exists in the whole realm. If an app is not for everyone, check that at login with `monogate-access`.

## Rules

```json
[
  { "if": "domain in [example.org, *.example.com]", "then": ["join-group:/staff", "grant-role:member"] },
  { "if": "invite(group)", "then": ["join-group:${invite(group)}"] },
  { "if": "client == web-* and not domain == example.org", "then": ["require-approval"] }
]
```

- Fields: `client`, `scenario`, `email`, `domain`, `username`, `idp`, `invite`, `source`, `attr(x)`, `claim(x)`, `invite(x)`, and `group(/x)`, `role(x)` for existing users
- Tests: `==`, `!=`, `in [a, b]`, or just the field to check that it is set. `*` matches anything. Combine with `and`, `or`, `not` and brackets.
- Actions: `join-group`, `grant-role` (`client/role` for client roles), `set-attr:name=value`, `add-action`, `remove-action`, `set-email-verified`, `require-approval`, `reject`

`attr(x)` is what the user typed, so don't base access on it. A group or role that doesn't exist stops the sign-up before the account is created.

## Invite codes

```json
{ "PARTNER-2027": { "group": "/partners", "maxUses": 50, "expires": "2027-12-31" } }
```

Other keys are free and can be used in rules as `invite(key)`. Adding `&invite=PARTNER-2027` to the registration link fills in the code.

## Server limits

```
KC_SPI_AUTHENTICATOR__MONOGATE_GUARD__PER_IP_PER_HOUR=20
KC_SPI_AUTHENTICATOR__MONOGATE_GUARD__PER_SUBNET_PER_HOUR=100
KC_SPI_AUTHENTICATOR__MONOGATE_EMAIL_OTP__PER_EMAIL_PER_HOUR=10
KC_SPI_AUTHENTICATOR__MONOGATE_EMAIL_START__DISPOSABLE_FILE=/opt/keycloak/conf/domains.txt
```

A realm can set a lower limit, not a higher one.

## With the other providers

- [monoflow](https://github.com/mohcen/monoflow) reacts to finished sign-ups with `sign-up(guest)`: tell an admin about a waiting partner, delete guests after 30 days, call a webhook. See [examples/workflows.json](examples/workflows.json).
- [monotheme](https://github.com/mohcen/monotheme) styles the pages and can give every app its own colours and logo.

Both are optional. monogate stores `monogate_scenario`, `monogate_client`, `monogate_invite`, `monogate_status` and the terms on the user.

## Build

```bash
mvn package
```

Copy `target/monogate.jar` to `/opt/keycloak/providers/` and run `kc.sh build`.

## License

Apache License 2.0
