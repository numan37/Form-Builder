# Form-Builder Local Development

```bash
cp .env.example .env
docker compose -f deploy/docker-compose.yml --env-file .env up -d --build
```

Frontend: http://localhost:5173  
API: http://localhost:8080  
Temporal UI: http://localhost:8082  
Keycloak: http://localhost:8081

Stop:

```bash
docker compose -f deploy/docker-compose.yml down -v
```
