# Docker Compose stack validation

## Scope and setup

On 2026-12-21, the stack at main commit `1733398` was built and tested on Docker Engine 29.9.3 with Docker Compose 5.7.0. The test used a new Compose project, network and PostgreSQL volume. The existing SkillGap stack was running, so the resolved Compose configuration was isolated with project-specific container names, loopback-only host ports and a newly generated local JWT secret. Service definitions, images, dependencies, health checks and internal network addresses were otherwise unchanged.

The validation found that the production frontend used a hardcoded backend URL and that Nginx omitted the port from the forwarded host. This branch changes the production API URL to `/api/v1` and preserves the host port so browser requests use the same-origin proxy. The browser journey below was run after rebuilding the frontend with those changes.

The build used Docker's existing build cache; it was not a no-cache build. The PostgreSQL volume was initially empty. The default `local` Spring profile populated the demonstration question bank. The model and course catalog came from the ML image. No production configuration or data was used.

For a standard local installation, follow the [README](../../README.md#construire-et-lancer-localement): create `.env` from `.env.example`, generate a Base64 secret of at least 32 bytes, make ports 4200, 8080, 8000, 5432 and 6379 available, and run:

```sh
docker compose config --quiet
docker compose up --build -d
docker compose ps
curl -fsS http://localhost:4200/api/v1/health
curl -fsS http://localhost:8000/api/v1/health
docker compose exec -T redis redis-cli ping
```

`docker compose down` removes the containers and network while retaining the PostgreSQL volume. It does not erase learner data. Do not remove the volume unless its data is no longer needed.

## Results

| Check | Result |
| --- | --- |
| Build and startup | All three application images built; PostgreSQL, Redis, ML and backend passed their configured health checks, and Nginx started. |
| Frontend and proxy | Nginx served the application HTML and `/api/v1/health` returned backend status `UP` through the frontend port. |
| ML and Redis | The ML health endpoint reported `healthy` and a loaded model version. Redis returned `PONG`; gap prediction and recommendation cache keys appeared after the learner journey. |
| Learner journey | Through the frontend API proxy, registered and signed in a new learner, selected Cloud Architect, completed a 10-question assessment, generated a two-milestone curriculum and completed one milestone. The API reported 50% progress. |
| Browser journey | Playwright registered and signed in a separate learner, selected Cloud Architect, completed the assessment, generated a three-milestone curriculum and completed one milestone. After signing out and back in, the dashboard displayed the assessment and 33% progress. |
| PostgreSQL persistence | Ran `docker compose down` without deleting the volume and recreated the stack. A fresh login recovered the target profession, assessment history, completed milestone and 50% progress. |

The API journey can be repeated on a clean local stack using the operations and payloads in [the backend API contract](../api-contracts/backend-api.yaml): register and log in; list jobs; select a target job; start an assessment; submit answers for its questions; generate the curriculum; and mark a milestone completed. After recreating the containers without removing the volume, log in again and compare `/users/me`, `/assessments/history`, and `/learners/me/learning-path/curriculum/active`.

## Limitations

- The Cloud Architect curriculum included an unrelated course, "Breastfeeding: Public Health Perspectives", for Cost Optimization. The model and catalog integration responded, but recommendation relevance needs investigation; this validation does not establish its quality.
- Browser verification covered one learner journey in headless Chromium. It was not a comprehensive visual or cross-browser review.
- The isolated run used different loopback host ports because the default ports and fixed container names were already in use. A fresh run of the unmodified Compose file on the default ports was not performed.
- Redis is configured without persistence. The restart check covers PostgreSQL data, not Redis cache survival.
- This is a local development configuration. Database credentials and the default JWT secret in Compose are not suitable for production; use a distinct secret in `.env` and do not commit it.
- The result is a point-in-time check. Base images and the ML Python requirements are not fully pinned, so later builds may resolve different versions.
