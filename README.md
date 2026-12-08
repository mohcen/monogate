# monogate

Registration steps for Keycloak (26.7+). Each step is a normal authenticator you put in your registration flow, so you pick the steps and their order there.

Early days: a few steps are in, more will follow.

## Steps

| Step | Does |
|---|---|
| `monogate-guard` | closes registration, or limits sign-ups per IP per hour |
| `monogate-email-start` | asks for the email first and checks its domain |

### monogate-guard

Put it first in the registration flow. Settings on the step:

- `closed`: show a "registration is closed" page
- `maxPerIpPerHour`: limit for this realm (`0` = use the server limit)
- `maxPerSubnetPerHour`: same, but for a whole IPv4 /24 or IPv6 /64

Server limit, same for all realms:

```
KC_SPI_AUTHENTICATOR__MONOGATE_GUARD__PER_IP_PER_HOUR=20
KC_SPI_AUTHENTICATOR__MONOGATE_GUARD__PER_SUBNET_PER_HOUR=100
```

A realm can set a lower limit, not a higher one. Limits count started sign-ups, not page loads, per clock hour.

### monogate-email-start

Shows a page with only an email field. The email is kept for the next steps.

- `allowedDomains`: e.g. `example.org, *.example.com` (empty = any)
- `blockedDomains`: checked first

## Build

```bash
mvn package
```

Copy `target/monogate.jar` to `/opt/keycloak/providers/` and run `kc.sh build`.

## License

Apache License 2.0
