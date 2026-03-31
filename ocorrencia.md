# TinderMirror — Análise de Segurança e Estratégia Anti-detecção

## O que aconteceu

Ao usar um token capturado via Tinder Web (Chrome Desktop) em um emulador Android Studio, a conta foi imediatamente flaggada com um prompt de verificação por selfie por "contas duplicadas". O motivo: o Tinder detectou inconsistência entre a sessão de origem do token e o dispositivo que o utilizou.

---

## Como o Tinder detecta clientes não-oficiais

### 1. API Gateway (TAG — Tinder Application Gateway)

O Tinder opera um gateway customizado chamado TAG, construído sobre Spring Cloud Gateway, que processa **todas** as requests antes de chegar aos microserviços internos.

O fluxo de cada request é:

```
Request HTTP do cliente
    │
    ▼
[Filtro Global: Geolocalização]
    │  Mapeia IP → código de país ISO
    │  Roda ANTES de qualquer matching de rota
    │  Pode bloquear requests antes de processar
    │
    ▼
[Filtro Global: Captura de Semânticas]
    │  Captura: IP, rota, User-Agent, headers
    │  Publica eventos no Amazon MSK (Kafka)
    │  Consumido por sistemas de detecção de bots
    │  Roda em thread separada (não impacta latência)
    │
    ▼
[Filtro Global: Autenticação e Sessão]
    │  Valida X-Auth-Token
    │  Verifica sessão (device-id, session-id, etc.)
    │  Lógica centralizada — mesma para todas as rotas
    │
    ▼
[Matching de Rota]
    │  Associa path (ex: /v2/matches) a um serviço
    │
    ▼
[Filtros de Rota (pre-filters)]
    │  Lógica específica por endpoint
    │
    ▼
[Microserviço Backend]
```

**Conclusão:** Cada request é analisado em tempo real. Não basta ter o token certo — os metadados do request (IP, User-Agent, device-id, plataforma) são avaliados contra o perfil de sessão esperado.

### 2. Headers que o Tinder rastreia

Os headers completos que o cliente web oficial envia:

```
Headers obrigatórios:
├── X-Auth-Token          → Token de autenticação
├── platform              → "web" | "android" | "ios"
├── User-Agent            → Identifica browser/app
├── Content-Type          → application/json
└── x-supported-image-formats → "webp,jpeg"

Headers de sessão (rastreamento):
├── persistent-device-id  → UUID persistente do dispositivo
│                            (gerado uma vez, armazenado no browser/app)
├── app-session-id        → UUID da sessão atual do app
├── app-session-time-elapsed → Tempo em ms desde início da sessão
├── user-session-id       → UUID da sessão do usuário
├── user-session-time-elapsed → Tempo em ms desde login
└── app-version           → Versão numérica do cliente

Headers de segurança (aceitos pelo CORS):
├── device_id             → ID do dispositivo
├── install-id            → ID da instalação
├── advertising-id        → ID de publicidade do dispositivo
├── promo-code            → Código promocional
└── campaign-name         → Nome da campanha de aquisição
```

### 3. O que causou a detecção

```
Sessão Original (Chrome Desktop):
├── platform: "web"
├── User-Agent: "Mozilla/5.0 ... Chrome/..."
├── persistent-device-id: "abc-123-..." (do IndexedDB do Chrome)
├── IP: 189.x.x.x (casa, São Paulo)
└── app-session-id: "def-456-..."

Curl do PC (funcionou):
├── platform: "android" ← diferente, mas request isolado
├── User-Agent: "Tinder Android Version 15.5.0"
├── persistent-device-id: (ausente)
├── IP: 189.x.x.x (mesmo IP) ← ok
└── Sem headers de sessão
│
│  → Request simples, sem contexto de sessão
│  → Não acionou detecção (provavelmente tratado como ping)

Emulador Android Studio (BANIDO):
├── platform: "android" ← diferente do token original
├── User-Agent: "Tinder Android Version 15.5.0"
├── persistent-device-id: "emulator-5554" ou similar ← RED FLAG
├── device_id: genérico de emulador ← RED FLAG
├── Build.FINGERPRINT: "generic/sdk_..." ← RED FLAG
├── IP: 189.x.x.x (mesmo IP)
├── Sensores: ausentes ← RED FLAG
└── IMEI: 000000000000000 ← RED FLAG
│
│  → Token web usado em "device Android" nunca visto
│  → Device com fingerprint de emulador
│  → Sistema interpreta como: segunda pessoa usando a conta
│  → Resultado: Photo Check por "conta duplicada"
```

---

## Estratégia correta: Simular cliente Web

### Princípio fundamental

**Não se passe por app Android. Se apresente como cliente Web.**

O token foi gerado numa sessão web. O app deve se comportar como se fosse o Tinder Web rodando no browser do celular. Para o backend do Tinder, deve ser indistinguível de uma aba do Chrome acessando `tinder.com`.

### Headers corretos para o TinderMirror

```kotlin
class TinderWebInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        val request = original.newBuilder().apply {
            // ── Autenticação ──
            tokenManager.getToken()?.let { header("X-Auth-Token", it) }

            // ── Identidade: CLIENTE WEB, não Android ──
            header("platform", "web")
            header("Origin", "https://tinder.com")
            header("Referer", "https://tinder.com/")
            header("x-supported-image-formats", "webp,jpeg")

            // User-Agent de browser real (Chrome no Android)
            header("User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/122.0.0.0 Mobile Safari/537.36"
            )

            // ── Headers de sessão (consistentes) ──
            header("persistent-device-id", sessionManager.getDeviceId())
            header("app-session-id", sessionManager.getAppSessionId())
            header("app-session-time-elapsed",
                sessionManager.getAppSessionElapsed().toString()
            )
            header("user-session-id", sessionManager.getUserSessionId())
            header("user-session-time-elapsed",
                sessionManager.getUserSessionElapsed().toString()
            )
            header("app-version", "1020700")

            header("Accept", "application/json")
            header("Content-Type", "application/json")
        }.build()

        return chain.proceed(request)
    }
}
```

### Session Manager — Persistência de IDs

```kotlin
/**
 * Gerencia IDs de sessão persistentes.
 *
 * CRITICAL: O persistent-device-id deve ser gerado UMA VEZ e reutilizado
 * em todas as sessões subsequentes. Trocar esse ID é equivalente a
 * trocar de dispositivo — aciona detecção.
 */
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(
        "tinder_session", Context.MODE_PRIVATE
    )

    private var appSessionStart: Long = System.currentTimeMillis()
    private var userSessionStart: Long = System.currentTimeMillis()

    /**
     * Device ID persistente — gerado uma vez, nunca muda.
     * Simula o persistent-device-id do IndexedDB do browser.
     */
    fun getDeviceId(): String {
        val key = "persistent_device_id"
        return prefs.getString(key, null) ?: run {
            val id = UUID.randomUUID().toString()
            prefs.edit().putString(key, id).apply()
            id
        }
    }

    /**
     * App Session ID — muda a cada "abertura" do app.
     * Simula o ciclo de vida de uma aba do browser.
     */
    private var _appSessionId: String? = null
    fun getAppSessionId(): String {
        if (_appSessionId == null) {
            _appSessionId = UUID.randomUUID().toString()
            appSessionStart = System.currentTimeMillis()
        }
        return _appSessionId!!
    }

    /**
     * User Session ID — muda a cada login/validação de token.
     */
    fun getUserSessionId(): String {
        val key = "user_session_id"
        return prefs.getString(key, null) ?: run {
            val id = UUID.randomUUID().toString()
            prefs.edit().putString(key, id).apply()
            userSessionStart = System.currentTimeMillis()
            id
        }
    }

    fun getAppSessionElapsed(): Long =
        System.currentTimeMillis() - appSessionStart

    fun getUserSessionElapsed(): Long =
        System.currentTimeMillis() - userSessionStart

    /**
     * Chamado no login — reseta sessão do usuário.
     */
    fun resetUserSession() {
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("user_session_id", id).apply()
        userSessionStart = System.currentTimeMillis()
        _appSessionId = null
    }
}
```

---

## Captura correta do token

### Opção A: Kiwi Browser no celular (recomendada)

A melhor abordagem é capturar o token **e o persistent-device-id** do mesmo browser no celular. Assim, o TinderMirror reutiliza a identidade exata da sessão web.

```
1. Instalar Kiwi Browser no celular
2. Acessar tinder.com → Login
3. DevTools → Application → IndexedDB → keyval-store
4. Procurar chave "persist::mfa" → extrair authToken
5. DevTools → Network → qualquer request → copiar:
   - X-Auth-Token
   - persistent-device-id
6. Colar ambos no TinderMirror
```

### Opção B: Chrome Desktop + copiar headers

Se capturar pelo PC, copie TODOS os headers de sessão, não só o token:

```
DevTools → Network → Headers de qualquer request:

Copiar:
├── X-Auth-Token: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
├── persistent-device-id: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
├── user-session-id: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
└── app-session-id: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
```

Nesse caso, o TinderMirror deve usar **exatamente** esses IDs e se apresentar com User-Agent de Chrome Desktop (mesmo que esteja rodando no celular).

```kotlin
// Se o token veio do Chrome Desktop, usar User-Agent de Desktop
header("User-Agent",
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/122.0.0.0 Safari/537.36"
)
```

### Opção C: IndexedDB (sem Network tab)

O token também pode ser extraído direto do IndexedDB sem esperar requests:

```
DevTools → Application → IndexedDB
    → keyval-store → keyval
        → persist::mfa → authToken
```

---

## Rate Limiting Inteligente

Não basta colocar delays fixos. O Tinder analisa **padrões**. O rate limiter deve simular comportamento humano real:

```kotlin
class HumanRateLimiter {
    private var lastRequestTime = 0L
    private var requestCount = 0
    private val random = Random()

    // Distribuição baseada em comportamento real:
    // - Usuário ativo: 1-3 requests por minuto
    // - Navegação de matches: burst de 3-5, depois pausa
    // - Leitura de mensagens: 1 request, pausa longa

    suspend fun throttle(requestType: RequestType) {
        val now = System.currentTimeMillis()
        val elapsed = now - lastRequestTime

        val minDelay = when (requestType) {
            // Sync/polling: espaçado
            RequestType.UPDATES -> 30_000L    // 30s mínimo
            RequestType.MATCHES -> 5_000L     // 5s entre páginas
            RequestType.MESSAGES -> 2_000L    // 2s entre conversas
            // Ações: simular humano
            RequestType.LIKE -> 3_000L        // 3s mínimo entre likes
            RequestType.SEND_MESSAGE -> 5_000L // 5s mínimo
            RequestType.PROFILE -> 10_000L    // 10s (raro)
        }

        // Jitter gaussiano: mais natural que uniforme
        val jitter = (random.nextGaussian() * 1500 + 2000).toLong()
            .coerceIn(500, 5000)

        val totalDelay = maxOf(minDelay - elapsed, 0) + jitter

        if (totalDelay > 0) {
            delay(totalDelay)
        }

        lastRequestTime = System.currentTimeMillis()
        requestCount++

        // Pausa longa a cada 15-25 requests (simula "descanso")
        if (requestCount >= 15 + random.nextInt(10)) {
            val longPause = (30_000L..120_000L).random()
            delay(longPause)
            requestCount = 0
        }
    }
}

enum class RequestType {
    UPDATES, MATCHES, MESSAGES, LIKE, SEND_MESSAGE, PROFILE
}
```

---

## Sequência segura de inicialização

Quando o app conecta pela primeira vez, deve simular o boot natural do Tinder Web:

```kotlin
/**
 * Simula a sequência de requests que o Tinder Web faz ao abrir.
 * Ordem e timing baseados em observação do tráfego real.
 */
suspend fun safeBootSequence(api: TinderApi, rateLimiter: HumanRateLimiter) {
    // 1. Profile (o primeiro request que o web faz)
    rateLimiter.throttle(RequestType.PROFILE)
    val profile = api.getProfile()
    Log.i("Boot", "Profile loaded: ${profile.user.name}")

    // 2. Pausa natural (usuário "olhando" a tela)
    delay((3000L..8000L).random())

    // 3. Updates (polling inicial)
    rateLimiter.throttle(RequestType.UPDATES)
    val updates = api.getUpdates("")
    Log.i("Boot", "Updates: ${updates.matches.size} matches")

    // 4. Pausa
    delay((2000L..5000L).random())

    // 5. Matches (primeiro batch)
    rateLimiter.throttle(RequestType.MATCHES)
    val matches = api.getMatches(count = 10)  // Começa com poucos
    Log.i("Boot", "Matches loaded: ${matches.data.matches.size}")

    // 6. NÃO carregar recs/swipe no boot
    // Usuários reais geralmente olham matches/mensagens primeiro

    // 7. Depois de tudo estável (~30s), iniciar polling periódico
    delay(30_000L)
}
```

---

## Checklist Anti-detecção

### Obrigatório

- [ ] `platform: "web"` (nunca `"android"` se o token veio da web)
- [ ] User-Agent de browser real (Chrome), não de app Android
- [ ] `persistent-device-id` consistente (mesmo UUID sempre)
- [ ] `app-session-id` e `user-session-id` presentes
- [ ] `Origin: https://tinder.com` e `Referer: https://tinder.com/`
- [ ] Delays entre requests com jitter gaussiano
- [ ] Sequência de boot natural (profile → updates → matches)
- [ ] Rodar em device físico (NUNCA emulador)
- [ ] Token capturado pelo browser do mesmo device (ideal)

### Recomendado

- [ ] Capturar `persistent-device-id` do browser junto com o token
- [ ] Limitar requests a no máximo 30/minuto com pausas longas
- [ ] Começar apenas com leitura (GET) na primeira semana
- [ ] Não fazer likes/mensagens automáticas nos primeiros dias
- [ ] Monitorar HTTP 401/403 e parar imediatamente se aparecer
- [ ] WorkManager com intervalos variáveis (não exatos)
- [ ] Não usar o app em horários "não-humanos" (3-6 da manhã)

### Proibido

- [ ] Emulador Android (qualquer tipo)
- [ ] Misturar platform web/android no mesmo token
- [ ] Burst de requests (mais de 5 em 10 segundos)
- [ ] Swipe em massa (mais de 50 likes/hora)
- [ ] Mensagens idênticas para múltiplos matches
- [ ] Trocar `persistent-device-id` entre sessões
- [ ] Usar VPN ou proxy (fingerprint diferente do original)

---

## Resumo — Por que o curl funcionou e o emulador não

```
┌─────────────────────────────────────────────────────────────────┐
│                                                                 │
│  curl do PC              Emulador Android Studio                │
│  ─────────               ──────────────────────                 │
│  ✓ Request isolado       ✗ Sessão completa                     │
│  ✓ Sem device-id         ✗ Device-id de emulador               │
│  ✓ Sem contexto          ✗ platform: "android" ≠ token web     │
│  ✓ Parece um "ping"      ✗ Parece outro device usando a conta  │
│  ✓ Não aciona Kafka      ✗ Padrão de bot detectado             │
│                                                                 │
│  Resultado: 200 OK       Resultado: Photo Check (duplicata)     │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘

Lição: O Tinder não valida apenas o token.
       Ele valida o CONTEXTO do request:
       quem você diz ser (headers) ×
       de onde você vem (IP/device) ×
       como você se comporta (timing/patterns).
```

---

## Próximos passos

1. **Recuperar a conta** — Completar a verificação por selfie no app oficial
2. **Capturar token + headers** — Via Kiwi Browser no celular
3. **Implementar TinderWebInterceptor** — Com headers de cliente web
4. **Boot sequence** — Primeiro run apenas leitura, sequência natural
5. **Testar em device físico** — Um GET no /v2/profile, validar 200
6. **Escalar gradualmente** — Polling a cada 5min, depois automações leves
