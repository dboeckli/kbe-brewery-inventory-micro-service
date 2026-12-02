# SFG Beer Works - Brewery Inventory Microservice

[![Maven Build](https://github.com/dboeckli/kbe-brewery-inventory-micro-service/actions/workflows/maven-build.yml/badge.svg)](https://github.com/dboeckli/kbe-brewery-inventory-micro-service/actions/workflows/maven-build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=dboeckli_kbe-brewery-inventory-micro-service&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=dboeckli_kbe-brewery-inventory-micro-service)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=dboeckli_kbe-brewery-inventory-micro-service&metric=coverage)](https://sonarcloud.io/summary/new_code?id=dboeckli_kbe-brewery-inventory-micro-service)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=dboeckli_kbe-brewery-inventory-micro-service&metric=sqale_rating)](https://sonarcloud.io/summary/new_code?id=dboeckli_kbe-brewery-inventory-micro-service)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=dboeckli_kbe-brewery-inventory-micro-service&metric=reliability_rating)](https://sonarcloud.io/summary/new_code?id=dboeckli_kbe-brewery-inventory-micro-service)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=dboeckli_kbe-brewery-inventory-micro-service&metric=security_rating)](https://sonarcloud.io/summary/new_code?id=dboeckli_kbe-brewery-inventory-micro-service)

This project is the inventory microservice of the KBE brewery: a Spring Boot 4 (Spring Framework 6, Java 25)
REST API (Spring Web MVC) for beer inventory, backed by MySQL (JPA) and Artemis (JMS), and consumed by the
beer service (`kbe-brewery-beer-micro-service`). It is deployed via Docker Compose (local) and Kubernetes (Helm).

See Gateway Project for Detailed description:
https://github.com/dboeckli/kbe-brewery-gateway/blob/master/README.md

Original git repository: https://github.com/springframeworkguru/kbe-sb-microservices.git

## Architecture Overview

```mermaid
graph LR
    Client(["💻 Client"])

    subgraph Beer ["Beer Microservice :8080"]
        direction TB
        BeerAPI["Beer REST API"]
    end

    subgraph Artemis ["Artemis (JMS)"]
        direction TB
        NewInvQ["new-inventory"]
        AllocQ["allocate-order"]
        AllocResultQ["allocate-order-result"]
    end

    subgraph Inventory ["Inventory Microservice :8082"]
        direction TB
        InvAPI["Beer Inventory REST API"]
        NewInv["NewInventoryListener"]
        AllocListener["AllocationListener"]
        Alloc["AllocationService"]
    end

    MySQL[("MySQL")]

    Client --> InvAPI
    BeerAPI -->|"GET /api/v1/beer/{beerId}/inventory"| InvAPI
    InvAPI --> MySQL
    BeerAPI -->|"new-inventory / allocate-order events"| Artemis
    NewInvQ --> NewInv
    AllocQ --> AllocListener
    NewInv --> MySQL
    AllocListener --> Alloc
    Alloc --> MySQL
    Alloc -->|"allocate-order-result"| AllocResultQ
    AllocResultQ -->|"allocate-order-result"| BeerAPI
```

### Role of the services

**kbe-brewery-inventory-micro-service** (:8082) — the primary beer inventory source of the KBE
brewery. It exposes a REST API (Spring Web MVC) that the beer microservice calls via RestClient to
read the current inventory for a beer (`GET /api/v1/beer/{beerId}/inventory`,
`BeerInventoryController`). Inventory data is stored in MySQL (JPA, `BeerInventoryRepository`).

The service is also a JMS consumer/producer on Artemis:

- `NewInventoryListener` consumes `new-inventory` events (published by the beer microservice when a
  beer is brewed) and persists the new quantity on hand (`NewInventoryListener.listen`).
- `AllocationListener` consumes `allocate-order` events, delegates to `AllocationService` (full /
  partial allocation against the stored inventory) and publishes the result back to the
  `allocate-order-result` queue (`AllocationListener.listen`).

On startup, `BeerInventoryBootstrap` seeds three beers with initial stock when the table is empty.

## Deployment with Helm

Deployment is Helm-only: chart in `helm-charts/` (packaged as `kbe-brewery-inventory-micro-service-chart`),
namespace `kbe-brewery-inventory-micro-service`.

To run maven filtering for destination target/helm

```bash
./mvnw clean install -DskipTests
```

Go to the directory where the tgz file has been created after 'mvn install'

```powershell
cd target/helm/repo
```

unpack

```powershell
$file = Get-ChildItem -Filter kbe-brewery-inventory-micro-service-chart-*.tgz | Select-Object -First 1
tar -xvf $file.Name
```

install

```powershell
$APPLICATION_NAME = Get-ChildItem -Directory | Where-Object { $_.LastWriteTime -ge $file.LastWriteTime } | Select-Object -ExpandProperty Name
helm upgrade --install $APPLICATION_NAME ./$APPLICATION_NAME --namespace kbe-brewery-inventory-micro-service --create-namespace --wait --timeout 8m --debug --render-subchart-notes
```

show logs

```powershell
kubectl get pods -l app.kubernetes.io/name=kbe-brewery-inventory-micro-service -n kbe-brewery-inventory-micro-service
```

replace $POD with pods from the command above

```powershell
kubectl logs $POD -n kbe-brewery-inventory-micro-service --all-containers
```

test

```powershell
helm test $APPLICATION_NAME --namespace kbe-brewery-inventory-micro-service --logs
```

uninstall

```powershell
helm uninstall $APPLICATION_NAME --namespace kbe-brewery-inventory-micro-service
```

delete all

```powershell
kubectl delete all --all -n kbe-brewery-inventory-micro-service
```

create busybox sidecar

```powershell
kubectl run busybox-test --rm -it --image=busybox:1.37.0 --namespace=kbe-brewery-inventory-micro-service --command -- sh
```

You can use the actuator rest call to verify via port 30082

## Sandbox (local dev environment)

The sandbox consists of the app (Spring Boot, port 8082) plus MySQL and Artemis (JMS), provided by
`compose.yaml`. The services start automatically via `spring.docker.compose.enabled=true` when the app
boots, so usually one step is enough.

### Start the sandbox (opencode-sandbox-kit)

The sandbox is provisioned by the opencode-sandbox-kit and runs as a Docker container. It mounts this
repo, starts opencode, and connects the IntelliJ MCP server.

Allow the kit source (GitHub without cloning):

```powershell
sbx settings set kit.allowedSources --% "[\"docker.io/\",\"github.com/dboeckli/\",\"codeberg.org/dboeckli/\"]"
```

Start a new sandbox:

```powershell
sbx run docker.io/domboeckli/sbx-opencode:latest `
    --skills=off `
    --static-mcp idea,k8s,docker `
    . `
    "C:\development\maven-repo:ro"
```

### Start the app

Run the `InventoryServiceApplication` run configuration in IntelliJ
(`.run/InventoryServiceApplication.run.xml`, main class
`ch.dboeckli.springframeworkguru.kbe.inventory.services.InventoryServiceApplication`). Alternatively
start via `./mvnw spring-boot:run`.

The compose file brings up:

- `mysql` (port 3306) — database `beerservice`
- `jms` (ports 61616/8161) — Artemis broker + console

### Verify

- Actuator health: http://localhost:8082/actuator/health
- Artemis console: http://localhost:8161/console

## Contributing

Contributions to improve this template are welcome. Please follow the standard GitHub flow:
1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a new Pull Request

## Credits

Many thanks to **John Thompson** ([@springframeworkguru](https://github.com/springframeworkguru), [springframework.guru](https://springframework.guru))
for his excellent Spring Framework / Spring Boot courses on Udemy.
