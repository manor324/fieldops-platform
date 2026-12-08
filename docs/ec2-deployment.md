# AWS EC2 Single-Instance Deployment Runbook

This runbook covers deploying FieldOps (`postgres`, `backend`, `frontend`) on a single Ubuntu 24.04 EC2 instance using Docker Compose and Let's Encrypt TLS.

## 1. EC2 Security Group Rules

Configure inbound rules on the EC2 security group:

| Type | Port | Source | Purpose |
| :--- | :--- | :--- | :--- |
| SSH | 22 | Your IP /32 | Administration |
| HTTP | 80 | 0.0.0.0/0 | ACME challenge and HTTPS redirect |
| HTTPS | 443 | 0.0.0.0/0 | Application traffic |

Do not open ports `5432` (PostgreSQL) or `8080` (Spring Boot) publicly. Both services communicate exclusively over the internal `fieldops-internal` Docker bridge network.

## 2. Host Setup (Ubuntu 24.04)

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl gnupg certbot

sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
sudo chmod a+r /etc/apt/keyrings/docker.gpg

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo usermod -aG docker "$USER"
newgrp docker
```

## 3. Repository & Environment Configuration

```bash
git clone https://github.com/manor324/fieldops-platform.git
cd fieldops-platform
cp .env.example .env
```

Generate a strong database password and update `.env` and `nginx/nginx.prod.conf`:

```bash
openssl rand -base64 24
```

Set these required values in `.env`:

```dotenv
POSTGRES_DB=fieldops
POSTGRES_USER=fieldops
POSTGRES_PASSWORD=<generated-strong-password>
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/fieldops
SPRING_DATASOURCE_USERNAME=fieldops
SPRING_DATASOURCE_PASSWORD=<generated-strong-password>
SPRING_PROFILES_ACTIVE=prod
CORS_ALLOWED_ORIGINS=https://ops.example.com
COOKIE_SECURE=true
SWAGGER_ENABLED=false
DOMAIN_NAME=ops.example.com
CERTBOT_EMAIL=admin@example.com
```

Update `ops.example.com` in `nginx/nginx.prod.conf` to match your DNS hostname:

```bash
sed -i 's/ops.example.com/your-domain.com/g' nginx/nginx.prod.conf
```

## 4. Issue TLS Certificate (Certbot)

Ensure your DNS `A` record points to the EC2 public IP, then issue the initial certificate before starting Nginx on port 443:

```bash
sudo mkdir -p /var/www/certbot
sudo certbot certonly --standalone \
  -d your-domain.com \
  --email admin@your-domain.com \
  --agree-tos \
  --non-interactive
```

Add a renewal cron job (uses webroot while Nginx is running and reloads Nginx):

```bash
(sudo crontab -l 2>/dev/null; echo "15 3 * * * certbot renew --webroot -w /var/www/certbot --deploy-hook 'docker exec fieldops-nginx nginx -s reload'") | sudo crontab -
```

## 5. Build & Start Production Stack

```bash
docker compose -f docker-compose.prod.yml up -d --build
```

Spring Boot activates the `prod` profile (`application-prod.yml`) and runs `ProdConfigValidator` on startup. Missing secrets, short passwords (<12 chars), dev placeholders, or wildcard CORS origins will fail startup immediately.

## 6. Verification & Logs

Check service health:

```bash
docker compose -f docker-compose.prod.yml ps
curl -fsS https://your-domain.com/api/health
```

Expected response:

```json
{"database":"UP","status":"UP","service":"fieldops-backend"}
```

Inspect container logs (rotated automatically at 10 MB x 3 files):

```bash
docker compose -f docker-compose.prod.yml logs -f backend
docker compose -f docker-compose.prod.yml logs -f frontend
docker compose -f docker-compose.prod.yml logs -f postgres
```

## 7. Database Backup & Restore

Run an on-demand compressed backup (retains last 7 days in `backups/`):

```bash
./scripts/backup-db.sh
```

Schedule nightly UTC backups at 02:00:

```bash
(crontab -l 2>/dev/null; echo "0 2 * * * /home/ubuntu/fieldops-platform/scripts/backup-db.sh >> /home/ubuntu/fieldops-backup.log 2>&1") | crontab -
```

Restore from a backup file:

```bash
set -a; source .env; set +a
gunzip -c backups/fieldops_YYYYMMDDTHHMMSSZ.sql.gz | \
  docker compose -f docker-compose.prod.yml exec -T postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"
```
