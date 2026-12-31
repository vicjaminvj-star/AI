# AGENTS.md — Ask Haggler Natural AI Intelligence Platform

## Purpose
Ask Haggler is an Android (Kotlin + Jetpack Compose) prototype of a Natural AI Intelligence Platform built around a modular, model-independent **AI Brain** orchestration architecture.

## Core Principles
1. **Own the intelligence architecture, not the underlying model.** Memory, context, policies, workflows, and adaptive UI remain decoupled from any single LLM vendor via `AiModelProvider` and `ModelGateway`.
2. **Deterministic first, Haggler-controlled inference when configured.** Intent classification, ranking, context snapshots, prompt-injection blocking, proactive checks, and ID verification run deterministically locally. Structured synthesis/reasoning uses the Haggler private inference adapter once its HTTPS endpoint is provisioned. No external AI provider fallback is permitted.
3. **Explicit user consent & approval gates.** State-changing tools (`save_memory`, `schedule_reminder_preview`) never execute without explicit user approval. Inferred hints and starter memories are always labelled separately from confirmed facts.
4. **Honest labelling.** Neighbourhood business listings, ratings, offers, and rewards in `DemoCatalogue` are illustrative sample demonstration data. Never fabricate completed external actions or background monitoring.
5. **No arbitrary AI-generated UI code.** The Brain emits only allowlisted `AdaptiveBlock` sealed variants rendered by prebuilt Jetpack Compose components.

## Architecture Map
- `app/src/main/java/com/example/brain/models/` — Core contracts (`BrainLifecycleStage`, `SculptureState`, `MemoryRecord`, `AdaptiveBlock`, `ApprovalRequest`, `ActivityLogRecord`).
- `app/src/main/java/com/example/brain/engines/` — Perception, Cognitive, Safety, Discovery, Reasoning, and Proactive engines.
- `app/src/main/java/com/example/brain/registry/` — `AgentRegistry` (11 specialised agents) and `ToolRegistry` (8 scoped tools).
- `app/src/main/java/com/example/brain/gateway/` — `AiModelProvider`, `HagglerPrivateInferenceProvider` (default, fail-closed until configured), `GeminiFirebaseProvider` (explicit legacy opt-in only), `LocalMockAiProvider`, and `ModelGateway.
- `app/src/main/java/com/example/brain/blueprint/` — AI Brain v1.0 layers, BRAIN-01..15 status matrix, and M1..M8 milestones.
- `app/src/main/java/com/example/brain/AiBrainOrchestrator.kt` — Central lifecycle orchestrator.
- `app/src/main/java/com/example/data/local/` — Room v2 database (`saved_places`, `saved_plans`, `conversation_history`, `memory_records`, `activity_logs`) + DataStore preferences.
- `app/src/main/java/com/example/ui/` — 7 Jetpack Compose screens + cached canvas components (`OrganicAiSculpture`, `MemoryKnowledgeGraph`, `AmbientWaveBackdrop`).

## Model Routing & Security Rules
- Live AI uses **Firebase AI Logic (`Firebase.ai`)** secured by **App Check** (`configureAppCheck(this, intent)` in `MainActivity.onCreate()`). Do **not** add `GEMINI_API_KEY` or any client-side API key.
- Interactive discovery/comparison (`RoutingTier.RECOMMENDATION`) routes directly to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) with failover to `gemini-4-hydrogen` (`ThinkingLevel.LOW`).
- Multi-step planning/research (`RoutingTier.PLAN`, `RoutingTier.RESEARCH`) routes to `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`).
- Never use `ThinkingLevel.MINIMAL` on `gemini-4-hydrogen` (HTTP 400).
- Always catch `TimeoutCancellationException` before `CancellationException`, call `currentCoroutineContext().ensureActive()` before failover, and rethrow `CancellationException`.

## Build & Verification
- Compile check: `compile_applet` (do not modify `signingConfigs`, `debug.keystore`, or `applicationId`).
- Unit & Robolectric tests: `./gradlew :app:testDebugUnitTest`
- Do not run `./gradlew clean` or introduce paid dependencies / cloud deployments without explicit user approval.
