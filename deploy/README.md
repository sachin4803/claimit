# Putting ClaimIt online

You do not need this for the demonstration. A laptop is enough for that.

You need a Linux server with Docker, a domain name that points to it, and an email account that can send through SMTP.
A server usually costs money. With the AI check, plan for at least 8 GB of memory.

1. Copy the repo to the server.
2. Copy `deploy/.env.example` to `deploy/.env` and fill it in.
3. If you want nearby safe places, run `bash local/fetch-safe-places.sh` once.
4. Go to `deploy` and run `docker compose up -d --build`.

To turn on the AI check, set `CLAIMIT_AI_CHECK=true` in `.env`, then run:

```bash
docker compose --profile ai up -d --build
docker compose exec ollama ollama pull llama3.2
```

This setup uses HTTPS, asks people to confirm their email, and slows down password guessing.

Before you invite people:

- Sign up yourself, to check that the emails arrive.
- Plan a daily backup of the `mysql-data` and `photos` volumes.
- Decide who reads the project's email address. Paused users write there.
