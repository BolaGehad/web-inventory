# CloudFront and S3 frontend hosting

`infra/cloudfront-s3/template.yaml` provisions a private, encrypted, versioned S3 bucket and CloudFront distribution. CloudFront uses OAC with signed requests; public S3 access is blocked. A CloudFront Function rewrites extensionless application routes to `index.html` only on the S3 behavior. API errors therefore pass through unchanged.

## Origins and routing

- `/api/v1/*` → Inventory HTTPS origin hostname.
- `/api/notifications*` → API Gateway HTTP API hostname from the Notification SAM stack.
- All other paths → private S3 SPA origin.

Both API behaviors disable caching and forward viewer headers except `Host`, including `Authorization`, `X-Branch-Id`, content type, and query values. Local development uses Vite's proxy (`http://localhost:8080` for Inventory and `http://localhost:3000` for SAM local API); there is no production Nginx hop. CloudFront provides the production edge routing.

## Provision and publish

1. Deploy the Notification SAM stack and Inventory API first. The Inventory hostname must be publicly reachable through HTTPS (normally an ALB/API hostname).
2. Deploy the template in `infra/cloudfront-s3` with `InventoryApiOriginDomain` and `NotificationApiOriginDomain` set to hostnames only, without `https://` or paths.
3. Build the existing frontend with `npm ci` and `npm run build` in `frontend/`.
4. Upload the generated `frontend/dist/` contents to the output `FrontendBucketName` using an authorized deployment identity, then invalidate `/*` on `CloudFrontDistributionId` so the new SPA entry point is visible immediately.
5. Open `CloudFrontDomainName`; verify a nested SPA route returns the application, Inventory calls include the branch header, notification calls reach API Gateway, and neither API response is cached.

The template uses the CloudFront default certificate/domain. A production branded domain requires an ACM certificate in `us-east-1`, DNS validation, and a distribution alias; these values are intentionally left as environment-specific deployment configuration. Template YAML syntax can be checked locally with PyYAML. Run `sam validate --lint` and a CloudFormation change-set review when AWS SAM/credentials are available; do not treat YAML parsing alone as AWS semantic validation.
