# Lab 3 Demonstration

## 1. Images

```powershell
docker build --file DockerFile --build-arg APP_VERSION=1.0.0 --tag restaurant-management-system-devops:1.0.0 .
docker build --file DockerFile --build-arg APP_VERSION=1.1.0 --tag restaurant-management-system-devops:1.1.0 .
minikube image load restaurant-management-system-devops:1.0.0
minikube image load restaurant-management-system-devops:1.1.0
docker image ls --filter reference=restaurant-management-system-devops
```

## 2. Cluster

```powershell
minikube start --driver=docker
minikube addons enable metrics-server
minikube addons enable ingress
kubectl get nodes
kubectl get pods --namespace kube-system
```

## 3. Namespace and deployment

```powershell
kubectl apply --filename k8s/
kubectl get namespace restaurant-management-system
kubectl get pods,deployments,replicasets,services,persistentvolumeclaims --namespace restaurant-management-system
kubectl rollout status deployment/restaurant-management-system --namespace restaurant-management-system
```

## 4. Open the application

```powershell
kubectl port-forward --address 127.0.0.1 service/restaurant-management-system 18080:8080 --namespace restaurant-management-system
```

Open `http://127.0.0.1:18080/swagger-ui/index.html`.

## 5. Check ConfigMap and Secret

```powershell
kubectl exec deployment/restaurant-management-system --namespace restaurant-management-system -- sh -c 'printenv DB_URL DB_USERNAME SPRING_PROFILES_ACTIVE JWT_EXPIRATION_SECONDS'
kubectl exec deployment/restaurant-management-system --namespace restaurant-management-system -- sh -c 'test -n "$DB_PASSWORD" && test -n "$JWT_SECRET" && echo "Secret values are present"'
```

## 6. Restart and scale

```powershell
$namespace = "restaurant-management-system"
$pod = kubectl get pods --namespace $namespace --selector app.kubernetes.io/name=restaurant-management-system --output "jsonpath={.items[0].metadata.name}"
kubectl delete pod $pod --namespace $namespace
kubectl get pods --namespace $namespace --watch
```

After the pod returns, press `Ctrl+C`, then run:

```powershell
kubectl scale deployment/restaurant-management-system --replicas=4 --namespace $namespace
kubectl rollout status deployment/restaurant-management-system --namespace $namespace
kubectl get endpointslices --namespace $namespace --selector kubernetes.io/service-name=restaurant-management-system --output wide
kubectl scale deployment/restaurant-management-system --replicas=2 --namespace $namespace
```

## 7. Update and rollback

```powershell
kubectl rollout history deployment/restaurant-management-system --namespace $namespace
kubectl set image deployment/restaurant-management-system application=restaurant-management-system-devops:1.1.0 --namespace $namespace
kubectl rollout status deployment/restaurant-management-system --namespace $namespace
kubectl rollout undo deployment/restaurant-management-system --namespace $namespace
kubectl rollout status deployment/restaurant-management-system --namespace $namespace
kubectl rollout history deployment/restaurant-management-system --namespace $namespace
kubectl get deployment restaurant-management-system --namespace $namespace --output "jsonpath={.spec.template.spec.containers[0].image}"
```

## 8. Image-pull error

```powershell
kubectl set image deployment/restaurant-management-system application=restaurant-management-system-devops:does-not-exist --namespace $namespace
kubectl get pods --namespace $namespace --watch
```

After `ImagePullBackOff` appears, press `Ctrl+C`, then run:

```powershell
kubectl describe pods --namespace $namespace --selector app.kubernetes.io/name=restaurant-management-system
kubectl get events --namespace $namespace --sort-by=.lastTimestamp
kubectl set image deployment/restaurant-management-system application=restaurant-management-system-devops:1.0.0 --namespace $namespace
kubectl rollout status deployment/restaurant-management-system --namespace $namespace
```

## 9. Container log and shell

```powershell
$runningPod = kubectl get pods --namespace $namespace --selector app.kubernetes.io/name=restaurant-management-system --field-selector=status.phase=Running --output "jsonpath={.items[0].metadata.name}"
kubectl logs $runningPod --namespace $namespace
kubectl exec --stdin --tty $runningPod --namespace $namespace -- sh
```
