# SyncPass API Gateway

Gateway HTTP para SyncPass: enruta todo el tráfico al servicio API actual, agrega CORS de borde, rate limit por IP, request-id y logs.

## Rutas

- `/gw/health` → salud del gateway.
- `/**` → `UPSTREAM_URL` (API + panel servido por la API).

## Variables

| Variable | Default | Uso |
| --- | --- | --- |
| `UPSTREAM_URL` | `https://syncpass-production.up.railway.app` | Servicio destino |
| `PORT` | `8080` | Puerto |
| `RATE_LIMIT_PER_MINUTE` | `600` | Límite por IP |
| `CORS_ALLOWED_ORIGINS` | `*` | Orígenes permitidos |

## Local

```bash
./gradlew bootRun
curl http://localhost:8080/gw/health
curl http://localhost:8080/api/health
```

## Deploy

Railway, servicio `gateway` del proyecto `syncpass`, con `UPSTREAM_URL` apuntando al servicio API.
