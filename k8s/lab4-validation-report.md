# DVO-L4-3C8B52

# Lab 4 Helm validation report

## 6. Environment comparison

The chart was rendered for `rms-dev` and `rms-prod` without installing it.

- Development: one application replica, dev CPU and memory resources, image tag `1.0.0`, Ingress disabled.
- Production: three application replicas, 500m/512Mi requests, 2 CPU/1Gi limits, image tag `1.1.0`, Ingress enabled.

Rendered object names are release-based: `dev-rms-chart-*` and `prod-rms-chart-*`.

Value priority is `--set` above `-f` or `--values`, and those files override chart `values.yaml`. Later `-f` files override earlier `-f` files.

## 7. Verification and installation

`helm lint helm/rms-chart` passed with zero errors. Both environment values files rendered successfully with `helm template`.

The Lab 3 namespace and objects were removed before Helm installation.

Development installation:

```powershell
helm install rms-dev helm/rms-chart --namespace rms-dev --create-namespace -f helm/rms-chart/values-dev.yaml --wait --timeout 5m
```

The release reached revision 2 after correcting a development-only Base64 JWT value. PostgreSQL, ConfigMap, Secret, PVC, application Deployment, PostgreSQL Deployment, and both Services became ready.

Release listing showed `rms-dev` with status `deployed`. Effective values showed:

- `replicaCount: 1`
- `image.tag: 1.0.0`
- `ingress.enabled: false`

Helm state was stored in Kubernetes Secrets with names matching `sh.helm.release.v1.rms-dev.vN` in namespace `rms-dev`.

## 8. Release lifecycle

Revision 2 was the first successful deployed revision.

Revision 3 changed `image.tag` from `1.0.0` to `1.1.0` with `--set`.

Revision 4 attempted to apply production values, including 5 Gi storage, and failed because the Minikube storage class does not support PVC expansion. The production values file was corrected to preserve the existing 2 Gi volume.

Revision 5 successfully applied production values:

- three application replicas;
- 500m/512Mi to 2 CPU/1Gi application resources;
- image tag `1.1.0`;
- Ingress enabled.

Revision 6 rolled back to revision 2. Effective values returned to one replica, image tag `1.0.0`, development resources, and Ingress disabled.

`helm test rms-dev --namespace rms-dev` succeeded for the test Pod.

`helm uninstall rms-dev --namespace rms-dev` removed the release objects, and deleting namespace `rms-dev` removed the namespace. Final checks showed no Helm release and no namespace or application objects.

## 9. Chosen additional task

Task 9b was implemented: the chart includes a Helm test hook Pod in `templates/tests/test-connection.yaml`. The Pod is annotated with `helm.sh/hook: test` and was executed successfully with `helm test`.

## Label and annotation result

Every chart-rendered workload and resource has the Helm labels and `devops-lab/mascot-approved: "true"`. Kubernetes label values only support ASCII characters, so the `mascot` label uses `pumpkin`; the annotation `devops-lab/mascot: "гарбуз"` preserves the literal mascot name.
