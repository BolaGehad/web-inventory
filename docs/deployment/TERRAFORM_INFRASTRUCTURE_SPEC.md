# Apex Inventory — AWS Infrastructure Specification for Terraform

> **Document Audience:** Infrastructure Engineers, DevOps Engineers, and AI Code Assistants building Terraform modules.  
> **Purpose:** This specification details the complete AWS infrastructure requirements for deploying the **Apex Inventory** system using Terraform.

---

## 1. Executive Summary & Architecture Overview

Apex Inventory is a multi-branch restaurant inventory management system consisting of:
1. **Frontend:** React Single Page Application (SPA).
2. **Backend 1 (Inventory Management Service):** Java 21 / Spring Boot 3+ containerized service running on a **self-managed Kubernetes cluster hosted on AWS EC2 instances**.
3. **Backend 2 (Notification Management Service):** Serverless AWS Lambda function processing event notifications and serving notification inbox APIs.
4. **Database:** Single **Amazon RDS PostgreSQL 16** instance hosting two logically isolated databases: `inventory_db` and `notification_db`.
5. **Edge / CDN:** **AWS CloudFront** acting as the single public entry point, routing traffic to S3, the Kubernetes Application Load Balancer, and API Gateway.
6. **Administrative Access:** A secure **Bastion Host (Jumpbox)** for database maintenance and Kubernetes administration.
7. **Observability:** **Prometheus** and **Grafana** deployed within the Kubernetes cluster.

```
                                      [ Users / Browsers ]
                                                │
                                                ▼
                                    [ AWS CloudFront (CDN) ]
                                    ┌───────────┼───────────┐
                       Path: /*     │   /api/v1/*   │       │ /api/notifications/*
                                    ▼           │           ▼
                          [ S3 Static Bucket ]  │   [ AWS API Gateway (HTTP) ]
                         (React SPA via OAC)    │           │
                                                │           ▼
                                                │   [ Notification Lambda ]
                                                │    (VPC-attached Lambda)
                                                ▼           │
                                  [ Public AWS ALB ]        │
                                          │                 │
             ┌────────────────────────────┴─────────────┐   │
             │ AWS VPC (Private Subnets)                │   │
             │                                          │   │
             │  [ K8s EC2 Worker Nodes ]                │   │
             │   ├── Ingress Controller (NodePort)      │   │
             │   ├── inventory-service Pods             │   │
             │   └── Prometheus & Grafana Pods          │   │
             │           │                              │   │
             └───────────┼──────────────────────────────┼───┘
                         │                              │
                         ▼                              ▼
                 ┌──────────────────────────────────────────────┐
                 │ Amazon RDS PostgreSQL 16                     │
                 │  - inventory_db                              │
                 │  - notification_db                           │
                 └──────────────────────────────────────────────┘
```

---

## 2. Networking Architecture (VPC & Subnets)

### 2.1 VPC Design
* **CIDR Block:** `10.0.0.0/16` (or organization-assigned CIDR).
* **Availability Zones:** Minimum **2 AZs** (e.g., `us-east-1a` and `us-east-1b`) for High Availability.
* **DNS Settings:** `enable_dns_hostnames = true`, `enable_dns_support = true`.

### 2.2 Subnet Allocation
Deploy 3 tiers of subnets across 2 AZs (total 6 subnets):

1. **Public Subnets (`10.0.1.0/24`, `10.0.2.0/24`):**
   * Attached to **Internet Gateway (IGW)**.
   * Houses:
     * AWS Application Load Balancer (ALB).
     * Bastion Host EC2 instance.
     * NAT Gateway(s) (1 per AZ or 1 shared in primary AZ for cost-saving in non-prod).
2. **Private App Subnets (`10.0.10.0/24`, `10.0.20.0/24`):**
   * Default route `0.0.0.0/0` points to NAT Gateway.
   * Houses:
     * Kubernetes Control Plane EC2 instances.
     * Kubernetes Worker Node EC2 instances.
     * AWS Lambda VPC ENIs (Elastic Network Interfaces).
3. **Private Database Subnets (`10.0.30.0/24`, `10.0.40.0/24`):**
   * **Isolated:** No route to Internet Gateway or NAT Gateway.
   * Houses:
     * Amazon RDS PostgreSQL Subnet Group.

---

## 3. Terraform Resource Specifications

### 3.1 Edge Layer: CloudFront & S3 (Frontend SPA)

#### S3 Bucket:
* **Bucket Configuration:** Private, block all public access (`aws_s3_bucket_public_access_block`).
* **Encryption:** `aws:kms` or `AES256`.
* **Versioning:** Enabled.
* **Access:** Accessible **only** by CloudFront via **Origin Access Control (OAC)** (`aws_cloudfront_origin_access_control`).

#### CloudFront Distribution:
* **Origins:**
  1. **S3 Origin:** The S3 bucket holding React `dist/` files.
  2. **ALB Origin:** Custom HTTPS origin pointing to the Public Application Load Balancer (forwarding `/api/v1/*`).
  3. **API Gateway Origin:** Custom HTTPS origin pointing to API Gateway (forwarding `/api/notifications/*`).
* **Cache Behaviors:**
  * **Default (`/*`):** Targets S3.
    * Cache policy: CachingOptimized (or custom with index.html no-cache).
    * CloudFront Function or Viewer Request function rewriting extensionless URL paths to `/index.html` (for React client-side routing).
  * **Behavior `/api/v1/*`:** Targets the ALB.
    * Cache policy: Disabled (`Managed-CachingDisabled`).
    * Origin request policy: `Managed-AllViewerExceptHostHeader`.
    * Allowed methods: `GET, HEAD, OPTIONS, PUT, POST, PATCH, DELETE`.
  * **Behavior `/api/notifications*`:** Targets API Gateway.
    * Cache policy: Disabled (`Managed-CachingDisabled`).
    * Origin request policy: `Managed-AllViewerExceptHostHeader`.
    * Allowed methods: `GET, HEAD, OPTIONS, PUT, POST, PATCH, DELETE`.

---

### 3.2 Compute Layer 1: Self-Managed Kubernetes on EC2

#### EC2 Instances:
* **Operating System:** Ubuntu 22.04 LTS or Amazon Linux 2023.
* **Control Plane Nodes:** 1 instance for dev/staging (`t3.medium`), 3 instances across AZs for production HA.
* **Worker Nodes:** Minimum 2 instances (`t3.large` or `m6i.large`), managed via an EC2 Auto Scaling Group (ASG) or explicit instances in private subnets.
* **Storage:** 50GB–100GB gp3 EBS volumes.
* **IAM Instance Profile (`aws_iam_instance_profile`):**
  * Permissions for SSM Session Manager (`AmazonSSMManagedInstanceCore`).
  * Permissions for EBS CSI driver or cloud provider integration if needed.
  * Permissions for Kubernetes worker nodes to invoke Lambda (`lambda:InvokeFunction`).

#### Application Load Balancer (ALB):
* **Scheme:** Internet-facing (placed in Public Subnets).
* **Listeners:** HTTPS (Port 443) with ACM certificate (or HTTP 80 during initial setup).
* **Target Group:** Targets Kubernetes Worker Node EC2 instances on the Ingress Controller's **NodePort** (e.g., TCP port `30080` for HTTP or `30443` for HTTPS).
* **Health Check:** Path `/actuator/health` or Ingress health check path (`/healthz`).

---

### 3.3 Compute Layer 2: Serverless (Notification Service)

* **AWS Lambda Function:**
  * **Runtime:** Node.js 20.x or Java 21 depending on build artifacts.
  * **VPC Configuration:** Placed inside **Private App Subnets** with a dedicated Lambda Security Group.
  * **Environment Variables:**
    * `NOTIFICATION_DB_URL`: JDBC/Connection string pointing to RDS `notification_db`.
    * `NOTIFICATION_DB_USER`: `notification_app`.
    * `NOTIFICATION_DB_PASSWORD`: Pulled from AWS Secrets Manager or SSM Parameter Store.
* **AWS API Gateway (HTTP API v2):**
  * Integrated directly with the Notification Lambda function.
  * JWT Authorizer validating RS256 tokens issued by the Inventory Service (`/api/v1/auth/login`).
  * CloudFront forwards `/api/notifications/*` directly to this API Gateway.

---

### 3.4 Database Layer: Amazon RDS PostgreSQL 16

* **Engine:** PostgreSQL 16.x.
* **Instance Class:** `db.t4g.medium` (adjust for prod sizing).
* **Storage:** 20GB–100GB gp3, storage autoscaling enabled.
* **Subnet Group:** Placed exclusively in **Private Database Subnets**.
* **Publicly Accessible:** **`false`** (strictly internal).
* **Multi-AZ:** Optional for staging; recommended for production.
* **Database Architecture Note:**
  * RDS creates the default database (e.g., `postgres` or `inventory_db`).
  * Provisioning or an init script must ensure two independent logical databases exist:
    1. `inventory_db` (owned by user `inventory_app`)
    2. `notification_db` (owned by user `notification_app`)
  * **Rule:** No cross-database queries or foreign keys between the two databases.

---

### 3.5 Management & Bastion Host

* **EC2 Instance:** `t3.micro` or `t3.small` in the **Public Subnet**.
* **Access Method:**
  * **Primary (Recommended):** AWS Systems Manager (SSM) Session Manager. Does **not** require opening public SSH port 22.
  * **Secondary:** Key-pair SSH restricted by Security Group to specific company/VPN IPs.
* **Tools to install on Bastion (via cloud-init / user_data):**
  * `kubectl`
  * `postgresql-client` (`psql`)
  * `helm`
  * AWS CLI v2

---

### 3.6 Observability: Prometheus & Grafana

Prometheus and Grafana run **inside the Kubernetes cluster** on EC2 worker nodes:
* **Prometheus:**
  * Deployed via Helm (`kube-prometheus-stack`).
  * Configured with a `ServiceMonitor` or scrape annotations targeting:
    * `inventory-service` at path `/actuator/prometheus` on port `8080`.
    * Node exporter daemonsets (for EC2 host CPU, RAM, Disk).
* **Grafana:**
  * Data source automatically configured to internal Prometheus service (`http://prometheus-operated:9090`).
  * Persistent storage using EBS CSI driver or local volume.
  * Access: Accessed via Kubernetes port-forwarding through the Bastion Host (`kubectl port-forward svc/grafana 3000:80`) or via an internal authenticated ALB path.

---

## 4. Security Groups & Firewall Rules Matrix

| Security Group | Inbound Rules | Outbound Rules |
| :--- | :--- | :--- |
| **`sg_alb`** (Public ALB) | • TCP 443 (HTTPS) from CloudFront IP prefix list (or `0.0.0.0/0`)<br>• TCP 80 (HTTP) redirect | • TCP NodePort (e.g. `30080`, `30443`) to `sg_k8s_workers` |
| **`sg_bastion`** (Bastion EC2) | • TCP 22 (SSH) from trusted admin IPs only (or empty if using SSM) | • All outbound (to Private Subnets for maintenance) |
| **`sg_k8s_masters`** | • TCP 6443 (K8s API) from `sg_bastion` and `sg_k8s_workers`<br>• TCP 2379-2380 (etcd) from `sg_k8s_masters`<br>• TCP 22 from `sg_bastion` | • All outbound to `sg_k8s_workers` |
| **`sg_k8s_workers`** | • TCP NodePort (e.g. `30080`) from `sg_alb`<br>• TCP 10250 (Kubelet) from `sg_k8s_masters`<br>• Overlay network (Flannel/Calico: UDP 8472 / 4789 / IP-in-IP) from `sg_k8s_workers` & `sg_k8s_masters`<br>• TCP 22 from `sg_bastion` | • TCP 5432 to `sg_rds`<br>• HTTPS 443 to NAT Gateway (for container image pulls and Lambda invoke) |
| **`sg_lambda`** (Notification) | • None (invoked internally via AWS API Gateway and SDK) | • TCP 5432 to `sg_rds`<br>• HTTPS 443 to VPC endpoints / NAT |
| **`sg_rds`** (PostgreSQL) | • TCP 5432 from `sg_k8s_workers`<br>• TCP 5432 from `sg_lambda`<br>• TCP 5432 from `sg_bastion` | • None required |

---

## 5. Implementation Roadmap for the Terraform Engineer

Please structure the Terraform codebase cleanly into modular components:

```
terraform/
├── environments/
│   ├── dev/
│   └── prod/
└── modules/
    ├── vpc/             # VPC, subnets, IGW, NAT Gateways, route tables
    ├── security_groups/ # All interconnected security groups
    ├── s3_cloudfront/   # S3 private bucket, OAC, CloudFront distribution
    ├── rds/             # PostgreSQL 16 instance, subnet groups, parameter groups
    ├── ec2_k8s/         # Master & worker EC2 instances, ASG, IAM roles, user_data
    ├── alb/             # Public ALB, target groups for K8s NodePort, listeners
    ├── bastion/         # Bastion host EC2, IAM SSM role, user_data
    └── lambda_apigw/    # Notification Lambda, API Gateway v2, VPC integration
```

### Critical Handoff Outputs Needed from Terraform:
1. `cloudfront_distribution_domain`: The URL the user visits in the browser.
2. `s3_frontend_bucket_name`: The S3 bucket name where CI/CD uploads `frontend/dist/`.
3. `alb_dns_name`: The ALB domain used for backend API verification.
4. `rds_endpoint`: PostgreSQL connection endpoint (hostname:port).
5. `bastion_instance_id` / `bastion_public_ip`: Connection target for engineers.
6. `api_gateway_endpoint`: Direct URL of the Notification API Gateway.
