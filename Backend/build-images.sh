#!/bin/sh
set -eu
cd "$(dirname "$0")"

for service in eureka-server gateway communication-service consultation-service \
    cours-service event-server game-service resource-service schedule-service
do
    docker build -t "autismcare/$service:local" "$service"
done
