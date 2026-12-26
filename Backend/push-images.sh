#!/bin/sh
# Construit les images puis les publie sur Docker Hub.
# Usage : docker login ; ./push-images.sh <utilisateur-dockerhub> [version]
set -eu
[ $# -ge 1 ] || { echo "Usage : $0 <utilisateur-dockerhub> [version]" >&2; exit 1; }
user=$1
version=${2:-latest}
cd "$(dirname "$0")"

./build-images.sh
docker build -t autismcare/frontend:local ../Frontend

for service in eureka-server gateway communication-service consultation-service \
    cours-service event-server game-service resource-service schedule-service frontend
do
    docker tag "autismcare/$service:local" "$user/autismcare-$service:$version"
    docker push "$user/autismcare-$service:$version"
done
