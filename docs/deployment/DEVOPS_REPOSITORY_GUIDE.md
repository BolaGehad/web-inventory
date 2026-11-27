# Apex Inventory — DevOps Repository Guide & AI Collaboration Manual

> **Purpose:** This document is the master specification and collaboration guide for the dedicated **DevOps repository** (`apex-inventory-devops`).  
> **Audience:** DevOps Engineers, Infrastructure Specialists, and any AI Coding Assistants (ChatGPT, Claude, Copilot, Gemini/Antigravity) contributing to the DevOps repository.

---

## 1. Scope & Technology Stack

The DevOps repository manages the entire infrastructure, provisioning, configuration, application packaging, and automated CI/CD lifecycle for Apex Inventory across AWS and Kubernetes:

| Capability | Tool / Technology | Purpose |
| :--- | :--- | :--- |
| **Infrastructure as Code (IaC)** | **Terraform** (>= 1.5) | Provisions AWS networking (VPC, Subnets, NAT, IGW), Security Groups, CloudFront, S3, RDS PostgreSQL 16, EC2 instances (K8s Nodes & Bastion), ALB, Lambda, and API Gateway. |
| **Configuration Management** | **Ansible** (>= 2.15) | Provisions EC2 operating systems (Ubuntu/Amazon Linux), installs runtimes (`containerd`), configures Kubernetes control plane and worker nodes via `kubeadm`, configures Bastion utilities (`kubectl`, `psql`, `helm`), and hardens security. |
| **Application Packaging** | **Helm 3** | Packages Kubernetes manifests for: <br>1. `inventory-service` (Deployment, Service, Ingress, HPA, ConfigMap, Secrets).<br>2. Ingress Controller (NGINX Ingress).<br>3. Observability (`kube-prometheus-stack` values for Prometheus & Grafana). |
| **CI/CD Pipelines** | **GitHub Actions** (or GitLab CI) | Linting, testing, building container images, Terraform validation/plan/apply, and Helm deployments across staging and production. |

---

## 2. Repository Directory Structure

Every engineer and AI agent must adhere strictly to the following directory layout:

```
apex-inventory-devops/
├── .github/
│   ├── workflows/
│   │   ├── pr-lint-validate.yml        # Validates Terraform (fmt/validate), Ansible (lint), and Helm (lint)
│   │   ├── terraform-plan-apply.yml    # Terraform plan on PR, manual/gated apply on main
│   │   ├── build-inventory-image.yml   # Builds & pushes Spring Boot Docker image to AWS ECR
│   │   └── deploy-helm.yml             # Deploys/upgrades Helm charts to K8s on EC2 via Bastion/Runner
│   └── pull_request_template.md        # Standardized PR checklist
│
├── terraform/                          # Infrastructure as Code
│   ├── environments/
│   │   ├── dev/
│   │   │   ├── main.tf
│   │   │   ├── variables.tf
│   │   │   ├── terraform.tfvars
│   │   │   └── outputs.tf
│   │   └── prod/
│   │       ├── main.tf
│   │       ├── variables.tf
│   │       ├── terraform.tfvars
│   │       └── outputs.tf
│   └── modules/
│       ├── vpc/                        # VPC, Subnets (Public, App, DB), NAT Gateway, Route Tables
│       ├── security_groups/            # ALB, Bastion, K8s Master/Workers, Lambda, and RDS rules
│       ├── s3_cloudfront/              # S3 SPA bucket, OAC, CloudFront edge distribution & routing
│       ├── rds/                        # RDS PostgreSQL 16, DB subnet group, parameter groups
│       ├── ec2_k8s/                    # EC2 instances for K8s Master & Worker nodes, IAM roles
│       ├── alb/                        # Public ALB, Listeners, Target Groups for K8s NodePort
│       ├── bastion/                    # Bastion EC2 host, SSM instance profile, cloud-init
│       └── lambda_apigw/               # Notification Lambda in VPC, HTTP API Gateway, IAM
│
├── ansible/                            # EC2 Node & OS Configuration
│   ├── ansible.cfg
│   ├── inventory/
│   │   ├── aws_ec2.yml                 # Dynamic AWS EC2 inventory plugin
│   │   ├── dev.ini                     # Static inventory fallback
│   │   └── prod.ini
│   ├── group_vars/
│   │   ├── all.yml                     # Common variables (k8s version, container runtime)
│   │   ├── k8s_masters.yml
│   │   ├── k8s_workers.yml
│   │   └── bastion.yml
│   ├── roles/
│   │   ├── common/                     # System updates, NTP, security hardening, cloudwatch agent
│   │   ├── containerd/                 # Installs and configures containerd with systemd cgroups
│   │   ├── k8s_base/                   # kubeadm, kubelet, kubectl installation
│   │   ├── k8s_master/                 # kubeadm init, CNI plugin installation (Calico/Flannel)
│   │   ├── k8s_worker/                 # kubeadm join workers into the cluster
│   │   └── bastion/                    # Installs psql, kubectl, helm, AWS CLI, and cluster kubeconfig
│   ├── playbooks/
│   │   ├── site.yml                    # Master playbook executing all roles in order
│   │   ├── setup-bastion.yml           # Prepares Bastion Host
│   │   └── bootstrap-cluster.yml       # Initializes and scales the K8s cluster
│   └── requirements.yml
│
├── helm/                               # Kubernetes Package Management
│   ├── charts/
│   │   └── inventory-service/          # Helm chart for Spring Boot inventory-service
│   │       ├── Chart.yaml
│   │       ├── values.yaml             # Base values
│   │       ├── values-dev.yaml
│   │       ├── values-prod.yaml
│   │       └── templates/
│   │           ├── deployment.yaml
│   │           ├── service.yaml
│   │           ├── ingress.yaml        # NGINX Ingress resource routing /api/v1/*
│   │           ├── hpa.yaml            # Horizontal Pod Autoscaler
│   │           ├── configmap.yaml      # Non-sensitive app config
│   │           └── secrets.yaml        # ExternalSecrets / SealedSecrets / Sealed template
│   └── third-party/                    # Values files for upstream Helm charts
│       ├── nginx-ingress-values.yaml   # Configured for NodePort (30080/30443) targeting ALB
│       └── kube-prometheus-stack-values.yaml # Configured for Spring Boot actuator scraping
│
├── scripts/                            # Operational & Helper Scripts
│   ├── setup-local-tools.sh            # Helper script to install dev tools
│   ├── test-db-connection.sh           # Test script to run from Bastion against RDS
│   └── generate-kubeconfig.sh          # Fetches kubeconfig from Master to Bastion
│
├── docs/                               # Architecture, Runbooks & Diagrams
│   ├── ARCHITECTURE.md
│   ├── RUNBOOK_K8S_DISASTER_RECOVERY.md
│   └── RUNBOOK_DATABASE_BACKUPS.md
│
├── handoffs/                           # Dedicated folder for completed work per engineer & service
│   ├── README.md                       # Instructions and standard HANDOFF_REPORT.md template
│   └── <coworker-name>/                # e.g., john-doe/
│       └── <service-completed>/        # e.g., vpc-and-rds-terraform/
│           ├── HANDOFF_REPORT.md       # Exact description of what was done, tests, & how to run
│           └── verification-logs.txt   # Attached logs, plans, or test proofs
│
├── AI_ACTIVITY_AUDIT_LOG.md            # MANDATORY: Every AI run/edit logs who, what, when, model, & tests
├── DEVOPS_COLLABORATION.md             # Shared state, claims, and handoff log for engineers & AI
├── .gitignore
├── .editorconfig
└── README.md
```

---

## 3. Rules of AI & Human Collaboration

To ensure smooth collaboration between team members and any AI assistants working on the repository, the following rules are **mandatory**:

### Rule 1: Mandatory AI Audit Log & Collaboration Handoff
Before and during any task:
1. **Log Every Run in `AI_ACTIVITY_AUDIT_LOG.md`:** Every time an AI agent makes an edit or runs a command, it **must** log:
   * Timestamp (UTC)
   * Coworker/Owner Name
   * AI Agent / Model Name
   * Branch / PR
   * Exact files modified and changes made
   * Verification command executed and output
2. **Claim the Task in `DEVOPS_COLLABORATION.md`:** Mark status as `IN_PROGRESS` before touching code, and update upon handoff.
3. **Archive Completed Service in `handoffs/<coworker>/<service>/`:** When a service or module is complete, create a folder under `handoffs/` containing a filled-out `HANDOFF_REPORT.md` and test logs.

### Rule 2: Separation of Concerns (Never Mix Layers)
* **Terraform owns:** AWS infrastructure resources (VPC, Subnets, EC2 instances, S3, RDS, CloudFront, ALB, Lambda, Security Groups).
* **Ansible owns:** Inside the EC2 OS (packages, users, `containerd`, `kubeadm`, CNI network, Bastion tools).
* **Helm owns:** Inside Kubernetes (Deployments, Services, Ingresses, ConfigMaps, Secrets, Prometheus metrics scraping).
* **CI/CD owns:** Automation and gluing the stages together.

> **Crucial Rule:** Do NOT use Terraform `local-exec` to run Ansible or bootstrap Kubernetes. Keep Terraform focused on cloud infrastructure provisioning, and trigger Ansible as a separate pipeline stage.

### Rule 3: Git Workflow & Branching
1. **Never commit directly to `main`.**
2. Create dedicated task branches:
   * `infra/<feature>` for Terraform.
   * `config/<feature>` for Ansible.
   * `helm/<feature>` for Kubernetes charts.
   * `cicd/<feature>` for pipelines.
3. Use Conventional Commits: `feat(terraform): add rds module`, `fix(helm): correct ingress path routing`.
4. Run formatting and linting locally before creating a PR:
   * `terraform fmt -check -recursive`
   * `tflint`
   * `ansible-lint`
   * `helm lint ./helm/charts/*`

### Rule 4: Secret Management & Sensitive Data
* **Never commit secrets**, plaintext passwords, private keys (`.pem`/`.id_rsa`), or AWS credentials to Git.
* Store passwords and database credentials in **AWS Secrets Manager** or **AWS SSM Parameter Store** (SecureString).
* Terraform should fetch sensitive values via data sources or input variables marked `sensitive = true`.
* In Kubernetes, use **External Secrets Operator** or Sealed Secrets to sync secrets directly from AWS Secrets Manager into Kubernetes Secrets.

---

## 4. End-to-End Workflow & Collaboration Pipeline

Here is the exact order of operations when setting up or modifying the system:

```mermaid
sequenceDiagram
    autonumber
    actor DevOps as DevOps Engineer / AI
    participant TF as Terraform Layer
    participant AWS as AWS Cloud (VPC, EC2, RDS, ALB)
    participant Ans as Ansible Layer
    participant K8s as EC2 K8s Nodes & Bastion
    participant Helm as Helm / K8s Layer
    participant App as Apex Inventory App

    DevOps->>TF: 1. Apply Terraform modules
    TF->>AWS: Provisions VPC, Subnets, S3/CloudFront, RDS, EC2 Instances, ALB, Lambda
    AWS-->>DevOps: Outputs (ALB DNS, RDS Endpoint, EC2 IPs, Bastion ID)

    DevOps->>Ans: 2. Run Ansible Playbooks (site.yml)
    Ans->>K8s: Configures Bastion (psql, kubectl), initializes K8s Master & joins Workers
    K8s-->>DevOps: K8s cluster READY (Nodes in Ready state)

    DevOps->>Helm: 3. Deploy Ingress Controller & Observability
    Helm->>K8s: Installs NGINX Ingress (NodePort) + Prometheus/Grafana

    DevOps->>Helm: 4. Deploy inventory-service Chart
    Helm->>K8s: Runs Pods, connects to RDS (inventory_db), registers with Ingress

    App->>AWS: 5. Full End-to-End Traffic flows through CloudFront -> ALB -> K8s
```

---

## 5. Standard `DEVOPS_COLLABORATION.md` Template

Every collaborator must initialize and maintain this file at the root of the DevOps repository:

```markdown
# DevOps Collaboration & Handoff Log

## 1. Active Task Claims
| Engineer / AI Agent | Task Description | Target Paths | Started At | Status |
|---|---|---|---|---|
| @john (DevOps) | Provision VPC and RDS modules | terraform/modules/vpc, rds | 2026-11-27 10:00 UTC | IN_PROGRESS |

## 2. Completed Milestones
| Date | Contributor | Branch | Commit | Scope / What Was Done | Verification Passed |
|---|---|---|---|---|---|
| 2026-11-27 | @john | infra/vpc-rds | 4a8bc12 | Initialized Terraform VPC & RDS | terraform validate & tflint |

## 3. Known Blockers & Cross-Team Notes
- *Note:* RDS PostgreSQL 16 requires two distinct databases (`inventory_db` and `notification_db`).
- *Note:* CloudFront forwards `/api/v1/*` to the ALB and `/api/notifications/*` to API Gateway.
```

---

## 6. Prompt Template for Your Coworker's AI

Give this prompt to whatever AI assistant (ChatGPT, Claude, Copilot, etc.) your coworker is using:

```text
You are a Senior DevOps and Cloud Infrastructure Architect working on the 'apex-inventory-devops' repository.

Your task is to build and maintain the infrastructure, configuration, and deployment automation for Apex Inventory.
Before writing any code:
1. Review the repository architecture, folder structure, and standards defined in 'DEVOPS_REPOSITORY_GUIDE.md'.
2. Strictly maintain separation of concerns:
   - Terraform for AWS cloud resources (VPC, Subnets, EC2, RDS, S3, CloudFront, ALB, Lambda, Security Groups).
   - Ansible for configuring the EC2 instances, setting up kubeadm/containerd, and configuring the Bastion host.
   - Helm for Kubernetes manifests (inventory-service, NGINX Ingress on NodePort, Prometheus/Grafana).
   - GitHub Actions for CI/CD pipelines.
3. Follow the security group matrix: RDS must only be reachable by K8s workers, Notification Lambda, and Bastion host.
4. Record your task claim, actions, and verification evidence in 'DEVOPS_COLLABORATION.md'.
```
