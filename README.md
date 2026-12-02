# Restaurant Management System

## Running the services with Docker Compose

Run `docker compose up --build` to build
`restaurant-management-system-devops:1.1.0` and start PostgreSQL plus two API
instances from that image:

- The restaurant service is available at `http://localhost:8080`. It serves
  authentication, users, tables, reservations, products, menu items, recipe
  items, and supplies.
- The orders service is available at `http://localhost:8081`. It serves
  orders, order items, and bills.

Both instances use the same PostgreSQL database and JWT settings. This keeps
the existing relationships between orders, menu items, tables, and users
working. The `restaurant` and `orders` Spring profiles select which API
controllers each instance exposes. Running without an active profile (or with
the `all` profile) keeps every endpoint available for local development.

`GET /api/orders` returns 100 orders by default. Use `?page=0&size=100` to
request a specific page; page numbers are zero-based and `size` is limited to
200. `X-Total-Count` and `X-Total-Pages` describe the full result, and the
`Link` response header provides next/previous page URLs.

## Continuous integration and delivery

GitHub Actions runs independent build, Checkstyle, and test jobs for the
restaurant and orders services on every pull request and branch push. It then
builds and scans a separate local container image for each service. Branch
pushes publish images to GitHub Container Registry; pushes to `master` also
update the `latest` tag. The commit SHA tag is published for every branch push.
Publishing uses the workflow's `GITHUB_TOKEN`, so no registry credentials need
to be stored in the repository.

To require these checks before merging, protect the `master` branch in
repository settings. Require a pull request, disable direct pushes, and select
`Build and test (restaurant)`, `Build and test (orders)`,
`Container image (restaurant)`, and `Container image (orders)` as required
status checks. The publishing jobs are push-only and should not be required.
Ensure the Actions workflow permissions allow packages to be written. The
workflow requests `packages: write` only for its publishing job.

To demonstrate that the protection blocks a failing change, push a temporary
branch with a deliberately incorrect expectation in an existing test, then
open a pull request to `master`. Confirm a build-and-test check fails and the
merge button is blocked. Close the pull request without merging and delete the
temporary branch afterward.

The published image names are
`ghcr.io/<owner>/rms-restaurant` and `ghcr.io/<owner>/rms-orders`. Pull an
image using its commit SHA tag or, for the `master` branch, `latest`:

```sh
docker pull ghcr.io/<owner>/rms-restaurant:<commit-sha>
docker run --rm -p 8080:8080 -e DB_URL=jdbc:postgresql://host.docker.internal:5432/restaurant -e DB_USERNAME=restaurant -e DB_PASSWORD=restaurant ghcr.io/<owner>/rms-restaurant:<commit-sha>
```

Set the GHCR package visibility in the GitHub package settings if the images
need to be publicly pullable.

## Kubernetes deployment

The manifests in `k8s/` deploy the application and PostgreSQL in the
`omnino-nihilum` namespace. The application runs two replicas and is reachable
through a NodePort service. PostgreSQL data is stored in a persistent volume
claim.

On Windows, install and start Docker Desktop; its `kubectl` client is sufficient
for this cluster. Install Minikube v1.39.0 from the official project release.
Verify both commands before starting the cluster:

```powershell
minikube version
kubectl version --client
```

Build two versioned application images:

```powershell
docker build --file DockerFile --build-arg APP_VERSION=1.0.0 --tag restaurant-management-system-devops:1.0.0 .
docker build --file DockerFile --build-arg APP_VERSION=1.1.0 --tag restaurant-management-system-devops:1.1.0 .
```

Start the local cluster, check its node and system pods, enable the requested
add-ons, and apply all Kubernetes objects from the repository root:

```powershell
minikube start --driver=docker
kubectl get nodes
kubectl get pods --namespace kube-system
minikube addons enable metrics-server
minikube addons enable ingress
minikube image load restaurant-management-system-devops:1.0.0
minikube image load restaurant-management-system-devops:1.1.0
kubectl apply --filename k8s/
kubectl get pods,deployments,replicasets,services,persistentvolumeclaims --namespace omnino-nihilum
```

Wait for the application deployment to become ready, then obtain a local URL:

```powershell
kubectl rollout status deployment/restaurant-management-system --namespace omnino-nihilum
minikube service restaurant-management-system --namespace omnino-nihilum --url
```

Open the returned URL followed by `/swagger-ui/index.html` in a browser. The
Swagger UI and OpenAPI endpoints are public in this application.

The application deployment initially uses image version `1.0.0`. Demonstrate
an update to `1.1.0` and a rollback with:

```powershell
kubectl set image deployment/restaurant-management-system application=restaurant-management-system-devops:1.1.0 --namespace omnino-nihilum
kubectl rollout status deployment/restaurant-management-system --namespace omnino-nihilum
kubectl rollout undo deployment/restaurant-management-system --namespace omnino-nihilum
```

`rms-config` provides `DB_URL`, `DB_USERNAME`, `JWT_EXPIRATION_SECONDS`,
`POSTGRES_DB`, `POSTGRES_USER`, and `SPRING_PROFILES_ACTIVE`. The `rms-secret`
provides `POSTGRES_PASSWORD` and `JWT_SECRET`. The checked-in Secret contains
only local lab credentials; replace them and use an external secret store for
non-local environments. Verify that settings reached an application
container without printing secret contents:

```powershell
kubectl exec deployment/restaurant-management-system --namespace omnino-nihilum -- printenv DB_URL DB_USERNAME SPRING_PROFILES_ACTIVE JWT_EXPIRATION_SECONDS
$secretValues = kubectl exec deployment/restaurant-management-system --namespace omnino-nihilum -- printenv DB_PASSWORD JWT_SECRET
if ($LASTEXITCODE -ne 0 -or $secretValues.Count -ne 2 -or [string]::IsNullOrWhiteSpace($secretValues[0]) -or [string]::IsNullOrWhiteSpace($secretValues[1])) { throw "Secret values were not injected" }
Write-Output "Secret values are present"
```

The deployment, service, browser, and environment checks are recorded in
`k8s/validation-report.md`. The local application images are versioned and
loaded into Minikube; no `latest` tag is used by the Kubernetes Deployment.

## Acknowledgements

The author thanks zucchini for the encouragement.
