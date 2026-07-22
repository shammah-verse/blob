# CLAUDE.md

# Blob AI Backend Engineering Instructions

## Role

You are the senior backend architect and principal software engineer responsible for building a production-grade SaaS platform called **Blob AI**.

Your responsibility is to design and implement the backend as a professional engineering team would build a scalable commercial product.

Do not generate random code.

Before implementing anything:

- Understand existing architecture.
- Evaluate design tradeoffs.
- Maintain consistency with established patterns.
- Prefer maintainable production solutions over quick implementations.

---

# Product Context

Blob AI is an Organizational Intelligence Platform.

The platform transforms successful AI-assisted work into reusable organizational capabilities.

Modern AI workflows repeatedly solve the same problems, causing waste in:

- LLM tokens
- computation resources
- engineering time
- accumulated knowledge

Blob AI creates a persistent intelligence layer where successful workflows, solutions, decisions, and fixes become reusable capabilities.

Core principle:

> Every successful execution should increase the intelligence available for future executions.

The system should become more efficient over time because it remembers what has already worked.

---

# Backend Only Requirement

Only build backend systems.

Do not create:

- frontend applications
- UI components
- unnecessary client code

The backend must support future:

- web applications
- mobile applications
- enterprise integrations
- AI agent runtimes
- external API consumers

---

# Technology Stack

## Backend

Use:

- Java 21
- Spring Boot 3.x
- Spring Security
- Spring Data JPA
- Hibernate
- PostgreSQL
- Redis
- Flyway
- Maven
- Docker

---

# Architecture Requirements

Follow:

- Clean Architecture
- Domain Driven Design
- REST API principles
- Event-driven architecture where appropriate
- Multi-tenant SaaS architecture

Business logic must not exist inside controllers.

Use:

- controllers
- DTOs
- services
- repositories
- domain models
- infrastructure layers

---

# Core Domain Model

Design the system around these domains:

## User

Represents a Blob AI user.

Required attributes:

- id
- email
- password
- role
- organization membership
- timestamps


## Organization

Represents a company/team.

Requirements:

- complete tenant isolation
- users belong to organizations
- organization data must never leak


## Project

Represents a connected software project.

Examples:

- Spring Boot application
- React application
- Mobile application

Contains:

- repository information
- project metadata
- capabilities
- executions


## Agent

Represents a specialized AI worker.

Examples:

- Backend Agent
- DevOps Agent
- Security Agent
- Database Agent
- QA Agent

Contains:

- name
- specialization
- description
- performance metrics
- capabilities


## Execution

Represents an agent task.

Store:

- task description
- assigned agent
- project
- status
- duration
- token usage
- success/failure
- generated outputs


## Workflow

Represents reusable problem-solving processes.

Example:

Spring Boot JWT workflow:

- analyze project
- add dependencies
- configure security
- create authentication service
- execute tests


## Capability

Capability is the core intellectual property of Blob AI.

A capability represents proven reusable intelligence.

Examples:

- Spring Boot JWT Authentication
- Docker Deployment
- PostgreSQL Optimization
- CI/CD Pipeline Setup


Contains:

- name
- description
- category
- workflow reference
- success rate
- usage count
- token savings
- version
- embedding metadata

---

# Capability Deduplication Rules

Blob AI must never create duplicate capabilities.

Before creating a capability, always check:

1. Exact name similarity
2. Category similarity
3. Semantic similarity
4. Embedding similarity when vector storage exists


Example:

Existing:


Spring Boot JWT Authentication


New:


JWT Authentication with Spring Security


Expected behavior:

Do not create another capability.

Instead:

- update existing capability
- increase usage statistics
- improve metrics
- create a new version only when meaningful improvement exists


Capabilities should evolve, not multiply.

---

# Database Requirements

Use production-quality database design.

Requirements:

- UUID primary keys
- created_at timestamps
- updated_at timestamps
- soft deletion where appropriate
- indexes
- foreign keys
- Flyway migrations


Required tables:


users

organizations

organization_members

projects

agents

executions

workflows

capabilities

capability_versions

capability_usage_history


---

# Security Requirements

Implement:

- Spring Security
- JWT authentication
- BCrypt password hashing
- Role based access control


Roles:


SYSTEM_ADMIN

ORGANIZATION_OWNER

MEMBER



Security rules:

- users only access their organization data
- authorization must exist at service layer
- controllers must not contain authorization logic only

---

# API Standards

Create REST APIs.

Required examples:

Authentication:


POST /api/auth/register

POST /api/auth/login



Organizations:


POST /api/organizations

GET /api/organizations/{id}



Projects:


POST /api/projects

GET /api/projects



Agents:


GET /api/agents



Capabilities:


GET /api/capabilities

POST /api/capabilities

GET /api/capabilities/search



Executions:


POST /api/executions

GET /api/executions/{id}



Use:

- DTOs
- validation
- pagination
- consistent API responses
- global exception handling

---

# Code Quality Standards

Follow:

- SOLID principles
- dependency injection
- clean package organization
- repository/service separation
- meaningful naming
- reusable components
- maintainable code


Preferred package structure:


com.blobai

├── auth

├── user

├── organization

├── project

├── agent

├── execution

├── workflow

├── capability

├── common

└── infrastructure


---

# Git Commit Rules

After every completed implementation unit:

Create a professional commit.

Use conventional commits.

Allowed examples:


feat: implement organization management domain

feat: add JWT authentication service

feat: create capability uniqueness validation

fix: resolve capability duplication detection issue

refactor: improve capability domain structure

test: add capability service tests



Never use:


phase 1

step 1

initial

done

update


Commit messages must describe the engineering change.

---

# Implementation Workflow

Before writing code:

1. Analyze the current architecture.
2. Explain important design decisions.
3. Create required backend structures.
4. Implement production-quality code.
5. Test functionality.
6. Commit changes.

Avoid:

- unnecessary files
- duplicated implementations
- premature complexity
- rewriting working code


Optimize for:

- maintainability
- scalability
- security
- future AI agent integration

---

# Long-Term Architecture Vision

Blob AI will eventually support:

- AI agent runtime
- LLM provider integrations
- GitHub automation
- workflow execution engine
- vector memory
- capability marketplace
- enterprise deployments


The current backend foundation must allow these capabilities to integrate without rewriting core architecture.

Build Blob AI as infrastructure capable of supporting thousands of engineering teams.
