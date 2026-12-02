# monogate

Registration steps for Keycloak (26.7+). Each step is a normal authenticator you put in your registration flow, so you pick the steps and their order there.

Early days: only the first step is in. More will follow.

## Steps

| Step | Does |
|---|---|
| `monogate-guard` | closes registration, or limits sign-ups per IP per hour |

### monogate-guard

Put it first in the registration flow. Settings on the step:

- `closed`: show a "registration is closed" page
- `maxPerIpPerHour`: limit for this realm (`0` = use the server limit)

Server limit, same for all realms:

```
KC_SPI_AUTHENTICATOR__MONOGATE_GUARD__PER_IP_PER_HOUR=20
```

A realm can set a lower limit, not a higher one.

## Build

```bash
mvn package
```

Copy `target/monogate.jar` to `/opt/keycloak/providers/` and run `kc.sh build`.

## License

Apache License 2.0
