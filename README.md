<div align="center">

# JavaHelloWorld

**A minimal Java 21 + Maven application, built, tested and packaged by a Jenkins Declarative Pipeline on AWS EC2 and triggered automatically by GitHub webhooks.**

![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.8%2B-C71A36?logo=apachemaven&logoColor=white)
![Jenkins](https://img.shields.io/badge/Jenkins-2.580.3_LTS-D24939?logo=jenkins&logoColor=white)
![AWS EC2](https://img.shields.io/badge/AWS-EC2-FF9900?logo=amazonaws&logoColor=white)
![Ubuntu](https://img.shields.io/badge/Ubuntu-26.04_LTS-E95420?logo=ubuntu&logoColor=white)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Repository Structure](#repository-structure)
- [Getting Started (Local)](#getting-started-local)
- [CI/CD Pipeline](#cicd-pipeline)
- [Infrastructure Setup Guide](#infrastructure-setup-guide)
- [Security Hardening](#security-hardening)
- [Troubleshooting](#troubleshooting)

---

## Overview

JavaHelloWorld is a deliberately small project for learning continuous integration end to end. The application only prints a greeting. The tooling around it is the point of the project:

- A **Maven** project targeting **Java 21**.
- A **Declarative Pipeline** (`Jenkinsfile`) stored alongside the code.
- A **Jenkins controller** and a separate **SSH build agent**, each on its own AWS EC2 instance.
- A **GitHub webhook** that starts a build on every push.

| Component | Technology |
|---|---|
| Language / runtime | Java 21 (OpenJDK) |
| Build tool | Apache Maven 3.8+ |
| CI server | Jenkins 2.580.3 (LTS) |
| Source hosting | GitHub |
| Cloud | AWS EC2, region `ap-south-2` (Hyderabad) |
| Operating system | Ubuntu Server 26.04 LTS |

## Architecture

```mermaid
flowchart LR
    Dev([Developer]) -->|git push| GH[GitHub repository]
    GH -->|"webhook: POST /github-webhook/"| JC["Jenkins controller<br/>EC2, port 8080"]
    JC -->|"SSH, port 22"| AG["Build agent<br/>EC2, label: vinod"]
    AG --> ART[["JAR artifact<br/>java-hello-world-1.0.0.jar"]]
```

1. A developer pushes a commit to `main`.
2. GitHub sends a `POST` request to the Jenkins webhook endpoint.
3. The Jenkins controller schedules the `java-cicd` job, which is pinned to agents with the label `vinod`.
4. The controller connects to the agent over SSH, and all pipeline stages run on the agent.
5. The packaged JAR is archived and appears on the job page as the last successful artifact.

## Repository Structure

```text
.
├── src/             # Application and test sources
├── screenshoot/     # Screenshots used in this README
├── .gitignore
├── Jenkinsfile      # Declarative Pipeline definition
├── pom.xml          # Maven build (artifact: java-hello-world-1.0.0)
├── report.md        # Project report
└── README.md
```

## Getting Started (Local)

### Prerequisites

- JDK 21
- Apache Maven 3.8+
- Git

### Clone

```bash
git clone https://github.com/mrPrijat/java--jenkins-test.git
cd java--jenkins-test
```

### Build

```bash
mvn clean package
```

### Run

```bash
java -jar target/java-hello-world-1.0.0.jar
```

Expected output:

```text
Hello from Java and Jenkins!
```

### Test

```bash
mvn test
```

## CI/CD Pipeline

The pipeline is defined in the root-level [`Jenkinsfile`](Jenkinsfile) and runs on any agent labelled `vinod`.

| # | Stage | Purpose |
|---|---|---|
| 1 | Declarative: Checkout SCM | Jenkins clones the repository and reads the `Jenkinsfile`. |
| 2 | Checkout | Prints a status message confirming the source was checked out from GitHub. |
| 3 | Build | `mvn -B clean compile` |
| 4 | Test | `mvn -B test` |
| 5 | Package | Builds the executable JAR, `java-hello-world-1.0.0.jar`. |
| 6 | Run Application | Runs the packaged JAR as a smoke test. |
| 7 | Declarative: Post Actions | Post-build actions. The JAR is kept as the build artifact. |

A successful run takes about 24 seconds on an `m7i-flex.large` agent.

<p align="center">
  <img src="screenshoot/17.png" alt="Jenkins stage view showing a successful java-cicd run and the archived JAR" width="90%">
</p>

## Infrastructure Setup Guide

This guide reproduces the full environment: a Jenkins controller, an SSH build agent, and a GitHub webhook. Replace the placeholders `<CONTROLLER_IP>` and `<AGENT_IP>` with the public IPv4 addresses of your instances.

### 1. Provision the EC2 instances

| Setting | Controller | Agent |
|---|---|---|
| Name tag | `jenkins` | `AGENT-J` |
| Region | `ap-south-2` (Hyderabad) | `ap-south-2` (Hyderabad) |
| AMI | Ubuntu Server 26.04 LTS, 64-bit x86 | Ubuntu Server 26.04 LTS, 64-bit x86 |
| Instance type | `m7i-flex.large` | `m7i-flex.large` |
| Storage | 8 GiB | 15 GiB |
| Security group | `jenkins-java` (custom) | `launch-wizard-1` (wizard default) |
| Role | Hosts Jenkins | Runs the builds |

Inbound rules of the controller's `jenkins-java` security group:

| Type | Protocol | Port | Source | Purpose |
|---|---|---|---|---|
| SSH | TCP | 22 | `0.0.0.0/0` | Administration |
| HTTP | TCP | 80 | `0.0.0.0/0` | Optional, for a future reverse proxy |
| Custom TCP | TCP | 8080 | `0.0.0.0/0` | Jenkins UI and GitHub webhook |

These rules suit a short-lived lab. See [Security Hardening](#security-hardening) before using them for anything else.

<p align="center">
  <img src="screenshoot/1.png" alt="Inbound rules of the jenkins-java security group (account ID redacted)" width="90%">
</p>
<p align="center">
  <img src="screenshoot/2.png" alt="EC2 launch wizard for the Jenkins controller" width="90%">
</p>
<p align="center">
  <img src="screenshoot/12.png" alt="EC2 launch wizard for the AGENT-J build agent (account details redacted)" width="90%">
</p>

### 2. Install Jenkins on the controller

```bash
# Update packages and install Java 21 (plus fontconfig, required by Jenkins)
sudo apt update
sudo apt install fontconfig openjdk-21-jre -y
java --version                      # should report 21.x

# Add the Jenkins LTS repository and its signing key
sudo mkdir -p /etc/apt/keyrings
sudo wget -O /etc/apt/keyrings/jenkins-keyring.asc \
  https://pkg.jenkins.io/debian-stable/jenkins.io-2026.key
echo "deb [signed-by=/etc/apt/keyrings/jenkins-keyring.asc] https://pkg.jenkins.io/debian-stable binary/" \
  | sudo tee /etc/apt/sources.list.d/jenkins.list > /dev/null

# Install and start Jenkins
sudo apt update
sudo apt install jenkins -y
sudo systemctl start jenkins
sudo systemctl enable jenkins
sudo systemctl status jenkins       # should show "active (running)"
```

> If the key URL ever changes, use the current one from the [official Jenkins Linux installation guide](https://www.jenkins.io/doc/book/installing/linux/).

The command history, the Java version and the running Jenkins service on the controller:

<p align="center">
  <img src="screenshoot/3.png" alt="Controller terminal: installation commands, Java version and Jenkins service status (admin password redacted)" width="90%">
</p>

### 3. Unlock Jenkins and run the setup wizard

1. Open `http://<CONTROLLER_IP>:8080`.
2. Read the initial admin password on the controller:
   ```bash
   sudo cat /var/lib/jenkins/secrets/initialAdminPassword
   ```
3. Paste it into the **Unlock Jenkins** page.
4. Choose **Install suggested plugins** and create your admin user.

<p align="center">
  <img src="screenshoot/4.png" alt="Unlock Jenkins page" width="75%">
</p>
<p align="center">
  <img src="screenshoot/5.png" alt="Setup wizard installing the suggested plugins" width="75%">
</p>
<p align="center">
  <img src="screenshoot/6.png" alt="Jenkins dashboard after setup" width="75%">
</p>

The pipeline's GitHub trigger needs the **GitHub** plugin, which also adds the *GitHub Hook Log* to each job. It was available in this setup. If it is missing, install it from **Manage Jenkins → Plugins**.

### 4. Prepare the build agent

On the agent instance, install the JDK and Maven. Jenkins runs the builds here, so the agent needs the full JDK, not just the JRE.

```bash
sudo apt update
sudo apt upgrade -y
sudo apt install openjdk-21-jdk -y
sudo apt install maven -y

java -version
javac -version
mvn -version
```

<p align="center">
  <img src="screenshoot/13.png" alt="Agent terminal: JDK 21 and Maven installation commands" width="75%">
</p>

### 5. Connect the agent to the controller over SSH

**On the controller**, as the `ubuntu` user, generate a key pair:

```bash
ssh-keygen -t ed25519
cat ~/.ssh/id_ed25519.pub     # public key: goes to the agent
```

<p align="center">
  <img src="screenshoot/14.png" alt="Controller terminal: ssh-keygen output and key files (private key redacted)" width="75%">
</p>

**On the agent**, append that public key to `~/.ssh/authorized_keys`:

```bash
echo "<PUBLIC_KEY_FROM_CONTROLLER>" >> ~/.ssh/authorized_keys
```

<p align="center">
  <img src="screenshoot/15.png" alt="Agent terminal: authorized_keys containing the controller's public key" width="75%">
</p>

**In Jenkins**, add the private key as a credential: **Manage Jenkins → Credentials → Add Credentials**.

| Field | Value |
|---|---|
| Kind | SSH Username with private key |
| Description | `agent-j` |
| Username | `ubuntu` |
| Private key | *Enter directly*: paste the contents of `~/.ssh/id_ed25519` |

> The private key is a secret. Never commit it, paste it into an issue, or capture it in a screenshot.

Then create the node under **Manage Jenkins → Nodes → New Node**:

| Setting | Value |
|---|---|
| Node name | `Agent-vinod` |
| Number of executors | `1` |
| Remote root directory | `/home/ubuntu` |
| Labels | `vinod` |
| Usage | Use this node as much as possible |
| Launch method | Launch agents via SSH |
| Host | `<AGENT_IP>` |
| Credentials | `ubuntu (agent-j)` |
| Host key verification | Non verifying (lab only, see [Security Hardening](#security-hardening)) |
| Availability | Keep this agent online as much as possible |

<p align="center">
  <img src="screenshoot/16.png" alt="Jenkins node configuration for Agent-vinod" width="85%">
</p>

### 6. Create the pipeline job

1. Choose **New Item**, name it `java-cicd`, and select **Pipeline**.
2. Under **Triggers**, enable **GitHub hook trigger for GITScm polling**.
3. Under **Pipeline**, configure the definition:

| Setting | Value |
|---|---|
| Definition | Pipeline script from SCM |
| SCM | Git |
| Repository URL | `https://github.com/mrPrijat/java--jenkins-test.git` |
| Branch specifier | `*/main` |
| Script Path | `Jenkinsfile` |

If the repository is private, add GitHub credentials to the job as well.

<p align="center">
  <img src="screenshoot/7.png" alt="Creating the java-cicd Pipeline item" width="75%">
</p>
<p align="center">
  <img src="screenshoot/8.png" alt="Job configuration: GitHub hook trigger and Pipeline script from SCM" width="75%">
</p>
<p align="center">
  <img src="screenshoot/9.png" alt="Jenkinsfile in the GitHub repository" width="85%">
</p>

### 7. Add the GitHub webhook

In the GitHub repository, go to **Settings → Webhooks → Add webhook**:

| Field | Value |
|---|---|
| Payload URL | `http://<CONTROLLER_IP>:8080/github-webhook/` (keep the trailing slash) |
| Content type | `application/json` |
| Secret | Empty in this lab; set one for real use |
| SSL verification | Disabled in this lab. It has no effect on plain HTTP; enable it once Jenkins is served over HTTPS |
| Events | *Send me everything* in this lab; *Just the push event* is enough |
| Active | Enabled |

GitHub shows a green check next to the webhook once the first delivery succeeds.

<p align="center">
  <img src="screenshoot/10.png" alt="GitHub webhook settings" width="75%">
</p>
<p align="center">
  <img src="screenshoot/11.png" alt="GitHub webhook list showing a successful last delivery" width="85%">
</p>

### 8. Verify

1. Push a commit to `main`, or choose **Build Now** in Jenkins.
2. Open the `java-cicd` job and watch the **Stage View** until every stage is green. The result should match the screenshot in [CI/CD Pipeline](#cicd-pipeline).
3. Confirm `java-hello-world-1.0.0.jar` appears under **Last Successful Artifacts**.

## Security Hardening

The lab configuration favours speed over safety. Before reusing it for anything beyond a throwaway lab, change the following:

| Lab setting | Recommended change |
|---|---|
| SSH (22) and Jenkins (8080) open to `0.0.0.0/0` | Limit 22 to your own IP. Limit 8080 to your IP and [GitHub's webhook ranges](https://api.github.com/meta) (the `hooks` list). |
| Controller reaches the agent through its public IP | Use the agent's private VPC address and allow port 22 on the agent only from the controller's security group. |
| Host key verification: *Non verifying* | Use *Known hosts file* or *Manually trusted key* verification. |
| Webhook with no secret, sending all events | Set a shared secret and send only `push` events. |
| Jenkins served over plain HTTP | Put Jenkins behind a reverse proxy or load balancer with TLS. |
| Public IPs change when an instance is stopped and started | Attach an Elastic IP to the controller (and the agent, if it is reached by public IP). |
| Built-in node has executors (dashboard shows `0/2`) | Set the built-in node to `0` executors so that builds only run on agents. |
| Secrets near the repository | Keep private keys, the initial admin password and account identifiers out of commits, screenshots and issues. |

## Troubleshooting

| Symptom | Likely cause and fix |
|---|---|
| Push does not start a build | The controller's public IP probably changed after a stop/start. Update the webhook's Payload URL, or use an Elastic IP. Check **Recent Deliveries** in GitHub and the job's **GitHub Hook Log**. |
| Webhook delivery times out | Port 8080 is not reachable from GitHub. Check the controller's security group. |
| Agent shows as offline or *Permission denied (publickey)* | Confirm the controller's public key is in `~/.ssh/authorized_keys` on the agent, the credential username is `ubuntu`, and port 22 on the agent is open to the controller. The agent's public IP also changes on restart, so update the node's **Host**. |
| `mvn: command not found` in the build log | Maven is missing on the agent. Install it and verify with `mvn -version` as the `ubuntu` user. |
| `release version 21 not supported` | The agent has an older JDK. Install `openjdk-21-jdk` and check `javac -version`. |
| Job stays queued with *waiting for next available executor* | No online agent carries the label `vinod`. Check the node's label and status. |
| Forgot the initial admin password | On the controller, run `sudo cat /var/lib/jenkins/secrets/initialAdminPassword`. This file only exists until the setup wizard is completed. |

---

<div align="center">

Maintained by [mrPrijat](https://github.com/mrPrijat) · Built for learning CI/CD with Jenkins, GitHub and AWS

</div>