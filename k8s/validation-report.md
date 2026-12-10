# Kubernetes deployment validation

Validation date: 2026-12-08.

## Cluster and add-ons

Minikube v1.39.0 runs with the Docker driver and Kubernetes v1.37.0.
`kubectl` v1.36.1 is installed. The kubeconfig points to the running cluster.
The node is Ready, core `kube-system` pods are Running, the metrics-server
pod is Ready, and the ingress controller is Ready. Both requested add-ons
are enabled.

```text
minikube
type: Control Plane
host: Running
kubelet: Running
apiserver: Running
kubeconfig: Configured

NAME       STATUS   ROLES           VERSION
minikube   Ready    control-plane   v1.37.0

metrics-server-768f9f6999-f87w7    1/1 Running
ingress-nginx-controller           1/1 Running
```

`kubectl top pods --namespace restaurant-management-system` returned CPU
and memory metrics for the application and PostgreSQL pods.

## Versioned images

Both versioned application images are present in Minikube. The active
Deployment uses `1.0.0`; `1.1.0` was used for the rolling update.

```text
restaurant-management-system-devops:1.0.0 e4472787bc3e
restaurant-management-system-devops:1.1.0 f58d4e3fdac3
docker.io/library/restaurant-management-system-devops:1.0.0
docker.io/library/restaurant-management-system-devops:1.1.0
```

## Manifest and deployed-object checks

The eight manually maintained YAML manifests are in `k8s/`, each with the
required first-line method-guide identifier. They are valid UTF-8 with LF
line endings. All resources are in namespace `restaurant-management-system`.
The application has two ready replicas and PostgreSQL has one. The PostgreSQL
PVC is Bound at 2 Gi.

```text
pod/postgres-57dffccc7c-lx7fz                       1/1 Running
pod/restaurant-management-system-754684fb6d-74zxc   1/1 Running
pod/restaurant-management-system-754684fb6d-m92ql   1/1 Running

deployment.apps/postgres                       1/1
deployment.apps/restaurant-management-system   2/2

service/postgres                       ClusterIP   5432/TCP
service/restaurant-management-system   NodePort    8080:31770/TCP

persistentvolumeclaim/postgres-data   Bound   2Gi   RWO
```

The NodePort is dynamically assigned because port 30080 is occupied by a
pre-existing Service in the old `omnino-nihilum` namespace. That namespace
and its database PVC were left untouched to avoid deleting existing data.
The updated manifests and new deployment use the project namespace.

## Configuration and browser check

The application container received these ConfigMap values:

```text
DB_URL=jdbc:postgresql://postgres:5432/restaurant
DB_USERNAME=restaurant
SPRING_PROFILES_ACTIVE=all
JWT_EXPIRATION_SECONDS=3600
SERVER_TOMCAT_ACCESSLOG_ENABLED=true
```

A container-side non-empty check confirmed that `DB_PASSWORD` and `JWT_SECRET`
were injected. Secret contents were not printed.

The Swagger UI opened in the browser at
`http://127.0.0.1:18080/swagger-ui/index.html`. The page title was `Swagger UI`
and the API definition rendered. HTTP checks returned:

```text
/swagger-ui/index.html HTTP 200
/v3/api-docs HTTP 200
```

The local URL was provided by `kubectl port-forward` because the Minikube
Docker driver on Windows does not expose the NodePort directly to the host.

## Lifecycle demonstrations

Deleting application pod
`restaurant-management-system-754684fb6d-fdjp5` resulted in a new Ready pod
with a different name. Scaling the Deployment to four replicas produced four
ready Service endpoints. Thirty in-cluster requests completed successfully;
access logs showed requests on all four replicas.

The update and rollback were monitored with a temporary in-cluster probe
which was removed afterward:

```text
Update to 1.1.0: rollout successful; minimum available replicas 3/4;
probe results 72 OK, 0 FAIL.
Rollback to 1.0.0: rollout successful; minimum available replicas 3/4;
probe results 154 OK, 0 FAIL over the observed interval.
Final image: restaurant-management-system-devops:1.0.0
```

`kubectl rollout history` showed revisions 1, 3, 5, and 6. Revision 3 used
`1.1.0`; revision 6 used `1.0.0`.

## Diagnostic and recovery demonstration

Setting the image to
`restaurant-management-system-devops:does-not-exist` produced
`ImagePullBackOff`. Pod description and Events reported `Failed to pull
image`, `ErrImagePull`, and `Back-off pulling image`. Container logs were
read from a healthy replica, and `kubectl exec` successfully ran a shell
check without displaying Secret values. The headless validation terminal does
not allocate a TTY; the interactive `kubectl exec --stdin --tty ... -- sh`
command is documented in `README.md` for an interactive terminal.

The Deployment was restored to `1.0.0`, its rollout completed successfully,
and the final state returned to two ready application replicas. The
diagnostic probe pod was removed.
