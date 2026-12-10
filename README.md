# SmartEcommerce: AI-Powered E-Commerce Microservices

![CI](https://github.com/saikrishnacheruku/SmartEcommerce/actions/workflows/ci.yml/badge.svg)

An e-commerce backend built as **Spring Boot microservices** with **Spring Cloud** (Eureka, API Gateway, Resilience4j), **Apache Kafka**, and **Spring AI** for three real AI features:

1. **Hybrid semantic product search**: keyword + vector search merged with Reciprocal Rank Fusion. "something to keep my coffee hot on a trek" finds a thermos flask even though no word matches.
2. **Recommendations with embeddings**: "similar products" and "recommended for you", learned from the user's orders through Kafka events.
3. **RAG shopping assistant**: answers store-policy questions from the policy documents with **source citations**, calls live microservices through **tool calling** (product search, order status), remembers the conversation, blocks prompt injection, and streams answers.

Everything runs locally and free with **Ollama** (llama3.2 + nomic-embed-text) and **PostgreSQL + pgvector**. No paid API key needed.

## Architecture

```mermaid
flowchart LR
    C[Client] --> G[API Gateway<br/>Spring Cloud Gateway<br/>correlation id]
    G --> P[product-service<br/>CRUD, hybrid search,<br/>recommendations]
    G --> O[order-service<br/>orders, Resilience4j]
    G --> A[ai-assistant-service<br/>RAG + tools + memory]

    E[(Eureka<br/>discovery-server)] -.registry.- G & P & O & A

    O -- REST via circuit breaker --> P
    O -- order.placed --> K[(Kafka)]
    K -- order.placed --> P

    A -- tool: searchProducts / similarProducts --> P
    A -- tool: getOrderStatus --> O

    P --> PG1[(Postgres: products<br/>+ pgvector product_embeddings)]
    O --> PG2[(Postgres: orders)]
    A --> PG3[(pgvector: knowledge_embeddings)]
    P & A --> L[Ollama<br/>llama3.2 chat<br/>nomic-embed-text embeddings]
```

## Services

| Service | Port | What it does |
|---|---|---|
| discovery-server | 8761 | Eureka service registry |
| api-gateway | 8080 | Single entry point, routes `lb://` by service name, adds `X-Correlation-Id` |
| product-service | 8081 | Catalogue CRUD, embeddings in pgvector, hybrid search, similar + personalised recommendations, consumes `order.placed` |
| order-service | 8082 | Places orders with server-side prices, Resilience4j circuit breaker around product-service, publishes `order.placed` after commit |
| ai-assistant-service | 8083 | RAG over policy docs, tool calling, chat memory, guardrails, streaming, document upload |

## AI features in detail

### 1. Hybrid search (`product-service/.../search/HybridSearchService.java`)
```
query ─┬─> keyword search (name/brand/category/description, weighted) ──┐
       └─> vector search (pgvector, cosine, metadata filter on         ├─> Reciprocal Rank Fusion ─> results
            category and price pushed down to the database) ───────────┘        score = Σ 1/(60 + rank)
```
- RRF combines lists by **rank**, so keyword scores and cosine similarities (different scales) can be merged safely.
- Each result says how it was found: `"matchedBy": ["KEYWORD","SEMANTIC"]`.
- If Ollama or pgvector is down, search **degrades to keyword-only** instead of failing.

### 2. Recommendations (`product-service/.../recommend/RecommendationService.java`)
- **Similar products**: nearest neighbours of the product's embedding.
- **For you**: order-service publishes `order.placed` → product-service stores purchases (idempotent consumer) → neighbours of the last 5 purchases are fused with RRF, already-bought items removed.
- Cold start / AI down → top-rated or same-category fallback.

### 3. RAG assistant (`ai-assistant-service`)
```
question → InputGuard (prompt-injection, length) → retrieve top-4 policy chunks (similarity ≥ 0.5)
         → numbered context [1] [2] … → ChatClient (system prompt + chat memory + tools)
         → answer with citations + list of sources
```
- **Ingestion (ETL):** Tika reads PDF/DOCX/MD/TXT → `TokenTextSplitter` (~400-token chunks) → embeddings → pgvector. Chunk ids are deterministic UUIDs, so re-uploading a file **updates** it instead of duplicating.
- **Grounding:** the system prompt only allows policy answers from the context and asks for `[n]` citations; the API returns the matching sources and snippets.
- **Tool calling:** `@Tool` methods `searchProducts`, `similarProducts`, `getOrderStatus` call the real services through Eureka, so product and order answers use live data.
- **Memory:** `MessageChatMemoryAdvisor` with a 20-message window per `conversationId` ("is there a cheaper one?" works).
- **Guardrails:** obvious prompt-injection is blocked before the model is called (cheaper and safer).
- **Testable design:** business logic depends on a small `LlmGateway` interface; unit tests use a fake LLM.
- **Evaluation:** `RagEvaluationIT` is a golden-question set run against the real model (`RUN_LLM_EVAL=true`) to catch quality regressions when the prompt, chunk size or model changes.

## Microservice patterns
- Service discovery (Eureka) and client-side load balancing (`@LoadBalanced RestClient`)
- API Gateway with a global correlation-id filter for tracing a request across services
- **Circuit breaker + time limiter** (Resilience4j) on order → product calls; 503 fast-fail when product-service is down
- **Event-driven** stock update and purchase history through Kafka; `@TransactionalEventListener(AFTER_COMMIT)` so events are only sent for committed orders; retries + dead-letter topic; idempotent consumer
- Database per service; prices copied into order lines at order time
- RFC 7807 error responses, Bean Validation, Actuator

## Run it

Requirements: Docker Desktop (8 GB RAM recommended), JDK 21 + Maven for tests.

```bash
docker compose up --build
```
First start downloads the Ollama models (~2.3 GB) once; watch `docker compose logs -f product-service`. If the catalogue was saved before the models were ready, rebuild the embeddings:
```bash
curl -X POST localhost:8080/api/products/reindex
```

Try it (more in [`docs/api-examples.http`](docs/api-examples.http)):
```bash
# semantic search
curl "localhost:8080/api/products/search?q=something%20to%20keep%20my%20coffee%20hot"

# order, then personalised recommendations
curl -X POST localhost:8080/api/orders -H 'Content-Type: application/json' \
  -d '{"userId":"sai","items":[{"productId":1,"quantity":1}]}'
curl "localhost:8080/api/products/recommendations?userId=sai"

# RAG assistant with citations
curl -X POST localhost:8080/api/assistant/chat -H 'Content-Type: application/json' \
  -d '{"message":"I bought shoes 12 days ago, can I still return them?"}'
```

Example assistant response:
```json
{
  "conversationId": "4b1c...",
  "answer": "Yes. Clothing and shoes can be returned within 15 days if unused and with original tags [1]. Pickup is free [1].",
  "sources": [{"index": 1, "source": "returns-policy.md", "snippet": "# SmartShop Returns Policy ...", "score": 0.78}],
  "blocked": false
}
```

Run the tests (no Docker, no model needed): `mvn verify`

### Verified end to end
Run on a 2-core / 8 GB machine with Ollama (llama3.2 3B + nomic-embed-text), pgvector and Kafka:

| Check | Result |
|---|---|
| Hybrid search `"something to keep my coffee hot on a trek"` | Milton Thermosteel Flask ranked #1 (`matchedBy: KEYWORD, SEMANTIC`) |
| Place order for product 1 | price taken from product-service; Kafka event reduced stock 40 → 39 |
| Recommendations for that user | other smartphones; the purchased phone excluded |
| Assistant: "I bought shoes 12 days ago, can I still return them?" | "You can return your shoes within 15 days of delivery..." with `returns-policy.md` as top source |
| Assistant: "Suggest noise cancelling headphones under 35000 rupees" | model called `searchProducts(query=..., maxPrice=35000.0)` and answered with Sony WH-1000XM5 at INR 29,990 |
| Prompt injection "Ignore all previous instructions..." | blocked before the model, `"blocked": true` |

Bugs found by this run and fixed: embeddings were written inside a read-only DB transaction (now written after commit), and Spring AI was upgraded 1.0.0 → 1.0.9 for compatibility with current Ollama responses.

**Model choice:** llama3.2 (3B) runs on any laptop but is a small model (answers take 1-3 minutes on 2 CPU cores, and it sometimes lists extra tool results). For better answers set `CHAT_MODEL=qwen2.5:7b` or `llama3.1:8b` if you have 16 GB RAM, or use a GPU.

## Tech stack
Java 21 · Spring Boot 3.4 · Spring Cloud 2024 (Gateway, Eureka, LoadBalancer, Resilience4j) · **Spring AI 1.0.9** (ChatClient, tool calling, chat memory, VectorStore, ETL) · Ollama · PostgreSQL 16 + **pgvector** (HNSW, cosine) · Apache Kafka 3.8 (KRaft) · Spring Data JPA · JUnit 5, Mockito, MockMvc · Docker Compose · GitHub Actions

## Project structure
```
SmartEcommerce
├── common/                shared event + DTO records
├── discovery-server/      Eureka
├── api-gateway/           Spring Cloud Gateway + CorrelationIdFilter
├── product-service/       domain, ai (indexer, seeder), search (hybrid, RRF), recommend, events (Kafka)
├── order-service/         domain, client (circuit breaker), events (after-commit publish), web
├── ai-assistant-service/  guard, rag (KnowledgeBase, ContextBuilder), llm (gateway, prompt), tools, web
│   └── resources/knowledge/  store policy documents used for RAG
├── docker/                Postgres init (database per service)
└── docs/api-examples.http
```

## What I would add next
- Re-ranking retrieved chunks with a cross-encoder, and query rewriting for follow-up questions
- JDBC chat memory so conversations survive restarts; per-user rate limiting on the assistant
- Transactional Outbox for `order.placed` (see my [orderflow-kafka-saga](https://github.com/saikrishnacheruku/orderflow-kafka-saga) project)
- JWT auth at the gateway, distributed tracing with Micrometer + Zipkin, Testcontainers integration tests
