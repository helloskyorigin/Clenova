# Private Groq relay (development)

Run Node 20+ behind an HTTPS reverse proxy. Configure environment secrets on the server only:

- GROQ_API_KEY: secret from your Groq account
- GROQ_MODEL: a currently available Groq model supporting JSON object mode
- AGENT_RELAY_TOKEN: a private random bearer token of at least 32 characters (not a Groq key)
- PORT: optional, default 8080; the process binds localhost

Run: node server/relay.mjs
Test: node server/relay.test.mjs

Use Home > Settings > Connect AI (private test) in a debug build. Enter your HTTPS origin ending in /agent and private relay token. Credentials are held in memory only. Cloud chat is disabled by default and sends the current typed request and at most three previous user-typed messages from the same conversation, with explicit opt-in; no assistant scan results, file lists or full conversation history are sent. The backend filters prior text for plausible phone-related context. The server does not log conversation contents. Groq's own processing/retention terms apply. Do not enter sensitive information.

This is a private developer relay, not production public authentication. Before public release use per-user or device-attested short-lived authentication, durable rate limiting, quotas, monitoring, privacy/retention review and abuse testing. Scope checks plus prompt and output validation reduce unrelated responses but cannot guarantee perfect semantic filtering. Model output is advisory: no model tool execution. Relay response schema 1 adds a validated mode (review/advice/clarify); older relays are rejected by updated clients, which fall back to local routing. Deploy the matching relay revision before connecting. The Android user must tap a review action and separately approve actual cleanup.

No deployment or Groq key is supplied by this repository. Local supported commands work without the relay.

The Android app keeps one local temporary conversation (maximum 48 messages). It expires after 24 hours of inactivity; when the app is closed, expired data is cleared on next launch. New conversation clears the existing one. The relay does not persist chat history. Provider processing and retention terms remain separate.

## Intelligence routing

Common questions, greetings, deterministic intent matching and explicit review suggestions work locally. Relevant unresolved questions may use the opted-in private relay. The Android client independently checks model suggestions against the current request; a model response cannot execute tools or approve cleanup. Context remains limited to three relevant user-typed messages. The relay prompt and output checks discourage unverified execution claims; semantic correctness is not guaranteed by regex or JSON validation. The connected model must be tested with real credentials before production. No server deployment or public authentication is included.
