# Kubernetes Deployment

## 1. Build and push images

Replace `your-registry` with your Docker Hub org or private registry.

```powershell
docker build -t your-registry/flipkart-v3-fix-eureka-server:latest -f eureka-server/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-config-server:latest -f config-server/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-api-gateway:latest -f api-gateway/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-user-service:latest -f user-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-product-service:latest -f product-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-order-service:latest -f order-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-payment-service:latest -f payment-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-notification-service:latest -f notification-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-cart-service:latest -f cart-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-inventory-service:latest -f inventory-service/Dockerfile .
docker build -t your-registry/flipkart-v3-fix-review-service:latest -f review-service/Dockerfile .
```

```powershell
docker push your-registry/flipkart-v3-fix-eureka-server:latest
docker push your-registry/flipkart-v3-fix-config-server:latest
docker push your-registry/flipkart-v3-fix-api-gateway:latest
docker push your-registry/flipkart-v3-fix-user-service:latest
docker push your-registry/flipkart-v3-fix-product-service:latest
docker push your-registry/flipkart-v3-fix-order-service:latest
docker push your-registry/flipkart-v3-fix-payment-service:latest
docker push your-registry/flipkart-v3-fix-notification-service:latest
docker push your-registry/flipkart-v3-fix-cart-service:latest
docker push your-registry/flipkart-v3-fix-inventory-service:latest
docker push your-registry/flipkart-v3-fix-review-service:latest
```

## 2. Update Kubernetes secrets

Edit `k8s/base/secret.yaml` before deployment:

- `DB_PASSWORD`
- `REDIS_PASSWORD`
- `JWT_SECRET`
- `MAIL_USERNAME`
- `MAIL_PASSWORD`

If you will use a private registry, create an image pull secret and add it to the deployments or default service account.

## 3. Update production image names

Edit `k8s/overlays/prod/kustomization.yaml` and replace every `your-registry/...` image with your actual registry path.

## 4. Deploy

```powershell
kubectl apply -k k8s/overlays/prod
```

For a local cluster where images are loaded directly into the node runtime:

```powershell
kubectl apply -k k8s/overlays/local
```

## 5. Verify

```powershell
kubectl get pods -n flipkart
kubectl get svc -n flipkart
kubectl rollout status deployment/api-gateway -n flipkart
kubectl rollout status deployment/user-service -n flipkart
kubectl rollout status deployment/product-service -n flipkart
kubectl rollout status deployment/order-service -n flipkart
kubectl rollout status deployment/payment-service -n flipkart
kubectl rollout status deployment/notification-service -n flipkart
kubectl rollout status deployment/cart-service -n flipkart
kubectl rollout status deployment/inventory-service -n flipkart
kubectl rollout status deployment/review-service -n flipkart
```

## Notes

- `notification-service` has `MANAGEMENT_HEALTH_MAIL_ENABLED=false` in Kubernetes so pod health does not fail on external SMTP TLS issues.
- The current manifests still use in-cluster service discovery through Eureka and Config Server.
- `api-gateway` is exposed as a `NodePort` service. For a real environment, put an Ingress or LoadBalancer in front of it.
