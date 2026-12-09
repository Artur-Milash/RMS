# DVO-L4-3C8B52

# Restaurant Management System

This repository contains the Restaurant Management System and a Helm chart for the Kubernetes deployment from Lab 3.

## Helm chart

The chart is in [helm/rms-chart](helm/rms-chart).

`Chart.yaml` separates chart packaging metadata from the application image version:

- `version` is the chart package version and changes when the chart templates or default packaging change.
- `appVersion` describes the application version delivered by the chart. It does not control the container tag; `image.tag` in values controls the running image.

## Development and production values

| Parameter | Description | Default |
|---|---|---:|
| `replicaCount` | Application replica count | `1` |
| `image.repository` | Application image repository | `restaurant-management-system-devops` |
| `image.tag` | Application image tag | `1.0.0` |
| `image.pullPolicy` | Kubernetes image pull policy | `IfNotPresent` |
| `postgres.image.repository` | PostgreSQL image repository | `postgres` |
| `postgres.image.tag` | PostgreSQL image tag | `17` |
| `postgres.replicaCount` | PostgreSQL replica count | `1` |
| `postgres.database` | PostgreSQL database name | `restaurant` |
| `postgres.username` | PostgreSQL application username | `restaurant` |
| `postgres.password` | Development-only PostgreSQL password value | placeholder |
| `postgres.storageSize` | PostgreSQL persistent volume size | `2Gi` |
| `postgres.resources` | PostgreSQL requests and limits | dev defaults |
| `application.dbUsername` | Database username exposed to the application | `restaurant` |
| `application.jwtSecret` | Base64-encoded development-only JWT key | placeholder |
| `application.jwtExpirationSeconds` | JWT lifetime in seconds | `3600` |
| `application.springProfilesActive` | Spring profile | `all` |
| `application.accessLogEnabled` | Tomcat access log setting | `true` |
| `application.resources` | Application requests and limits | dev defaults |
| `service.type` | Kubernetes Service type | `NodePort` |
| `service.port` | Application Service port | `8080` |
| `persistence.enabled` | Create and mount the PostgreSQL PVC | `true` |
| `persistence.storageClass` | Optional PVC storage class | empty |
| `ingress.enabled` | Create the optional Ingress | `false` |
| `ingress.className` | Ingress class name | `nginx` |
| `ingress.host` | Ingress host | `rms.local` |

No real credentials are stored in the chart. Supply production secrets with `--set-string` or an external secrets workflow.

## Environment differences

Development defaults use one application replica, 250m/384Mi requests, 1 CPU/768Mi limits, image `1.0.0`, and no Ingress.

Production values use three application replicas, 500m/512Mi requests, 2 CPU/1Gi limits, image `1.1.0`, and Ingress enabled.

Compare generated manifests without installing:

```powershell
$helm = "$env:USERPROFILE\bin\helm3\helm.exe"
& $helm template dev helm/rms-chart --namespace rms-dev -f helm/rms-chart/values-dev.yaml
& $helm template prod helm/rms-chart --namespace rms-prod -f helm/rms-chart/values-prod.yaml
& $helm diff upgrade rms-dev helm/rms-chart --namespace rms-dev -f helm/rms-chart/values-dev.yaml
```

The Helm value priority, from highest to lowest, is `--set`, `-f` or `--values`, and the chart's `values.yaml`. Later `-f` files override earlier files. `--set` overrides both files.

## Environment installation

Install the development release:

```powershell
$helm = "$env:USERPROFILE\bin\helm3\helm.exe"
& $helm install rms-dev helm/rms-chart --namespace rms-dev --create-namespace -f helm/rms-chart/values-dev.yaml
```

Install the production release:

```powershell
$helm = "$env:USERPROFILE\bin\helm3\helm.exe"
& $helm install rms-prod helm/rms-chart --namespace rms-prod --create-namespace -f helm/rms-chart/values-prod.yaml
```

Open the development application:

```powershell
kubectl port-forward --namespace rms-dev service/rms-dev-rms-chart 18080:8080
```

Open `http://127.0.0.1:18080/swagger-ui/index.html`.

## Release lifecycle

```powershell
$helm = "$env:USERPROFILE\bin\helm3\helm.exe"
& $helm list --all-namespaces
& $helm get values rms-dev --namespace rms-dev --all
& $helm upgrade rms-dev helm/rms-chart --namespace rms-dev -f helm/rms-chart/values-dev.yaml --set image.tag=1.1.0
& $helm upgrade rms-dev helm/rms-chart --namespace rms-dev -f helm/rms-chart/values-prod.yaml
& $helm history rms-dev --namespace rms-dev
& $helm rollback rms-dev 2 --namespace rms-dev
& $helm test rms-dev --namespace rms-dev
& $helm uninstall rms-dev --namespace rms-dev
kubectl delete namespace rms-dev
```

Helm stores release revisions as `helm.sh/release.v1` Secrets in the release namespace. The Kubernetes label `mascot: pumpkin` is an ASCII-compatible Kubernetes label, and the `devops-lab/mascot` annotation preserves the literal mascot name.

## Validation

- Helm 3.19.4 is used.
- Minikube is running.
- Lab 3 manifests were removed before the Helm release was installed.
- The chart passed `helm lint`.
- Development and production manifests were generated with `helm template`.
- The development release deployed successfully, passed `helm test`, changed environment values, rolled back, and was uninstalled.
- Failed and successful revisions remain visible in `helm history` until the release is removed.

## Pod and Ingress notes

PostgreSQL data is stored in an enabled PVC by default. The chart preserves dynamic PVC names across releases through the release-based fullname. Ingress is disabled in development and enabled in production.

## Подяки

Автор дякує гарбузу за те, що жоден реліз не довелось відкотити до кошеняти.