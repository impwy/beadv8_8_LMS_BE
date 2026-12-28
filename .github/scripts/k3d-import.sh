#!/usr/bin/env bash
# 개인 운영(labtop) k3d node에 이미지를 넣는다. deploy.yml이 노트북 runner에서 배포 전에 실행한다.
# 노트북 docker로 GHCR에서 받은 뒤(runner가 GITHUB_TOKEN으로 로그인), node마다 containerd에 직접 넣는다.
# k3d image import는 큰 이미지를 넣다 끊긴 적이 있어(2026-12-28) 쓰지 않는다. 넣은 뒤 node마다 이미지가 있는지 확인한다.
# 사용법: k3d-import.sh <이미지>   예: ghcr.io/impwy/beadv8_8_lms_be/member-app:sha-<40자>
set -euo pipefail

image=${1:?이미지를 주세요}
cluster=${K3D_CLUSTER:-hapbang}

docker pull -q "$image" > /dev/null
nodes=$(docker ps --filter "label=k3d.cluster=$cluster" --format '{{.Names}} {{.Label "k3d.role"}}' | awk '$2 == "server" || $2 == "agent" { print $1 }')
[ -n "$nodes" ] || { echo "::error::k3d 클러스터 $cluster의 node를 찾지 못했습니다." >&2; exit 1; }
for node in $nodes; do
  docker save "$image" | docker exec -i "$node" ctr -n k8s.io images import - > /dev/null
  docker exec "$node" crictl inspecti "$image" > /dev/null
  echo "넣음: $node ← $image"
done
# node에 넣었으면 노트북 docker의 사본은 지운다. 배포마다 이미지가 쌓이지 않게 한다.
docker image rm "$image" > /dev/null || true
