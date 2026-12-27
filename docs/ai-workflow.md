# AI Investigation & RAG Workflow

ClaimWise integrates local, zero-cost LLM inference through **Ollama** behind a provider abstraction (`AiModelProvider`). No paid API key is required, and core claim processing continues normally whenever Ollama is unavailable.

## Models

- **Chat model**: `qwen2.5:3b` (override via `OLLAMA_CHAT_MODEL`, e.g., `llama3.2:3b`).
- **Embedding model**: `nomic-embed-text` (`768` dimensions, stored in PostgreSQL `claim_embeddings`).

## Investigation Pipeline

```mermaid
flowchart TD
    Req["Officer / Investigator clicks\nGenerate AI Report"]
    Ctx["Assemble context:\nClaim + Policy + Document Excerpts\n+ Deterministic Validation + Fraud Signals"]
    Emb["Generate embedding via\nnomic-embed-text"]
    Vec["pgvector cosine search\n(top K historical claims)"]
    Fb["Fallback: same policy type\n(labeled POLICY_TYPE_FALLBACK)"]
    LLM["Call Ollama /api/chat\n(JSON mode, temperature 0.1)"]
    Val["AiOutputValidator\n(strict schema & size checks)"]
    Save["Persist ai_investigation_reports\n(status + advisory disclaimer)"]
    Err["Persist UNAVAILABLE or FAILED\ngracefully (HTTP 200, no crash)"]

    Req --> Ctx --> Emb
    Emb -- ok --> Vec --> LLM
    Emb -- unavailable --> Fb --> LLM
    LLM -- ok --> Val
    Val -- valid --> Save
    Val -- invalid --> Err
    LLM -- timeout/offline/404 --> Err
```

## Governance Rules

1. **Human in the loop**: AI never approves, rejects, or transitions claims.
2. **Evidence grounding**: Prompts supply exact claim numbers, document filenames, validation checks, fraud indicators, and historical claims.
3. **Uncertainty transparency**: Structured schema includes an explicit `uncertainties` array alongside `missingInformation`.
4. **Clear separation**: UI renders AI observations inside a distinct indigo-accented advisory panel with a mandatory disclaimer banner, separate from deterministic Java policy validation results.
5. **Graceful degradation**: Timeouts, offline Ollama, missing models, or malformed JSON never break the Claim Review Workspace or return `500`.

## Running Ollama Locally

```powershell
ollama pull qwen2.5:3b
ollama pull nomic-embed-text
```

To reuse an already pulled model (e.g., `llama3.2:3b`):
```powershell
$env:OLLAMA_CHAT_MODEL="llama3.2:3b"
mvn spring-boot:run
```
