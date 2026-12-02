# Kubernetes deployment validation

## Cluster and add-ons

Minikube v1.39.0 is running with the Docker driver. The Kubernetes node is
Ready on v1.37.0. `kubectl` v1.36.1 is available from Docker Desktop.

```text
minikube
type: Control Plane
host: Running
kubelet: Running
apiserver: Running
kubeconfig: Configured

NAME       STATUS   ROLES           VERSION
minikube   Ready    control-plane   v1.37.0
```

The `metrics-server` and `ingress` Minikube add-ons are enabled. The
metrics-server and ingress controller pods are Running; all core
`kube-system` pods are Running.

## Versioned images

Both application images were built and loaded into the Minikube image store.
The app Deployment uses version `1.0.0`; version `1.1.0` was used for the
rollout demonstration.

```text
restaurant-management-system-devops:1.0.0 e4472787bc3e
restaurant-management-system-devops:1.1.0 f58d4e3fdac3
docker.io/library/restaurant-management-system-devops:1.0.0
docker.io/library/restaurant-management-system-devops:1.1.0
```

## Deployed objects

All application objects are in namespace `omnino-nihilum`. The app Deployment
has two ready replicas. PostgreSQL has one ready replica and its 2 Gi
persistent volume claim is Bound.

```text
pod/postgres-85cc69c59b-zsnfs                       1/1 Running
pod/restaurant-management-system-676fccb6fb-9p6dk   1/1 Running
pod/restaurant-management-system-676fccb6fb-dl76b   1/1 Running

deployment.apps/postgres                       1/1
deployment.apps/restaurant-management-system   2/2

service/postgres                       ClusterIP   5432/TCP
service/restaurant-management-system   NodePort    8080:30080/TCP

persistentvolumeclaim/postgres-data   Bound   2Gi   RWO
```

## Configuration and application checks

The ConfigMap values are present in the application container:

```text
jdbc:postgresql://postgres:5432/restaurant
restaurant
all
3600
```

The container-side comparison confirmed that `DB_PASSWORD` and `JWT_SECRET`
were injected from the Secret. Secret contents were not included in this
report.

The Swagger UI opened in the browser at
`http://127.0.0.1:65269/swagger-ui/index.html`. The HTTP check returned:

```text
HTTP/1.1 200
Content-Type: text/html
```

## Update and rollback

The Deployment was updated to `1.1.0`, rolled out successfully, and rolled back
to `1.0.0`. The final Deployment image is
`restaurant-management-system-devops:1.0.0`.
