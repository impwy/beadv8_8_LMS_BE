# 개인 운영(labtop) CI/CD

운영 기준 브랜치는 개인 저장소(impwy)의 `dev`다. dev에 push하면 바뀐 앱만 테스트·발행하고 노트북 k3d(`k3d-hapbang`)에 무중단으로 배포한다. 팀 저장소와 EC2·AWS는 쓰지 않는다.

```
dev push ─► Publish and deploy (GitHub-hosted)
            ├ images: GHCR에 없는 앱 고르기 (ghcr.io/impwy/beadv8_8_lms_be/<앱>:sha-<커밋>)
            ├ ci: 고른 앱만 테스트, jar(customer-support는 native) 만들기
            ├ build: 이미지 발행
            └ deploy ─► Deploy (노트북 self-hosted runner, environment prod)
                         ├ 지금 도는 이미지와 비교해 바뀐 앱 고르기
                         ├ k3d-import.sh: GHCR에서 받아 k3d node마다 넣기
                         └ k3s-deploy.sh: 앱마다 apply → rollout status, 실패하면 그 앱만 rollout undo
```

## 무중단

- 앱마다 `apps/<앱>/k8s/overlays/prod`가 `maxSurge 1, maxUnavailable 0`으로 새 pod가 Ready가 된 뒤 기존 pod를 내린다.
- 두 k3d node(core-data, app-observe)는 같은 노트북의 컨테이너라 node pool은 선호(preferred)로만 둔다. app-observe는 메모리 예약이 거의 다 차 있어 required면 새 pod를 띄울 자리가 없다.
- 내릴 pod는 `preStop sleep 5`로 Envoy가 endpoint를 빼는 동안 기다린 뒤 종료 신호를 받는다. Spring Boot는 받던 요청을 마치고 내린다(graceful shutdown 기본값).
- 웹소켓(채팅·알림)은 pod가 바뀔 때 끊기고 프론트가 다시 연결한다.
- 노트북 전체 메모리 여유가 새 pod 하나(최대 832Mi)보다 작으면 rollout이 시간 초과로 실패하고 그 앱은 이전 버전 그대로 남는다.

## runner

- 노트북 사용자 서비스 `actions-runner-hapbang-be`(FE는 `actions-runner-hapbang-fe`), 라벨 `hapbang-deploy`, `KUBECONFIG=~/.kube/hapbang.yaml`.
- 공개 저장소라 외부 기여자의 PR workflow는 승인 후에만 돈다(Settings → Actions → fork PR 승인 정책 `all_external_contributors`). 바꾸지 않는다.
- environment `prod`는 dev 브랜치만 허용한다.

## 수동 배포·롤백

```bash
gh workflow run deploy.yml --ref dev -R impwy/beadv8_8_LMS_BE                       # dev 최신, 바뀐 앱만
gh workflow run deploy.yml --ref dev -R impwy/beadv8_8_LMS_BE -f sha=<커밋> -f apps="member-app"   # 롤백
```

## 클러스터에만 있는 설정

- 챗봇 Ollama 설정 ConfigMap `auxiliary-ollama-v2`(Windows 사설 주소가 들어 있어 저장소에 두지 않는다). auxiliary-app overlay가 참조하므로 없으면 새 pod가 뜨지 않는다.
- SealedSecret 원문(`~/.hapbang-labtop/prod-secrets.env`)과 봉인 키는 Mac에만 있다.
