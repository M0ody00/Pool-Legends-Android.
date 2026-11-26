# Global Champion release gates
This branch is a **private development preview**. Passing the Android matrix is not equivalent to production readiness.

| Gate | Required evidence | Status at implementation |
|---|---|---|
| Android install, UI and online loopback | All API 29/30/35 matrix jobs pass on the exact commit | Pending latest integrated CI |
| Physics | Deterministic engine checks; device playtesting; calibrate jump, massé, jaw and carom rules | Engine checks passed on earlier commit; experimental models not certified |
| Performance | Physical OPPO F11/EMUI tests, frame-time and memory measurements | Instrumentation added; device measurements pending |
| Commercial artwork/audio | Written rights for all bundled legacy art/audio or replacement with original/cleared assets | Not independently verified |
| Signing | Stable owner-controlled production signing key and update test | Test key fallback is development-only |
| Android distribution | Current target API/store packaging, privacy notice, data safety and account deletion requirements | Pending store compliance review |
| Online | TLS deployment, backups, database, moderation, rate limits, independent security/load tests, uptime monitoring | Self-host prototype only; not publicly hosted |
| Advanced modes | Federation-specific rules, tournament fairness, gameplay/UX validation | Local prototypes; not official tournament rules |
| Cross-platform | iOS/web clients, synchronization and platform review | Not implemented |
| Production | Licensed store assets, verified builds, user acceptance, staged release and rollback | Not authorized or ready |

Do not publish the repository publicly or distribute legacy assets commercially until the rights gate is satisfied. 
No real-money wagering or purchases are enabled. Reports are currently an in-memory queue, not a staffed moderation service.
