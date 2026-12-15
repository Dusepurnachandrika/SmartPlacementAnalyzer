# Dedicated Piston Execution VM Plan

**Status:** preparation only; no VM was created and nothing was deployed.

**As of:** 2026-12-15

## Architecture

```mermaid
flowchart LR
    Browser[Student browser] -->|HTTPS application API| Backend[SmartPlacementAnalyzer backend]
    Backend -->|mTLS over private VPC or WireGuard, TCP 8443| FW[Worker VM firewall]
    FW --> Gateway[Private TLS gateway]
    subgraph VM[Dedicated Linux execution VM - no application or database]
        Gateway -->|Docker-only private bridge| Piston[Piston API :2000, no published port]
        Piston --> Isolate[Isolate boxes, one job at a time]
        Packages[(Verified runtime package volume)] --> Piston
    end
    Backend --> DB[(Application MySQL)]
    Admin[Administrator over VPN or bastion] -->|SSH, restricted source| VM
```

The backend is the only workload allowed to call the worker gateway. The gateway authenticates the backend with mutual TLS and forwards only permitted execution/health requests to Piston over a Docker-only network. Piston itself has no host-published port, public address, database route, application secret, Docker socket, or host filesystem mount. The application database is reachable only from the backend.

Piston has no built-in API authentication. The backend now supports HTTPS/mTLS using an explicit truststore and client keystore; production requires the settings and refuses HTTP. The gateway/worker integration is still not deployed or verified. Do not connect the production backend directly to the unauthenticated Piston port. Network restriction remains required even after mTLS.

The worker container currently requires `privileged: true` for upstream Isolate/cgroup initialization. **Production deployment is blocked until an unprivileged Isolate configuration passes startup and the complete safe acceptance suite on a disposable Linux VM.** Keep the current Compose behavior for isolated compatibility testing only; do not treat a dedicated VM as a waiver for this gate. Do not mount host cgroups writable into the container to work around the existing unprivileged probe. While privileged mode remains, do not co-locate gateway private keys or other sensitive services with the worker.

## VM requirements

| Area | Minimum deployment baseline | Verification |
|---|---|---|
| Architecture | Dedicated x86_64/Linux VM; the pinned image was verified for Linux/amd64. No application, database, or unrelated tenant workloads. | Verify image platform and VM architecture before image pull. |
| Compute | 2 vCPU and 8 GiB RAM to support the current 2-CPU, 3-GiB Piston limits plus the OS, Docker, gateway, and monitoring. Size higher after representative capacity tests. | Observe peak CPU, memory, cgroup pressure, and queueing during safe load tests. |
| Storage | 20 GiB OS disk plus at least 20 GiB encrypted package/data disk (40 GiB total baseline). The previously observed runtime package set was about 4.5 GiB; leave room for updates, images, and recovery. Jobs and temporary files remain bounded tmpfs, not persistent storage. | Check free space, filesystem encryption, volume mount, and backup restore. |
| OS/kernel | Supported Linux LTS. Piston requires unified cgroup v2; an exact minimum kernel version is not established here. Prefer a maintained kernel at or above 5.15 and verify upstream compatibility before provisioning. | `stat -fc %T /sys/fs/cgroup` should report `cgroup2fs`; `cat /sys/fs/cgroup/cgroup.controllers` must include the controllers required by the pinned Piston/Isolate build. |
| Container runtime | Rootful Docker Engine and Compose plugin on the dedicated guest. The current Piston entrypoint must be able to initialize its cgroup hierarchy. Do not expose `/var/run/docker.sock` to Piston. | Run the isolated startup and safe execution acceptance tests; inspect actual cgroup/resource values. |
| Network | Private interface only; no public IP, public DNS record, or public load balancer. Backend-to-worker traffic uses private routing/VPN and mTLS. | Verify from both an allowed backend host and a separate denied test host. |

These are starting values, not capacity guarantees. The current candidate sets a 3-GiB container memory cap, 2 CPU cap, 512 outer PIDs, at most 2 concurrent jobs, 512-MiB compile memory, 128-MiB run memory, 10-second compile and 3-second run time/CPU limits, 10-MB file size, and 16-KiB output. The backend additionally caps source to 65,536 UTF-8 bytes and stdin to 16,384 bytes. Keep worker and backend limits aligned; do not raise either side without a capacity and abuse review.

## Network and firewall design

Use security groups/firewall policy as the primary control and the container network as defense in depth. The worker must not be reachable through a public interface.

| Source | Destination | Protocol/port | Policy |
|---|---|---:|---|
| Backend security group or exact backend private address | Worker gateway private address | TCP 8443 | Allow only this source; require a valid backend client certificate. No broad VPC CIDR if a workload security-group reference is supported. |
| Any other VPC workload, internet, or public interface | Worker gateway | TCP 8443 | Deny. |
| Any source, including backend | Worker host | TCP 2000 | Deny; Piston port 2000 must not be published on the host. |
| Gateway container | Piston container on the worker's private Docker bridge | TCP 2000 | Allow only on the dedicated internal bridge. Piston does not join the gateway/management edge network. |
| Admin VPN/bastion security group | Worker private address | TCP 22 | Allow only for managed administration, MFA, named accounts, and audited access. No public SSH. |
| Worker/Piston job | Application, database, metadata service, or internet | Any | Deny. Piston networking stays disabled; no route to application secrets or cloud instance metadata. Give the VM no broad cloud role; block metadata service access from the worker/container. |
| Worker host | Approved OS update/image/package mirrors, DNS and time services | Required egress only | Allow through an egress proxy or allowlist during maintenance. Disable package-repository egress after runtime provisioning where practical. |
| Worker host | Approved private monitoring/log collector | TLS egress only | Allow only the organization's collector endpoint; never send source code, stdin, private keys, or execution bodies. |

The host firewall must account for Docker's forwarding/NAT chains: verify rules in the platform firewall/security group and Docker forwarding path (for example the `DOCKER-USER` chain or the platform's nftables equivalent). Do not apply firewall changes over the only SSH session. Stage them with console/bastion recovery available. The worker's Piston port is never an ingress rule.

Gateway policy:

- Require mTLS with a backend-specific client identity; reject absent, expired, wrong-CA, and revoked client certificates.
- Configure a current PEM certificate-revocation list with Nginx `ssl_crl`; a missing or unreadable CRL must prevent the gateway from starting.
- Use a private server CA and validate the worker hostname from the backend.
- Use a backend-only client CA or explicitly authorize the backend certificate identity; trust of a general organization CA alone is too broad.
- Forward only `POST /api/v2/execute` from the backend. Keep package install/delete routes unavailable through the gateway.
- Provide a separate minimal gateway readiness check to a worker-local monitoring agent; do not expose the Piston API health/runtime route publicly.
- Rate-limit by backend identity/source at the gateway and cap request size as defense in depth. The example uses a provisional 5 requests/second plus a burst of 10; tune it under safe load testing. Implement/verify per-student quotas and authorization in the backend, where the student identity is known; gateway limits are only aggregate.
- Rotate certificates through the secret manager; do not place private keys in the repository, image, Compose environment, or ordinary logs. Publish CRL updates atomically, validate the gateway configuration, reload it, and verify a revoked test identity is rejected. Alert on certificate expiry and CRL `nextUpdate`; the gateway example does not automate issuance, publication, reload, or alerting.

[`gateway.nginx.conf.example`](./gateway.nginx.conf.example) is a reference-only mTLS, CRL, and route-allowlist snippet. It is not included in the current Compose file, has not been run through Nginx validation, and must be adapted and reviewed before use. Pin the gateway image by verified digest and mount its certificates and current CRL read-only from the secret manager.

The backend mTLS client is implemented in `CodeExecutionConfiguration` and is configured through the environment variables listed in [`worker.env.example`](./worker.env.example). The Spring production profile requires it. Java HTTPS endpoint identification is explicitly set to `HTTPS`; there is no trust-all mode or HTTP retry. Backend store and gateway certificate/CRL paths in that template are placeholders; provision real material only through the secret manager. The template and Nginx snippet are not deployed, and remote certificate issuance, CRL handling, rotation, and reload still require integration testing.

## Configuration and deployment guide

1. **Provision a new VM.** Use the dedicated private subnet, security groups above, encrypted disks, cgroup-v2 Linux, and an administrative recovery path. Do not repurpose the existing development Piston VM/container or attach its data disk.
2. **Verify the platform.** Record OS/kernel, architecture, Docker/Compose versions, cgroup controllers, firewall rules, and private routes. Confirm the VM has no public IP and cannot reach the application database or metadata endpoint.
3. **Prepare the image and runtimes.** Independently verify the pinned digest, provenance, platform, and vulnerability status before pulling. The current digest was resolved from a mutable upstream `latest` tag; re-validate it and obtain an approved release/update policy. Provision only the required language/version packages on the new worker using a controlled maintenance path. Do not copy the existing development Piston volume or user/job data.
4. **Install the gateway and certificates.** Adapt and validate [`gateway.nginx.conf.example`](./gateway.nginx.conf.example), then deploy a digest-pinned private mTLS gateway on the worker. Bind/publish gateway TCP 8443 only on the worker's private address, never `0.0.0.0` or a public interface. Place its certificate, key, and client CA in the platform secret store with least-privilege file permissions. Keep the Piston API on its internal Docker network only. The current [`compose.yaml`](./compose.yaml) contains the Piston service, not the gateway, VM firewall, or certificate configuration; it is not a complete remote-worker deployment by itself.
5. **Configure the backend.** Set `PISTON_BASE_URL` to the gateway's private HTTPS origin. Mount the gateway truststore and backend client keystore read-only and inject their passwords from the secret manager. Keep application, database, and worker credentials separate.
6. **Validate in staging.** Run the security acceptance checklist below from a disposable backend/test identity and a denied network host. Verify actual runtime versions and resource limits. Do not use the development Piston endpoint as a substitute.
7. **Promote manually.** Require security and operations approval, a change window, rollback target, and tested backup/restore. This document and its templates do not run commands, create infrastructure, or authorize deployment.

Compose resource interpolation template: [`worker.env.example`](./worker.env.example). It contains placeholders and non-secret starting limits only. Copy it to a protected deployment location after review; never commit a populated environment file.

## Health checks and monitoring

- **Liveness:** VM/daemon alive and gateway process responsive. Restart only the affected service according to an approved runbook; alert on repeated restarts.
- **Readiness:** a worker-local agent can reach `GET /api/v2/runtimes` on the private Piston network and expected language/version entries are installed. This probe is internal and must not be publicly routed. The example gateway `/healthz` endpoint checks only gateway liveness; it does not prove Piston readiness.
- **End-to-end synthetic:** from a dedicated backend test identity, submit a harmless program that prints a fixed marker; verify bounded response and then remove/expire the test record according to application retention rules.
- **Metrics/alerts:** CPU and memory utilization/pressure, cgroup and PID exhaustion, concurrent jobs/queue latency, compile/run timeout and error rates, gateway 401/403/5xx counts, worker restarts, package/OS disk use, tmpfs exhaustion, certificate expiry, CRL `nextUpdate`/age, and denied firewall events.
- **Logs:** forward host, Docker, gateway, and Piston operational logs to a restricted central sink with retention and access audit. Never log source code, stdin, access tokens, private keys, or full execution bodies. Review Piston logging behavior on the pinned digest before enabling broad request logging.
- **Thresholds:** alert before disk reaches 80%, memory/CPU saturation is sustained, or certificates approach expiry; set numeric SLO thresholds from staging load tests rather than treating these examples as proven capacity.

## Backup, recovery, and incident response

**Backup and recovery**

- Back up the Compose/configuration revision, image digest/provenance record, package manifest/checksums, gateway configuration, current public CRL, and encrypted package volume snapshot. Store certificate private keys only in the secret manager, not in the backup bundle.
- Piston job directories are tmpfs and are intentionally not backed up as user data. Confirm application submission/history retention is handled only by the application database policy.
- Test restoration onto a fresh isolated VM: verify package versions/checksums, recreate the internal network, restore gateway identity from the secret manager, run health and safe integration tests, and measure recovery time.
- Recovery is a clean replacement VM, not reuse of a suspected compromised worker. Keep the old VM isolated for evidence until incident command approves disposal.

**Incident response**

1. Stop new backend-to-worker admission at the security group/gateway and revoke the backend client certificate. Do not expose or repoint the worker to the internet.
2. Preserve relevant VM, firewall, gateway, and Docker logs plus an encrypted VM snapshot under incident access controls. Avoid collecting source/stdin unless formally required and approved.
3. Notify the security/operations incident owner; assess whether backend credentials, cloud identity, package artifacts, or other systems were reachable.
4. Rebuild on a clean VM from verified images/packages, rotate affected certificates and any potentially exposed credentials, restore only vetted configuration/data, then repeat acceptance tests.
5. Keep the worker quarantined until the owner records root cause, containment, recovery, and sign-off.

## Safe integration tests and acceptance checklist

Run these only on the new disposable VM/staging worker, never against the development Piston container:

- [ ] An unauthenticated gateway request and a request with an invalid/revoked client certificate are rejected; a valid backend certificate succeeds.
- [ ] Network tests confirm only the backend source reaches gateway TCP 8443; a separate denied test host cannot connect; TCP 2000 is not reachable on any host interface.
- [ ] Gateway permits execution and necessary health checks only; package-management routes are rejected.
- [ ] Actual `docker inspect` values show the intended pinned digest, `ReadOnlyRootfs=true`, CPU/memory/PID caps, internal networks, no host bind mounts, and no Piston port publishing.
- [ ] Safe code prints a fixed marker; custom input, compile/runtime errors, bounded output, run timeout, and application response timeout behave as expected.
- [ ] A test job cannot see a harmless marker placed outside its sandbox; sequential jobs cannot see each other's temporary files; a safe network probe cannot reach the test canary, Piston API, backend, database, or metadata service.
- [ ] Concurrency and resource caps are exercised with a small, bounded load test; no unbounded or escape payloads are used.
- [ ] Health alerts fire for a stopped test service, missing runtime, low disk, and certificate expiry in a staging monitoring path.
- [ ] Backup restoration succeeds on a fresh VM and the measured recovery time meets the agreed objective.
- [ ] Backend mTLS integration passes with valid credentials and fails closed on missing/invalid credentials and timeouts.
- [ ] A currently revoked client certificate is rejected using the mounted CRL; CRL expiry/update monitoring and the rotate/reload procedure are exercised.
- [ ] Piston runs without `privileged: true`, with only required capabilities, and passes cgroup initialization and the safe acceptance suite. If this is not verified, production deployment remains blocked.
- [ ] Security and operations owners sign off; public exposure scans show no Piston API listener.

## Status report

| Area | Status | Evidence / gap |
|---|---|---|
| Existing development worker preserved | PASS | Previously inspected container remains running; no stop, recreation, configuration change, or data operation was performed for this plan. |
| Candidate container controls | FAIL / BLOCKED | Current candidate requires `privileged: true`; safe local tests are not evidence of an unprivileged production worker. Production remains blocked until unprivileged Isolate startup and acceptance tests pass on a disposable Linux VM. |
| VM, cgroup, and storage requirements | PASS | Requirements and verification commands documented above; no VM was provisioned. |
| Private network/firewall design | PASS (design only) | Rules and topology specified; no VPC, security group, host firewall, or remote path was configured. |
| Backend mTLS client configuration | PASS | Implemented with Java `SSLContext`; generated ephemeral certificates verify client authentication and gateway trust, and invalid gateway trust fails closed. |
| Dedicated gateway/backend mTLS connectivity | NOT VERIFIED | No remote gateway or dedicated VM was deployed; certificate exchange and rotation need staging integration tests. |
| Per-student execution throttling | NOT VERIFIED | Keep the current source/stdin/time/resource caps; add and test a user-level request quota before production exposure. |
| Dedicated-VM isolation | NOT VERIFIED | No dedicated VM was deployed or tested; privileged mode remains a production gate. |
| Health monitoring, backup restore, incident drills | NOT VERIFIED | Procedures are defined; no monitoring, recovery, or incident exercise was run. |
| Production readiness | FAIL / NOT READY | VM/gateway deployment, firewall enforcement, remote integration, operations exercises, and sign-off remain outstanding. |

No automatic deployment was performed. Do not describe the worker as production-ready until every required acceptance item passes on the dedicated VM.
