docker compose up -d --build --wait --wait-timeout 480
docker compose ps
docker compose up -d --scale event-server=2
docker compose stop event-server