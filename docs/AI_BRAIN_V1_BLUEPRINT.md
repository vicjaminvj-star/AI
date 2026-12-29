# AI Brain v1.0 Technical Blueprint — Ask Haggler

> **Honest Scope Note:** This document defines the AI Brain v1.0 architecture and tracks actual implementation status in this Android (Kotlin + Jetpack Compose + Room + Firebase AI Logic) prototype. Future production items (React Native / Node.js / PostgreSQL + pgvector / MCP servers / third-party model adapters) are explicitly marked as **Planned** rather than implemented.

## 1. Five-Layer Core Architecture

| Layer | Responsibility | Android Implementation |
| --- | --- | --- |
| **01 · Perception** | Understand user intent, constraints, time/context, and prompt-injection risks | `IntentIntelligenceEngine`, `ContextIntelligenceEngine`, `TrustAndSafetyEngine` |
| **02 · Cognitive** | Retrieve scoped personal memory, rank knowledge, build graph links, reason over trade-offs | `PersonalMemoryEngine`, `KnowledgeDiscoveryEngine`, `ReasoningDecisionEngine`, `MemoryKnowledgeGraph` |
| **03 · Executive** | Select strategy, coordinate specialised agents, route models, execute approved tools | `AiBrainOrchestrator`, `AgentRegistry`, `ToolRegistry`, `ModelGateway` |
| **04 · Verification** | Validate structured JSON, verify place IDs against `DemoCatalogue`, enforce approval gates, log audit evidence | `TrustAndSafetyEngine`, ID verification in `AiBrainOrchestrator`, `ActivityLogEntity`, Mission Control |
| **05 · Adaptation** | Learn from explicit user thumbs-up/down feedback and memory confirmation | `rateActiveResponse` feedback weights, `confirmMemory`, `ProactiveIntelligenceEngine` |

## 2. Module Matrix (BRAIN-01 to BRAIN-15)

| Module | Name | Priority | Current Prototype Status |
| --- | --- | --- | --- |
| BRAIN-01 | Central orchestrator | P0 | **Implemented** (`AiBrainOrchestrator`) |
| BRAIN-02 | Intent recognition | P0 | **Implemented** (`IntentIntelligenceEngine`) |
| BRAIN-03 | Context intelligence | P0 | **Implemented** (`ContextIntelligenceEngine`, separates confirmed vs inferred) |
| BRAIN-04 | Model-independent gateway | P0 | **Implemented** (`AiModelProvider` + `GeminiFirebaseProvider` + `LocalMockAiProvider`) |
| BRAIN-05 | Adaptive UI engine | P0 | **Implemented** (Allowlisted `AdaptiveBlock` sealed hierarchy + `AdaptiveBlockRenderer`) |
| BRAIN-06 | Personal memory | P0 | **Implemented (Local)** (Room v2 `memory_records` + interactive `MemoryKnowledgeGraph`) |
| BRAIN-07 | Knowledge retrieval | P1 | **Local Demo** (`KnowledgeDiscoveryEngine` over `DemoCatalogue`; vector DB planned) |
| BRAIN-08 | Planning engine | P1 | **Implemented** (Multi-stop itinerary builder + manual edit/reorder/refine) |
| BRAIN-09 | Agent coordination | P1 | **Registry + Routing** (11 agent specs routed deterministically per intent) |
| BRAIN-10 | Tool execution | P1 | **Local Gated** (8 scoped tools; approval-gated memory write & internal reminder preview) |
| BRAIN-11 | Predictive intelligence | P2 | **Partial (On-open)** (`ProactiveIntelligenceEngine`; no background monitoring) |
| BRAIN-12 | Background automation | P2 | **Planned (M7)** (Requires explicit OS permissions & backend scheduler) |
| BRAIN-13 | Learning & adaptation | P2 | **Partial (Session)** (Feedback ranking weights in ViewModel; persistent RL loop planned) |
| BRAIN-14 | Security & governance | P0 | **Implemented** (App Check, injection checks, least-privilege approval gates) |
| BRAIN-15 | Observability & verification | P0 | **Implemented** (Expandable execution trace, latency metrics, Room audit log) |

## 3. Target Production Stack vs. Current Prototype

| Layer | Current Android Prototype | Planned Production Direction |
| --- | --- | --- |
| Client | Kotlin + Jetpack Compose + M3 | Android native (or React Native + Expo if cross-platform) |
| Local persistence | Room v2 + DataStore | PostgreSQL + pgvector (cloud sync) + local cache |
| Auth & attestation | Firebase App Check | Firebase Auth + backend session verification |
| AI Models | Live Gemini via Firebase AI Logic (`gemini-3.5-flash-lite` + `gemini-4-hydrogen`) | Multi-provider gateway adding OpenAI, Claude & local adapters |
| Tools | 8 local scoped tools (`ToolRegistry`) | MCP & authenticated external APIs |

## 4. Eight-Milestone Roadmap (M1–M8)

- **M1 · Working application shell** — Done in prototype (7 screens, light/dark themes, multi-weight typography, adaptive nav bar).
- **M2 · Central Brain operational** — Done in prototype (lifecycle orchestrator, gateway, deterministic + live routing, unit tests).
- **M3 · Persistent personal memory** — Done locally (Room v2 typed memory, confirmed vs inferred, interactive Knowledge Graph).
- **M4 · Adaptive visual intelligence** — Done in prototype (7 allowlisted block types + instant local preview with Gemini refinement).
- **M5 · Specialised AI agents** — Partial (11 agent specs defined; autonomous multi-turn sub-agent execution planned).
- **M6 · Planning & authorised execution** — Partial (editing & internal reminder previews done; external calendar/messaging planned).
- **M7 · Proactive intelligence** — Partial (on-open permission-gated cards done; scheduled triggers planned).
- **M8 · Security & pilot readiness** — Planned (cloud sync, Auth, full audit export, live neighbourhood data integration).

## 5. Project Decision Log (ADR)

- **ADR-001 (Architecture Ownership):** Own the Brain orchestration, memory schema, policies, and adaptive UI independently of any LLM vendor via `AiModelProvider`.
- **ADR-002 (Zero Client API Keys):** Use Firebase AI Logic (`Firebase.ai`) + App Check rather than bundling `GEMINI_API_KEY`.
- **ADR-003 (Speed via Hybrid Routing):** Emit deterministic `KnowledgeDiscoveryEngine` matches immediately (`<50ms`), route interactive queries to `gemini-3.5-flash-lite` (`MINIMAL`), and reserve `gemini-4-hydrogen` (`LOW`) for multi-step planning and research.
- **ADR-004 (Safe Adaptive UI):** Restrict Brain responses to a sealed Kotlin allowlist (`AdaptiveBlock`); never execute AI-emitted code or dynamic layouts.
- **ADR-005 (Explicit Consent Gates):** Require user approval before mutating memory or creating reminders; surface `isConfirmed` vs inferred status across Home, Graph, and My Brain.
